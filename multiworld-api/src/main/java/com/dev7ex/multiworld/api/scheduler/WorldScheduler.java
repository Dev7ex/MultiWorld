package com.dev7ex.multiworld.api.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Platform-independent scheduling for global, asynchronous, entity and
 * location-owned tasks on Bukkit, Paper and Folia.
 *
 * <p>Global is not a substitute for region ownership on Folia. Async tasks
 * must not access server state that requires a particular tick thread.
 * Tick delays are nonnegative; recurring periods must be positive.</p>
 *
 * @author MGG
 * @since 21.11.2026
 */
public interface WorldScheduler {

    // Global scheduler

    /** Runs immediately when the global thread is owned, otherwise schedules a task. */
    @NotNull
    WorldSchedulerTask runGlobal(@NotNull final Runnable task);

    /** Always queues the operation, including when called on the global thread. */
    @NotNull
    WorldSchedulerTask scheduleGlobal(@NotNull final Runnable task);

    @NotNull
    WorldSchedulerTask runGlobalLater(final long delayTicks, @NotNull final Runnable task);

    @NotNull
    WorldSchedulerTask runGlobalTimer(final long delayTicks, final long periodTicks, @NotNull final Runnable task);

    // Asynchronous scheduler

    @NotNull
    WorldSchedulerTask runAsync(@NotNull final Runnable task);

    /** Paper uses wall-clock time; Bukkit adapts the duration to nominal 50 ms ticks. */
    @NotNull
    WorldSchedulerTask runAsyncLater(final long delay, @NotNull final TimeUnit unit, @NotNull final Runnable task);

    @NotNull
    WorldSchedulerTask runAsyncTimer(final long delay, final long period, @NotNull final TimeUnit unit, @NotNull final Runnable task);

    // Entity scheduler

    @NotNull
    default WorldSchedulerTask runOnEntity(@NotNull final Entity entity, @NotNull final Runnable task) {
        return this.runOnEntity(entity, task, () -> {});
    }

    /**
     * Queues an operation on the entity's owning thread. Retirement invokes
     * the callback once if the task can no longer run. The retirement callback
     * is restricted to lightweight, non-world-mutating operations.
     */
    @NotNull
    WorldSchedulerTask runOnEntity(@NotNull final Entity entity, @NotNull final Runnable task, @NotNull final Runnable retired);

    @NotNull
    default WorldSchedulerTask runOnEntityLater(@NotNull final Entity entity, final long delayTicks, @NotNull final Runnable task) {
        return this.runOnEntityLater(entity, delayTicks, task, () -> {});
    }

    @NotNull
    WorldSchedulerTask runOnEntityLater(@NotNull final Entity entity, final long delayTicks,
                                        @NotNull final Runnable task, @NotNull final Runnable retired);

    @NotNull
    default WorldSchedulerTask runOnEntityTimer(@NotNull final Entity entity, final long delayTicks,
                                                final long periodTicks, @NotNull final Runnable task) {
        return this.runOnEntityTimer(entity, delayTicks, periodTicks, task, () -> {});
    }

    @NotNull
    WorldSchedulerTask runOnEntityTimer(@NotNull final Entity entity, final long delayTicks, final long periodTicks,
                                        @NotNull final Runnable task, @NotNull final Runnable retired);

    // Region scheduler

    /** Uses a snapshot of the supplied location; does not follow moving entities. */
    @NotNull
    WorldSchedulerTask runOnRegion(@NotNull final Location location, @NotNull final Runnable task);

    @NotNull
    WorldSchedulerTask runOnRegionLater(@NotNull final Location location, final long delayTicks, @NotNull final Runnable task);

    @NotNull
    WorldSchedulerTask runOnRegionTimer(@NotNull final Location location, final long delayTicks,
                                        final long periodTicks, @NotNull final Runnable task);

    // Thread ownership

    boolean isRegionized();

    default boolean isGlobalThread() {
        return this.isRegionized() ? Bukkit.isGlobalTickThread() : Bukkit.isPrimaryThread();
    }

    default boolean isEntityThread(@NotNull final Entity entity) {
        return this.isRegionized() ? Bukkit.isOwnedByCurrentRegion(entity) : Bukkit.isPrimaryThread();
    }

    default boolean isRegionThread(@NotNull final Location location) {
        return this.isRegionized() ? Bukkit.isOwnedByCurrentRegion(location) : Bukkit.isPrimaryThread();
    }

    // Future-based operations

    @NotNull
    default <T> CompletableFuture<T> supplyGlobal(@NotNull final Supplier<T> supplier) {
        return WorldScheduler.supply(this::runGlobal, supplier);
    }

    @NotNull
    default <T> CompletableFuture<T> supplyAsync(@NotNull final Supplier<T> supplier) {
        return WorldScheduler.supply(this::runAsync, supplier);
    }

    @NotNull
    default <T> CompletableFuture<T> supplyOnEntity(@NotNull final Entity entity, @NotNull final Supplier<T> supplier) {
        return WorldScheduler.supply(task -> this.runOnEntity(entity, task), supplier);
    }

    @NotNull
    default <T> CompletableFuture<T> supplyOnRegion(@NotNull final Location location, @NotNull final Supplier<T> supplier) {
        return WorldScheduler.supply(task -> this.runOnRegion(location, task), supplier);
    }

    private static <T> CompletableFuture<T> supply(@NotNull final Function<Runnable, WorldSchedulerTask> scheduler,
                                                    @NotNull final Supplier<T> supplier) {
        final CompletableFuture<T> future = new CompletableFuture<>();
        final AtomicReference<T> result = new AtomicReference<>();

        try {
            final WorldSchedulerTask task = scheduler.apply(() -> result.set(supplier.get()));
            task.completion().whenComplete((ignored, failure) -> {
                if (failure == null) {
                    future.complete(result.get());
                } else {
                    future.completeExceptionally(failure);
                }
            });
            future.whenComplete((ignored, failure) -> {
                if (future.isCancelled()) {
                    task.cancel();
                }
            });
        } catch (final RuntimeException exception) {
            future.completeExceptionally(exception);
        }
        return future;
    }

    // Compatibility aliases and lifecycle

    /** Legacy alias: queues a global task without returning its handle. */
    default void runTask(@NotNull final Runnable task) {
        this.scheduleGlobal(task);
    }

    /** Legacy alias: starts an asynchronous task without returning its handle. */
    default void runTaskAsynchronously(@NotNull final Runnable task) {
        this.runAsync(task);
    }

    /** Rejects new tasks and cancels outstanding tasks without interrupting running callbacks. */
    void shutdown();

}
