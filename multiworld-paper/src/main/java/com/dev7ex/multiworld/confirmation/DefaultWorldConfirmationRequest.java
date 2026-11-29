package com.dev7ex.multiworld.confirmation;

import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRequest;
import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;

/**
 * @author Dev7ex
 * @since 31.05.2025
 */
@Getter(AccessLevel.PUBLIC)
public class DefaultWorldConfirmationRequest implements WorldConfirmationRequest {


    @Override
    public @NotNull Runnable getAction() {
        return null;
    }

    @Override
    public @NotNull Instant getCreatedAt() {
        return null;
    }

    @Override
    public @NotNull Duration getTimeout() {
        return null;
    }

    @Override
    public void confirm() {

    }

    @Override
    public void cancel() {

    }
}
