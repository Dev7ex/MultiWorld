package com.dev7ex.multiworld.api.confirmation;

import org.jetbrains.annotations.NotNull;

/**
 * Represents a pending confirmation request and manages its timeout lifecycle.
 *
 * @author Dev7ex
 * @since 17.12.2026
 */
public interface WorldConfirmationTask {

    int getToken();

    @NotNull
    WorldConfirmationRequest getRequest();

    void startTimeout(@NotNull final Runnable onTimeout);

    void cancelTimeout();

}