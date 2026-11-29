package com.dev7ex.multiworld.api.confirmation;

import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;

/**
 * @author Dev7ex
 * @since 31.05.2025
 */
public interface WorldConfirmationRequest {

    @NotNull
    Runnable getAction();

    @NotNull
    Instant getCreatedAt();

    @NotNull
    Duration getTimeout();

    @NotNull
    default Instant getExpiresAt() {
        return this.getCreatedAt().plus(this.getTimeout());
    }

    default boolean isExpired() {
        return !Instant.now().isBefore(this.getExpiresAt());
    }

    default boolean isValid() {
        return !this.isExpired();
    }

    void confirm();

    void cancel();

}