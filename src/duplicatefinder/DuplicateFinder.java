package duplicatefinder;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.function.BiConsumer;

final class DuplicateFinder {
    record Scan(List<List<Path>> groups, List<String> errors, int hashed) {}
    interface Trash { boolean move(Path file) throws IOException; }

    static Scan scan(Path root, BiConsumer<Integer,Integer> progress) throws IOException {
        List<String> errors = new ArrayList<>();
        var sizes = FileTraverser.bySize(root, errors);
        List<List<Path>> groups = new ArrayList<>();
        int total = sizes.values().stream().filter(g -> g.size()>1).mapToInt(List::size).sum();
        int done = 0;
        for (var sameSize : sizes.values()) {
            FileTraverser.checkCancelled();
            // I skip unique sizes because identical files must have the same length.
            if (sameSize.size() < 2) continue;
            Map<String,List<Path>> matches = new TreeMap<>();
            for (Path p : sameSize) {
                FileTraverser.checkCancelled();
                try {
                    String hash = HashCalculator.sha256(p);
                    matches.computeIfAbsent(hash, key -> new ArrayList<>()).add(p);
                } catch (IOException | SecurityException ex) {
                    errors.add(p + " - " + ex.getMessage());
                }
                progress.accept(++done,total);
            }
            for (var group : matches.values()) {
                if (group.size() < 2) continue;
                Map<Path,Long> times = new HashMap<>();
                for (Path p : group) {
                    FileTraverser.checkCancelled();
                    try {
                        times.put(p, Files.getLastModifiedTime(p, LinkOption.NOFOLLOW_LINKS).toMillis());
                    } catch (IOException | SecurityException ex) {
                        errors.add(p + " - " + ex.getMessage());
                    }
                }
                group.retainAll(times.keySet());
                group.sort(Comparator.comparingLong((Path p) -> times.get(p)).thenComparing(Path::toString));
                if (group.size()>1) groups.add(List.copyOf(group));
            }
        }
        FileTraverser.checkCancelled();
        return new Scan(List.copyOf(groups), List.copyOf(errors), done);
    }

    static Map<Path,Path> plan(Scan scan, Set<Path> selected) {
        Map<Path,Path> moves = new LinkedHashMap<>();
        for (var group : scan.groups()) {
            Path keep = group.stream().filter(p -> !selected.contains(p)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Leave at least one copy in each group."));
            for (Path p : group) if (selected.contains(p)) moves.put(p,keep);
        }
        return Map.copyOf(moves);
    }

    static void moveVerified(Path file, Path keep, Trash trash) throws IOException {
        // I check the actual contents again in case a file changed after the scan.
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(keep, LinkOption.NOFOLLOW_LINKS)
                || !file.toRealPath().equals(file.normalize())
                || !keep.toRealPath().equals(keep.normalize())
                || Files.isSameFile(file, keep) || Files.mismatch(file, keep) != -1)
            throw new IOException("Files changed, missing, linked or different.");
        if (!trash.move(file)) throw new IOException("Recycle Bin unavailable. File left in place.");
    }
}
