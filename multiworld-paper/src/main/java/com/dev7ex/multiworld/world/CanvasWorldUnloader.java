package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import org.bukkit.Server;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * @author MGG
 * @since 05.12.2026
 */
public class CanvasWorldUnloader {

    private static final String UNLOAD_METHOD = "unloadWorldAsync";
    private static final Method UNLOAD_WORLD_ASYNC = CanvasWorldUnloader.findUnloadMethod();

    private CanvasWorldUnloader() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static boolean isAvailable() {
        return CanvasWorldUnloader.UNLOAD_WORLD_ASYNC != null;
    }

    public static boolean isCanvas(@NotNull final WorldScheduler scheduler) {
        return (scheduler.isRegionized()) && (CanvasWorldUnloader.isAvailable());
    }

    @Nullable
    private static Method findUnloadMethod() {
        try {
            return Server.class.getMethod(CanvasWorldUnloader.UNLOAD_METHOD, World.class, boolean.class, Consumer.class);

        } catch (final NoSuchMethodException | SecurityException | LinkageError exception) {
            return null;
        }
    }

}
