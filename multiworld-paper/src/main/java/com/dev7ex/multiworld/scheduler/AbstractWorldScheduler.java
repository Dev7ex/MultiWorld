package com.dev7ex.multiworld.scheduler;

import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.scheduler.WorldSchedulerTask;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Shared scheduling lifecycle and argument validation.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
abstract class AbstractWorldScheduler implements WorldScheduler {

    protected final Plugin plugin;
    private final Set<DefaultWorldSchedulerTask> tasks = new HashSet<>();
    private boolean shutdown;

    protected AbstractWorldScheduler(@NotNull final Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
    }

    @Override
    @NotNull
    public final WorldSchedulerTask runGlobal(@NotNull final Runnable task) {
        if (this.isGlobalThread()) {
            return this.submit(false, task, () -> {}, DefaultWorldSchedulerTask::run);
        }
        return this.scheduleGlobal(task);
    }

    @NotNull
    protected final WorldSchedulerTask submit(final boolean repeating, @NotNull final Runnable action,
                                              @NotNull final Consumer<DefaultWorldSchedulerTask> scheduler) {
        return this.submit(repeating, action, () -> {}, scheduler);
    }

    @NotNull
    protected final WorldSchedulerTask submit(final boolean repeating, @NotNull final Runnable action,
                                              @NotNull final Runnable retired,
                                              @NotNull final Consumer<DefaultWorldSchedulerTask> scheduler) {
        final DefaultWorldSchedulerTask task = new DefaultWorldSchedulerTask(action, retired, repeating);

        synchronized (this.tasks) {
            if (this.shutdown) {
                throw new RejectedExecutionException("World scheduler is shut down");
            }
            this.tasks.add(task);
        }
        task.completion().whenComplete((ignored, failure) -> {
            synchronized (this.tasks) {
                this.tasks.remove(task);
            }
        });

        try {
            if (!task.isDone()) {
                scheduler.accept(task);
            }
        } catch (final RuntimeException | Error exception) {
            task.fail(exception);
            throw exception;
        }
        return task;
    }

    @Override
    public final void shutdown() {
        final List<DefaultWorldSchedulerTask> snapshot;
        synchronized (this.tasks) {
            this.shutdown = true;
            snapshot = List.copyOf(this.tasks);
        }
        snapshot.forEach(DefaultWorldSchedulerTask::cancel);
    }

    protected final long delay(final long delay) {
        if (delay < 0L) {
            throw new IllegalArgumentException("Task delay must not be negative");
        }
        return delay;
    }

    protected final long period(final long period) {
        if (period <= 0L) {
            throw new IllegalArgumentException("Task period must be positive");
        }
        return period;
    }

    protected final long ticks(final long duration, @NotNull final TimeUnit unit) {
        final long nanos = Objects.requireNonNull(unit).toNanos(this.delay(duration));
        final long tickNanos = TimeUnit.MILLISECONDS.toNanos(50);
        return (nanos / tickNanos) + (nanos % tickNanos == 0 ? 0 : 1);
    }

    @NotNull
    protected final Location snapshot(@NotNull final Location location) {
        final Location copy = Objects.requireNonNull(location).clone();
        if (copy.getWorld() == null || !Double.isFinite(copy.getX())
                || !Double.isFinite(copy.getY()) || !Double.isFinite(copy.getZ())) {
            throw new IllegalArgumentException("Region task requires a valid world and location");
        }
        return copy;
    }

}
