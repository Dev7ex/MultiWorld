package com.dev7ex.multiworld.scheduler;

import com.dev7ex.multiworld.api.scheduler.WorldSchedulerTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Routes tasks to Paper's global, async, entity and region schedulers.
 *
 * @author MGG
 * @since 21.11.2026
 */
public class PaperWorldScheduler extends AbstractWorldScheduler {

    private final boolean regionized;

    public PaperWorldScheduler(@NotNull final Plugin plugin, final boolean regionized) {
        super(plugin);
        this.regionized = regionized;
    }

    @Override
    @NotNull
    public WorldSchedulerTask scheduleGlobal(@NotNull final Runnable task) {
        return this.schedule(false, task, action -> this.plugin.getServer().getGlobalRegionScheduler().run(this.plugin, action));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runGlobalLater(final long delayTicks, @NotNull final Runnable task) {
        final long delay = Math.max(1L, this.delay(delayTicks));
        return this.schedule(false, task, action -> this.plugin.getServer().getGlobalRegionScheduler()
                .runDelayed(this.plugin, action, delay));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runGlobalTimer(final long delayTicks, final long periodTicks, @NotNull final Runnable task) {
        final long delay = Math.max(1L, this.delay(delayTicks));
        final long period = this.period(periodTicks);
        return this.schedule(true, task, action -> this.plugin.getServer().getGlobalRegionScheduler()
                .runAtFixedRate(this.plugin, action, delay, period));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runAsync(@NotNull final Runnable task) {
        return this.schedule(false, task, action -> this.plugin.getServer().getAsyncScheduler().runNow(this.plugin, action));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runAsyncLater(final long delay, @NotNull final TimeUnit unit, @NotNull final Runnable task) {
        Objects.requireNonNull(unit);
        this.delay(delay);
        if (delay == 0L) {
            return this.runAsync(task);
        }
        return this.schedule(false, task, action -> this.plugin.getServer().getAsyncScheduler()
                .runDelayed(this.plugin, action, delay, unit));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runAsyncTimer(final long delay, final long period, @NotNull final TimeUnit unit,
                                             @NotNull final Runnable task) {
        Objects.requireNonNull(unit);
        this.delay(delay);
        this.period(period);
        return this.schedule(true, task, action -> this.plugin.getServer().getAsyncScheduler()
                .runAtFixedRate(this.plugin, action, delay, period, unit));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnEntity(@NotNull final Entity entity, @NotNull final Runnable task,
                                            @NotNull final Runnable retired) {
        Objects.requireNonNull(entity);
        return this.scheduleEntity(false, task, retired,
                (action, retirement) -> entity.getScheduler().run(this.plugin, action, retirement));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnEntityLater(@NotNull final Entity entity, final long delayTicks,
                                                @NotNull final Runnable task, @NotNull final Runnable retired) {
        Objects.requireNonNull(entity);
        final long delay = Math.max(1L, this.delay(delayTicks));
        return this.scheduleEntity(false, task, retired,
                (action, retirement) -> entity.getScheduler().runDelayed(this.plugin, action, retirement, delay));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnEntityTimer(@NotNull final Entity entity, final long delayTicks, final long periodTicks,
                                                @NotNull final Runnable task, @NotNull final Runnable retired) {
        Objects.requireNonNull(entity);
        final long delay = Math.max(1L, this.delay(delayTicks));
        final long period = this.period(periodTicks);
        return this.scheduleEntity(true, task, retired,
                (action, retirement) -> entity.getScheduler().runAtFixedRate(this.plugin, action, retirement, delay, period));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnRegion(@NotNull final Location location, @NotNull final Runnable task) {
        final Location target = this.snapshot(location);
        return this.schedule(false, task, action -> this.plugin.getServer().getRegionScheduler().run(this.plugin, target, action));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnRegionLater(@NotNull final Location location, final long delayTicks,
                                                @NotNull final Runnable task) {
        final Location target = this.snapshot(location);
        final long delay = Math.max(1L, this.delay(delayTicks));
        return this.schedule(false, task, action -> this.plugin.getServer().getRegionScheduler()
                .runDelayed(this.plugin, target, action, delay));
    }

    @Override
    @NotNull
    public WorldSchedulerTask runOnRegionTimer(@NotNull final Location location, final long delayTicks,
                                                final long periodTicks, @NotNull final Runnable task) {
        final Location target = this.snapshot(location);
        final long delay = Math.max(1L, this.delay(delayTicks));
        final long period = this.period(periodTicks);
        return this.schedule(true, task, action -> this.plugin.getServer().getRegionScheduler()
                .runAtFixedRate(this.plugin, target, action, delay, period));
    }

    @NotNull
    public Plugin getPlugin() {
        return this.plugin;
    }

    @Override
    public boolean isRegionized() {
        return this.regionized;
    }

    @NotNull
    private WorldSchedulerTask schedule(final boolean repeating, @NotNull final Runnable action,
                                        @NotNull final Function<Consumer<ScheduledTask>, ScheduledTask> scheduler) {
        return this.submit(repeating, action, task -> {
            final ScheduledTask scheduled = scheduler.apply(ignored -> task.run());
            task.bind(scheduled::cancel);
        });
    }

    @NotNull
    private WorldSchedulerTask scheduleEntity(final boolean repeating, @NotNull final Runnable action,
                                               @NotNull final Runnable retired,
                                               @NotNull final BiFunction<Consumer<ScheduledTask>, Runnable, ScheduledTask> scheduler) {
        return this.submit(repeating, action, retired, task -> {
            final ScheduledTask scheduled = scheduler.apply(ignored -> task.run(), task::retire);
            if (scheduled == null) {
                task.retire();
                return;
            }
            task.bind(scheduled::cancel);
        });
    }

}
