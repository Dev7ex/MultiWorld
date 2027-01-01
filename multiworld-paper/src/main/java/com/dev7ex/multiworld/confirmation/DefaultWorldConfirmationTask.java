package com.dev7ex.multiworld.confirmation;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRequest;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationTask;
import com.dev7ex.multiworld.api.scheduler.WorldSchedulerTask;
import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Objects;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
public final class DefaultWorldConfirmationTask implements WorldConfirmationTask {

    private final MultiWorldApi multiWorldApi;

    @Getter(AccessLevel.PUBLIC)
    private final int token;

    @Getter(AccessLevel.PUBLIC)
    private final WorldConfirmationRequest request;

    private boolean started;
    private boolean cancelled;
    private WorldSchedulerTask timeoutTask;

    public DefaultWorldConfirmationTask(@NotNull final MultiWorldApi multiWorldApi, final int token, @NotNull final WorldConfirmationRequest request) {
        this.multiWorldApi = multiWorldApi;
        this.token = token;
        this.request = request;
    }

    @Override
    public synchronized void startTimeout(@NotNull final Runnable onTimeout) {
        Objects.requireNonNull(onTimeout, "onTimeout");

        if (this.started || this.cancelled) {
            return;
        }
        final Duration timeout = this.request.getTimeout();

        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("Timeout must be positive");
        }
        final long milliseconds = timeout.toMillis();
        final long ticks = Math.max(1L, (milliseconds / 50L) + (milliseconds % 50L == 0L ? 0L : 1L));

        this.started = true;

        try {
            this.timeoutTask = this.multiWorldApi.getScheduler().runGlobalLater(ticks, () -> this.handleTimeout(onTimeout));
        } catch (final RuntimeException exception) {
            this.started = false;
            throw exception;
        }
    }

    @Override
    public synchronized void cancelTimeout() {
        this.cancelled = true;
        if (this.timeoutTask != null) {
            this.timeoutTask.cancel();
            this.timeoutTask = null;
        }
    }

    private void handleTimeout(@NotNull final Runnable onTimeout) {
        synchronized (this) {
            if (this.cancelled) {
                return;
            }
            this.cancelled = true;
            this.timeoutTask = null;
        }
        onTimeout.run();
    }

}