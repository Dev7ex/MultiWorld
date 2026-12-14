package com.dev7ex.multiworld.api.util;

import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

public final class BukkitUtil {

    private static final boolean REGIONIZED = BukkitUtil.isClassPresent("io.papermc.paper.threadedregions.RegionizedServer");
    private static final String PAPER_SCHEDULER_CLASS = "io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler";
    private static final String FOLIA_SERVER_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";


    private BukkitUtil() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static void checkPrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException(
                    "This operation must run on the primary server thread"
            );
        }
    }

    public static void checkGlobalThread() {
        final boolean global = BukkitUtil.REGIONIZED ? Bukkit.isGlobalTickThread() : Bukkit.isPrimaryThread();

        if (!global) {
            throw new IllegalStateException(
                    "This operation must run on the global tick thread"
            );
        }
    }

    public static boolean isClassPresent(@NotNull final String className) {
        try {
            Class.forName(className, false, BukkitUtil.class.getClassLoader());
            return true;

        } catch (final ClassNotFoundException exception) {
            return false;
        }
    }

    public static boolean isFoliaPresent() {
        return BukkitUtil.isClassPresent(BukkitUtil.FOLIA_SERVER_CLASS);
    }

    public static boolean isPaperSchedulerPresent() {
        return BukkitUtil.isClassPresent(BukkitUtil.PAPER_SCHEDULER_CLASS);
    }

}
