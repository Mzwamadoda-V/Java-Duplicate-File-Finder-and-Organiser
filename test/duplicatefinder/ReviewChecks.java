package duplicatefinder;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.Set;
import java.util.concurrent.CancellationException;

public class ReviewChecks {
    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        System.out.println("PASS " + name);
    }

    static void blocked(Path file, Path keep, String name) {
        try {
            DuplicateFinder.moveVerified(file,keep,p -> {throw new AssertionError(name);});
            throw new AssertionError(name);
        } catch (IOException expected) {
            check(true,name);
        }
    }

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("finder-test-").toRealPath();
        Path sub = Files.createDirectory(root.resolve("nested"));
        check(DuplicateFinder.scan(root,(a,b)->{}).groups().isEmpty(),"Empty folder");
        Path older = Files.writeString(root.resolve("original"),"abc");
        Files.setLastModifiedTime(older,FileTime.fromMillis(1600000000000L));
        Path copy = Files.writeString(sub.resolve("copy"),"abc");
        Files.writeString(sub.resolve("original"),"xyz");
        Files.writeString(root.resolve("unique"),"longer");
        check(HashCalculator.sha256(older).equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),"SHA-256 test vector");
        var scan = DuplicateFinder.scan(root,(a,b)->{});
        check(scan.hashed()==3,"Unique size skipped");
        check(scan.groups().equals(java.util.List.of(java.util.List.of(older,copy))),"Nested matches and oldest first");
        check(DuplicateFinder.plan(scan,Set.of(older)).get(older).equals(copy),"Manual choice of retained file");
        try {
            DuplicateFinder.plan(scan,Set.of(older,copy));
            throw new AssertionError();
        } catch (IllegalArgumentException expected) {check(true,"All copies selected");}
        Files.writeString(copy,"def");
        blocked(copy,older,"Changed file with same size");
        blocked(root.resolve("missing"),older,"Missing candidate");
        blocked(copy,sub.resolve("missing"),"Missing retained file");
        Files.writeString(copy,"abc");
        try {
            DuplicateFinder.moveVerified(copy,older,p->false);
            throw new AssertionError();
        } catch (IOException ex) {check(Files.exists(copy),"Failed recycle leaves copy");}
        try {
            DuplicateFinder.scan(root,(a,b)->Thread.currentThread().interrupt());
            throw new AssertionError();
        } catch (CancellationException ex) {Thread.interrupted();check(true,"Cancellation");}
        var skipped=DuplicateFinder.scan(root,(a,b)->{
            if (a==1) try {Files.move(copy,root.resolve("renamed"));} catch(IOException ex){throw new RuntimeException(ex);}
        });
        check(!skipped.errors().isEmpty() && skipped.groups().isEmpty(),"Disappearing path excluded");
        Path moved = root.resolve("renamed");
        Path bin = Files.createTempDirectory("mock-trash-");
        DuplicateFinder.moveVerified(moved,older,p->Files.move(p,bin.resolve("copy"))!=null);
        check(Files.exists(older)&&Files.exists(bin.resolve("copy")),"Verified move to simulated bin");
    }
}
