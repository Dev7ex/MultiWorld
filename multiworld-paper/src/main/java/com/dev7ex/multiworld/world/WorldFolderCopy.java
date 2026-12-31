package com.dev7ex.multiworld.world;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;

/** Copies an offline world without following symlinks or overwriting files. */
final class WorldFolderCopy {
    private static final Set<String> EXCLUDED = Set.of("uid.dat", "session.lock", "playerdata", "stats", "advancements");

    private WorldFolderCopy() {}

    static void verifyPath(final Path path) throws IOException {
        for (Path current = path.toAbsolutePath().normalize(); current != null; current = current.getParent()) {
            if (Files.isSymbolicLink(current)) throw new IOException("Symbolic link in world path");
        }
    }

    static void copy(final Path source, final Path target) throws IOException {
        verifyPath(source);
        verifyPath(target);
        if (!Files.isDirectory(source, LinkOption.NOFOLLOW_LINKS) || target.startsWith(source)) {
            throw new IOException("Invalid source or destination");
        }
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(final Path dir, final BasicFileAttributes attributes) throws IOException {
                if (!dir.equals(source) && EXCLUDED.contains(dir.getFileName().toString())) return FileVisitResult.SKIP_SUBTREE;
                final Path destination = target.resolve(source.relativize(dir));
                if (!dir.equals(source)) Files.createDirectory(destination);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(final Path file, final BasicFileAttributes attributes) throws IOException {
                if (attributes.isSymbolicLink() || !attributes.isRegularFile()) throw new IOException("Unsafe world file");
                if (!EXCLUDED.contains(file.getFileName().toString())) Files.copy(file, target.resolve(source.relativize(file)));
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static void cleanup(final Path stage) throws IOException {
        Files.walkFileTree(stage, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(final Path file, final BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(final Path dir, final IOException exception) throws IOException {
                if (exception != null) throw exception;
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
