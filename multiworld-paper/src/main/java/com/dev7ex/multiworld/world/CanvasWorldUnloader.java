package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.world.result.WorldLifecycleResult;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author MGG
 * @since 05.12.2026
 */
public class CanvasWorldUnloader {

    private static final String UNLOAD_METHOD = "unloadWorldAsync";
    private static final long TIMEOUT_TICKS = 1200L;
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

    public static void unload(@NotNull final Logger logger, @NotNull final WorldScheduler scheduler, @NotNull final World world, final boolean save,
                              @NotNull final Consumer<WorldLifecycleResult> callback) {
        final String worldName = world.getName();
        final AtomicBoolean completed = new AtomicBoolean(false);
        final Consumer<Object> resultConsumer = result -> {
            if (!completed.compareAndSet(false, true)) {
                return;
            }
            final String resultName = (result instanceof final Enum<?> enumResult) ? enumResult.name() : String.valueOf(result);

            if (!resultName.equals("SUCCESS")) {
                logger.warning(String.format("Can't unload World %s: %s", worldName, resultName));
            }
            CanvasWorldUnloader.complete(logger, worldName, callback, CanvasWorldUnloader.toLifecycleResult(resultName));
        };

        try {
            CanvasWorldUnloader.UNLOAD_WORLD_ASYNC.invoke(Bukkit.getServer(), world, save, resultConsumer);

        } catch (final InvocationTargetException exception) {
            CanvasWorldUnloader.fail(logger, worldName, exception.getCause() != null ? exception.getCause() : exception, completed, callback);
            return;

        } catch (final IllegalAccessException | RuntimeException | LinkageError exception) {
            CanvasWorldUnloader.fail(logger, worldName, exception, completed, callback);
            return;
        }

        if (completed.get()) {
            return;
        }

        try {
            scheduler.runGlobalLater(CanvasWorldUnloader.TIMEOUT_TICKS, () -> {
                if (completed.get()) {
                    return;
                }
                logger.warning(String.format("Can't unload World %s: the server didn't answer within %d ticks", worldName, CanvasWorldUnloader.TIMEOUT_TICKS));
            });

        } catch (final RuntimeException exception) {
            logger.log(Level.WARNING, String.format("Can't watch the unload of World %s", worldName), exception);
        }
    }

    private static void fail(@NotNull final Logger logger, @NotNull final String worldName, @NotNull final Throwable throwable,
                             @NotNull final AtomicBoolean completed, @NotNull final Consumer<WorldLifecycleResult> callback) {
        logger.log(Level.SEVERE, String.format("Can't unload World %s", worldName), throwable);

        if (completed.compareAndSet(false, true)) {
            CanvasWorldUnloader.complete(logger, worldName, callback, WorldLifecycleResult.FAILED);
        }
    }

    private static void complete(@NotNull final Logger logger, @NotNull final String worldName, @NotNull final Consumer<WorldLifecycleResult> callback,
                                 @NotNull final WorldLifecycleResult result) {
        try {
            callback.accept(result);

        } catch (final RuntimeException exception) {
            logger.log(Level.SEVERE, String.format("The unload callback of World %s failed", worldName), exception);
        }
    }

    @NotNull
    private static WorldLifecycleResult toLifecycleResult(@NotNull final String resultName) {
        return switch (resultName) {
            case "SUCCESS" -> WorldLifecycleResult.SUCCESS;
            case "FAIL_IS_OVERWORLD" -> WorldLifecycleResult.UNSUPPORTED;
            case "FAIL_UNLOAD_EVENT" -> WorldLifecycleResult.CANCELLED;
            default -> WorldLifecycleResult.FAILED;
        };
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
