package com.dev7ex.multiworld.api.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Provides utility methods for server platform detection,
 * thread validation and plugin resolution.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
public final class BukkitUtil {

    private static final String PAPER_SCHEDULER_CLASS = "io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler";
    private static final String FOLIA_SERVER_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";

    private static final boolean REGIONIZED = BukkitUtil.isClassPresent(FOLIA_SERVER_CLASS);
    private static final boolean PAPER_SCHEDULER_PRESENT = BukkitUtil.isClassPresent(PAPER_SCHEDULER_CLASS);

    private BukkitUtil() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static void checkPrimaryThread() {
        if (!BukkitUtil.isPrimaryThread()) {
            throw new IllegalStateException("This operation must run on the primary server thread");
        }
    }

    public static void checkGlobalThread() {
        if (!BukkitUtil.isGlobalThread()) {
            throw new IllegalStateException("This operation must run on the global tick thread");
        }
    }

    public static void checkEntityThread(@NotNull final Entity entity) {
        if (!BukkitUtil.isEntityThread(entity)) {
            throw new IllegalStateException("This operation must run on the owning entity thread");
        }
    }

    @NotNull
    public static Optional<Plugin> findPlugin(@NotNull final String name) {
        return Optional.ofNullable(Bukkit.getPluginManager().getPlugin(name));
    }

    @NotNull
    public static Optional<Plugin> findEnabledPlugin(@NotNull final String name) {
        return BukkitUtil.findPlugin(name)
                .filter(Plugin::isEnabled);
    }

    public static boolean isClassPresent(@NotNull final String className) {
        try {
            Class.forName(className, false, BukkitUtil.class.getClassLoader());
            return true;
        } catch (final ClassNotFoundException exception) {
            return false;
        }
    }

    public static boolean isPrimaryThread() {
        return Bukkit.isPrimaryThread();
    }

    public static boolean isGlobalThread() {
        return BukkitUtil.REGIONIZED
                ? Bukkit.isGlobalTickThread()
                : Bukkit.isPrimaryThread();
    }

    public static boolean isEntityThread(@NotNull final Entity entity) {
        return BukkitUtil.REGIONIZED
                ? Bukkit.isOwnedByCurrentRegion(entity)
                : Bukkit.isPrimaryThread();
    }

    public static boolean isFoliaPresent() {
        return BukkitUtil.REGIONIZED;
    }

    public static boolean isPaperSchedulerPresent() {
        return BukkitUtil.PAPER_SCHEDULER_PRESENT;
    }

    public static boolean isRegionized() {
        return BukkitUtil.REGIONIZED;
    }

}