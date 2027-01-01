package com.dev7ex.multiworld.scheduler;

import com.dev7ex.multiworld.api.scheduler.WorldSchedulerTask;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;

/**
 * Shared task lifecycle for the Bukkit and Paper scheduler adapters.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
final class DefaultWorldSchedulerTask implements WorldSchedulerTask {

    private final Runnable action;
    private final Runnable retirement;
    private final boolean repeating;
    private final CompletableFuture<Void> completion = new CompletableFuture<>();

    private volatile State state = State.SCHEDULED;
    private volatile boolean running;
    private Runnable cancellation;
    private boolean cancellationInvoked;
    private boolean nativeCancellationRequired;

    DefaultWorldSchedulerTask(@NotNull final Runnable action, @NotNull final Runnable retirement, final boolean repeating) {
        this.action = Objects.requireNonNull(action);
        this.retirement = Objects.requireNonNull(retirement);
        this.repeating = repeating;
    }

    @Override
    @NotNull
    public State getState() {
        return this.state;
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    @Override
    @NotNull
    public CompletableFuture<Void> completion() {
        return this.completion.copy();
    }

    void bind(@NotNull final Runnable cancellation) {
        synchronized (this) {
            this.cancellation = Objects.requireNonNull(cancellation);
        }
        this.cancelNativeIfNeeded();
    }

    void run() {
        synchronized (this) {
            if (this.state != State.SCHEDULED) {
                return;
            }
            this.running = true;
            this.state = State.RUNNING;
        }

        try {
            this.action.run();

        } catch (final RuntimeException | Error exception) {
            this.fail(exception);
            throw exception;

        } finally {
            final boolean completed;
            synchronized (this) {
                this.running = false;
                completed = this.state == State.RUNNING && !this.repeating;
                if (this.state == State.RUNNING) {
                    this.state = completed ? State.COMPLETED : State.SCHEDULED;
                }
            }
            if (completed) {
                this.completion.complete(null);
            }
        }
    }

    @Override
    public boolean cancel() {
        return this.finish(State.CANCELLED, new CancellationException("Scheduler task cancelled"), false, true);
    }

    void retire() {
        this.retire(false);
    }

    void retire(final boolean cancelNative) {
        this.finish(State.RETIRED, new CancellationException("Entity scheduler retired"), true, cancelNative);
    }

    void fail(@NotNull final Throwable failure) {
        this.finish(State.FAILED, failure, false, true);
    }

    private boolean finish(@NotNull final State target, @NotNull final Throwable failure, final boolean notifyRetirement, final boolean cancelNative) {
        synchronized (this) {
            if (this.isDone()) {
                return false;
            }
            this.state = target;
            this.nativeCancellationRequired = cancelNative;
        }

        try {
            this.cancelNativeIfNeeded();
        } catch (final RuntimeException exception) {
            failure.addSuppressed(exception);
        }

        try {
            if (notifyRetirement) {
                this.retirement.run();
            }
        } catch (final RuntimeException exception) {
            failure.addSuppressed(exception);
        } finally {
            this.completion.completeExceptionally(failure);
        }
        return true;
    }

    private void cancelNativeIfNeeded() {
        final Runnable callback;
        synchronized (this) {
            if (this.cancellation == null || this.cancellationInvoked
                    || !this.nativeCancellationRequired) {
                return;
            }
            this.cancellationInvoked = true;
            callback = this.cancellation;
        }
        callback.run();
    }

}
