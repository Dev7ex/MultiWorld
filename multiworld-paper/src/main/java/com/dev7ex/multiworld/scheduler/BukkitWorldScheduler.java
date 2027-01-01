package com.dev7ex.multiworld.scheduler;

import com.dev7ex.multiworld.api.scheduler.WorldSchedulerTask;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Scheduler implementation for traditional single-threaded servers.
 *
 * @author MGG
 * @since 21.11.2026
 */
public class BukkitWorldScheduler extends AbstractWorldScheduler {

    public BukkitWorldScheduler(@NotNull final Plugin plugin) {
        super(plugin);
    }

    @Override
    @NotNull
    public WorldSchedulerTask scheduleGlobal(@NotNull final Runnable task) {
        return this.schedule(false, task, action -> this.plugin.getServer().getScheduler().runTask(this.plugin, action));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runGlobalLater(final long delayTicks, @NotNull final Runnable task) {
        final long delay = Math.max(1L, this.delay(delayTicks));
        return this.schedule(false, task, action -> this.plugin.getServer().getScheduler().runTaskLater(this.plugin, action, delay));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runGlobalTimer(final long delayTicks, final long periodTicks, @NotNull final Runnable task) {
        final long delay = Math.max(1L, this.delay(delayTicks));
        final long period = this.period(periodTicks);
        return this.schedule(true, task, action -> this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, action, delay, period));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runAsync(@NotNull final Runnable task) {
        return this.schedule(false, task, action -> this.plugin.getServer().getScheduler().runTaskAsynchronously(this.plugin, action));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runAsyncLater(final long delay, @NotNull final TimeUnit unit, @NotNull final Runnable task) {
        final long ticks = this.ticks(delay, unit);
        return this.schedule(false, task, action -> this.plugin.getServer().getScheduler().runTaskLaterAsynchronously(this.plugin, action, ticks));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runAsyncTimer(final long delay, final long period, @NotNull final TimeUnit unit,
                                             @NotNull final Runnable task) {
        final long delayTicks = this.ticks(delay, unit);
        final long periodTicks = this.ticks(this.period(period), unit);
        return this.schedule(true, task, action -> this.plugin.getServer().getScheduler()
                .runTaskTimerAsynchronously(this.plugin, action, delayTicks, periodTicks));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnEntity(@NotNull final Entity entity, @NotNull final Runnable task,
                                            @NotNull final Runnable retired) {
        return this.scheduleEntity(entity, false, task, retired,
                action -> this.plugin.getServer().getScheduler().runTask(this.plugin, action));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnEntityLater(@NotNull final Entity entity, final long delayTicks,
                                                @NotNull final Runnable task, @NotNull final Runnable retired) {
        final long delay = Math.max(1L, this.delay(delayTicks));
        return this.scheduleEntity(entity, false, task, retired,
                action -> this.plugin.getServer().getScheduler().runTaskLater(this.plugin, action, delay));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnEntityTimer(@NotNull final Entity entity, final long delayTicks, final long periodTicks,
                                                @NotNull final Runnable task, @NotNull final Runnable retired) {
        final long delay = Math.max(1L, this.delay(delayTicks));
        final long period = this.period(periodTicks);
        return this.scheduleEntity(entity, true, task, retired,
                action -> this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, action, delay, period));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnRegion(@NotNull final Location location, @NotNull final Runnable task) {
        this.snapshot(location);
        return this.scheduleGlobal(task);
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnRegionLater(@NotNull final Location location, final long delayTicks,
                                                @NotNull final Runnable task) {
        this.snapshot(location);
        return this.runGlobalLater(delayTicks, task);
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnRegionTimer(@NotNull final Location location, final long delayTicks,
                                                final long periodTicks, @NotNull final Runnable task) {
        this.snapshot(location);
        return this.runGlobalTimer(delayTicks, periodTicks, task);
    }

    @Override
    public boolean isRegionized() {
        return false;
    }

    @NotNull
    private WorldSchedulerTask schedule(final boolean repeating, @NotNull final Runnable action,
                                        @NotNull final Function<Runnable, BukkitTask> scheduler) {
        return this.submit(repeating, action, task -> task.bind(scheduler.apply(task::run)::cancel));
    }

    @NotNull
    private WorldSchedulerTask scheduleEntity(@NotNull final Entity entity, final boolean repeating,
                                               @NotNull final Runnable action, @NotNull final Runnable retired,
                                               @NotNull final Function<Runnable, BukkitTask> scheduler) {
        Objects.requireNonNull(entity);
        return this.submit(repeating, action, retired, task -> {
            final BukkitTask scheduled = scheduler.apply(() -> {
                // Check liveness on the owning thread, not on the scheduling caller.
                if (entity instanceof final Player player ? !player.isOnline() : !entity.isValid()) {
                    task.retire(true);
                    return;
                }
                task.run();
            });
            task.bind(scheduled::cancel);
        });
    }

}
