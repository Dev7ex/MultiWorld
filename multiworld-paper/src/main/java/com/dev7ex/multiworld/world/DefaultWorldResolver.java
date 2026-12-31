package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldResolver;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;

/**
 * @author MGG
 * @since 20.11.2026
 */
public class DefaultWorldResolver implements WorldResolver {

    private static final String DIMENSIONS_DIRECTORY = "dimensions";
    private static final String LEVEL_FILE = "level.dat";

    private final MultiWorldApi multiWorldApi;
    private final Method levelDirectoryMethod;

    public DefaultWorldResolver(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
        this.levelDirectoryMethod = DefaultWorldResolver.findLevelDirectoryMethod();

        multiWorldApi.getLogger().info(this.isDimensionLayout()
                ? "Detected world layout: dimensions (<level>/dimensions/<namespace>/<world>)"
                : "Detected world layout: legacy (<container>/<world>)");
    }

    @Override
    public @NotNull File resolveDirectory(@NotNull final WorldContext context) {
        final World world = context.getWorld();

        if (world != null) {
            return world.getWorldFolder();
        }
        final File legacyDirectory = new File(Bukkit.getWorldContainer(), context.getDirectoryName());
        final Path levelDirectory = this.getLevelDirectory();

        if (levelDirectory == null) {
            return legacyDirectory;
        }

        final NamespacedKey key = context.getKey();
        final File nativeDirectory = levelDirectory.resolve(DefaultWorldResolver.DIMENSIONS_DIRECTORY)
                .resolve(key.getNamespace()).resolve(key.getKey()).toFile();

        if (!nativeDirectory.exists() && new File(legacyDirectory, DefaultWorldResolver.LEVEL_FILE).isFile()
                && !this.isSamePath(legacyDirectory.toPath(), levelDirectory)) {
            return legacyDirectory;
        }
        return nativeDirectory;
    }

    @Override
    public boolean isDimensionLayout() {
        return this.levelDirectoryMethod != null;
    }

    @Override
    public boolean isLevelDirectory(@NotNull final File directory) {
        final Path levelDirectory = this.getLevelDirectory();

        return (levelDirectory != null) && (this.isSamePath(directory.toPath(), levelDirectory));
    }

    @Override
    public boolean isDeletable(@NotNull final File directory) {
        final Path path = this.normalize(directory.toPath());
        final Path levelDirectory = this.getLevelDirectory();
        return this.checkDeletion(directory, path, levelDirectory, this.normalize(Bukkit.getWorldContainer().toPath()), this.loadedDirectories(), false);
    }

    @NotNull
    public BooleanSupplier prepareDeletion(@NotNull final File directory) {
        final Path path = this.normalize(directory.toPath());
        final Path levelDirectory = this.getLevelDirectory();
        final Path container = this.normalize(Bukkit.getWorldContainer().toPath());
        final List<Path> loaded = this.loadedDirectories();
        return () -> this.checkDeletion(directory, path, levelDirectory, container, loaded, true);
    }

    @NotNull
    private List<Path> loadedDirectories() {
        return Bukkit.getWorlds().stream().map(world -> this.normalize(world.getWorldFolder().toPath())).toList();
    }

    private boolean checkDeletion(@NotNull final File directory, @NotNull final Path path, @Nullable final Path levelDirectory,
                                  @NotNull final Path container, @NotNull final List<Path> loaded, final boolean verifyPaths) {
        boolean worldDirectory = (container.equals(path.getParent()))
                && ((!directory.exists()) || (new File(directory, DefaultWorldResolver.LEVEL_FILE).isFile()));

        if (levelDirectory != null) {
            final Path dimensionsDirectory = this.normalize(levelDirectory).resolve(DefaultWorldResolver.DIMENSIONS_DIRECTORY);

            if ((path.startsWith(dimensionsDirectory)) && (path.getNameCount() == dimensionsDirectory.getNameCount() + 2)) {
                if ((verifyPaths) && ((!this.isSafeDirectory(dimensionsDirectory)) || (!this.isSafeDirectory(path.getParent())))) {
                    return false;
                }
                worldDirectory = true;
            }

            if (this.isSamePath(path, levelDirectory)) {
                return false;
            }
        }

        if ((!worldDirectory) || ((verifyPaths) && (!this.isSafeDirectory(path)))) {
            return false;
        }

        try {
            final Path realPath = (!verifyPaths) || (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) ? null : path.toRealPath();

            for (final Path loadedDirectory : loaded) {
                if ((loadedDirectory.startsWith(path)) || ((realPath != null) && (loadedDirectory.toRealPath().startsWith(realPath)))) {
                    return false;
                }
            }
            return true;

        } catch (final IOException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Cannot verify World directory " + path, exception);
            return false;
        }
    }

    private boolean isSafeDirectory(@NotNull final Path directory) {
        return (Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) || (Files.notExists(directory, LinkOption.NOFOLLOW_LINKS));
    }

    @NotNull
    private Path normalize(@NotNull final Path path) {
        return path.toAbsolutePath().normalize();
    }

    private boolean isSamePath(@NotNull final Path first, @NotNull final Path second) {
        if ((Files.exists(first)) && (Files.exists(second))) {
            try {
                return Files.isSameFile(first, second);

            } catch (final IOException exception) {
                this.multiWorldApi.getLogger().log(Level.WARNING, "Can't compare world directories, falling back to path comparison", exception);
            }
        }
        return this.normalize(first).equals(this.normalize(second));
    }

    @Nullable
    public Path getLevelDirectory() {
        if (this.levelDirectoryMethod == null) {
            return null;
        }

        try {
            return (Path) this.levelDirectoryMethod.invoke(Bukkit.getServer());

        } catch (final ReflectiveOperationException exception) {
            this.multiWorldApi.getLogger().log(Level.WARNING, "Can't resolve the level directory, falling back to the legacy world layout", exception);
            return null;
        }
    }

    @Nullable
    private static Method findLevelDirectoryMethod() {
        try {
            final Method method = Server.class.getMethod("getLevelDirectory");

            return Path.class.isAssignableFrom(method.getReturnType()) ? method : null;

        } catch (final NoSuchMethodException exception) {
            return null;
        }
    }

}
