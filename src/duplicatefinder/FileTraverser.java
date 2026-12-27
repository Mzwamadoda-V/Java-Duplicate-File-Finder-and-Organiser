package duplicatefinder;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.CancellationException;

final class FileTraverser {
    static void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
    }

    static Map<Long,List<Path>> bySize(Path root, List<String> errors) throws IOException {
        checkCancelled();
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Select a valid directory.");
        Map<Long,List<Path>> sizes = new TreeMap<>();
        Files.walkFileTree(root.toAbsolutePath(), new SimpleFileVisitor<Path>() {
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) {
                checkCancelled();
                return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFile(Path file, BasicFileAttributes a) {
                checkCancelled();
                if (a.isRegularFile() && !a.isSymbolicLink())
                    sizes.computeIfAbsent(a.size(), k -> new ArrayList<>()).add(file);
                return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFileFailed(Path file, IOException ex) {
                checkCancelled();
                errors.add(file + " - " + ex.getMessage());
                return FileVisitResult.CONTINUE;
            }
        });
        return sizes;
    }
}
