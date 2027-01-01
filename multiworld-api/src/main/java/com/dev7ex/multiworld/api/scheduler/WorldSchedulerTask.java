package com.dev7ex.multiworld.api.scheduler;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * Represents a scheduled operation independently of the server scheduler.
 *
 * <p>Cancellation prevents subsequent executions; it does not interrupt an
 * invocation that has already started. Recurring tasks complete only when
 * cancelled, retired or failed.</p>
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public interface WorldSchedulerTask {

    enum State {
        SCHEDULED, RUNNING, COMPLETED, CANCELLED, RETIRED, FAILED
    }

    /** Cancels this task if it has not already reached a terminal state. */
    boolean cancel();

    @NotNull
    State getState();

    boolean isRunning();

    default boolean isCancelled() {
        return this.getState() == State.CANCELLED;
    }

    default boolean isDone() {
        return switch (this.getState()) {
            case COMPLETED, CANCELLED, RETIRED, FAILED -> true;
            default -> false;
        };
    }

    /**
     * Returns an independent completion view. Cancelling this view alone
     * does not cancel the underlying task. Call {@link #cancel()} for that.
     * Completion callbacks may run on any scheduler thread.
     */
    @NotNull
    CompletableFuture<Void> completion();

}
