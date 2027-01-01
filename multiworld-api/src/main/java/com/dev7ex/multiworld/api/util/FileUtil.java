package com.dev7ex.multiworld.api.util;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;

/**
 * @author Dev7ex
 * @since 22.11.2026
 */
public final class FileUtil {

    private FileUtil() {
    }

    /**
     * Moves a file, replacing the destination if it exists. Attempts an atomic
     * move first and falls back when the file system does not support one.
     */
    public static void moveFile(@NotNull final File source, @NotNull final File target) throws IOException {
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (final AtomicMoveNotSupportedException exception) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Rejects symbolic links in a path and all its ancestors.
     *
     * @param path the path to inspect
     * @throws IOException if a symbolic link is encountered
     */
    public static void validatePath(@NotNull final Path path) throws IOException {
        for (Path current = path.toAbsolutePath().normalize(); current != null; current = current.getParent()) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Symbolic link in path: " + current.getFileName());
            }
        }
    }

    /**
     * Copies a directory into an existing directory without replacing files or
     * following symbolic links. Excluded names are skipped at every depth.
     *
     * @param source the source directory
     * @param target the destination directory
     * @param excludedNames file and directory names to omit
     */
    public static void copyDirectory(@NotNull final Path source, @NotNull final Path target,
                                     @NotNull final Set<String> excludedNames) throws IOException {
        final Path original = source.toAbsolutePath().normalize();
        final Path destination = target.toAbsolutePath().normalize();
        final Set<String> exclusions = Set.copyOf(excludedNames);

        FileUtil.validatePath(original);
        FileUtil.validatePath(destination);

        if (!Files.isDirectory(original, LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(destination, LinkOption.NOFOLLOW_LINKS)
                || destination.startsWith(original)) {
            throw new IOException("Invalid source or destination directory");
        }

        Files.walkFileTree(original, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(@NotNull final Path directory,
                                                      @NotNull final BasicFileAttributes attributes) throws IOException {
                if (directory.equals(original)) {
                    return FileVisitResult.CONTINUE;
                }
                if (exclusions.contains(directory.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }

                Files.createDirectory(destination.resolve(original.relativize(directory)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(@NotNull final Path file,
                                             @NotNull final BasicFileAttributes attributes) throws IOException {
                if (attributes.isSymbolicLink() || !attributes.isRegularFile()) {
                    throw new IOException("Unsafe file: " + file.getFileName());
                }
                if (!exclusions.contains(file.getFileName().toString())) {
                    final Path copy = destination.resolve(original.relativize(file));
                    Files.copy(file, copy, LinkOption.NOFOLLOW_LINKS);

                    if (Files.isSymbolicLink(copy)) {
                        Files.delete(copy);
                        throw new IOException("Symbolic link replaced source during copy");
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /**
     * Recursively deletes a directory without following symbolic links.
     * The caller must establish that it owns the directory before deletion.
     */
    public static void deleteDirectory(@NotNull final Path directory) throws IOException {
        FileUtil.validatePath(directory);
        Files.walkFileTree(directory, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(@NotNull final Path file,
                                             @NotNull final BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(@NotNull final Path path,
                                                      final IOException exception) throws IOException {
                if (exception != null) {
                    throw exception;
                }
                Files.delete(path);
                return FileVisitResult.CONTINUE;
            }
        });
    }

}
