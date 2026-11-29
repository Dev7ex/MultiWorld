package com.dev7ex.multiworld.api.user;

import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * @author Dev7ex
 * @since 29.11.2026
 */
public interface WorldUserManager {

    void login(@NotNull final UUID uniqueId, @NotNull final String name, @Nullable final WorldUserSkin skin, @Nullable final WorldUser storedUser);

    void logout(@NotNull final UUID uniqueId, @Nullable final Location location);

    void changeWorld(@NotNull final UUID uniqueId, @NotNull final Location from);

}