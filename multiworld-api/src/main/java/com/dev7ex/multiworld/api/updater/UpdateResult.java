package com.dev7ex.multiworld.api.updater;

import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 29.11.2026
 */
public record UpdateResult(@NotNull String currentVersion, @NotNull String latestVersion,
                           @NotNull UpdateStatus status) {

    public boolean isUpdateAvailable() {
        return this.status == UpdateStatus.UPDATE_AVAILABLE;
    }

}