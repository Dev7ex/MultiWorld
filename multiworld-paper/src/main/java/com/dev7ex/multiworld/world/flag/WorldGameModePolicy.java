package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.Optional;

/** Applies the entry policy on a player's owning thread. */
public final class WorldGameModePolicy {

    private WorldGameModePolicy() {}

    public static Optional<GameMode> configured(final MultiWorldApi api, final WorldContext context) {
        try {
            return api.getFlagManager().resolveConfigured(context, BuiltinWorldFlags.GAME_MODE)
                    .map(com.dev7ex.multiworld.api.world.flag.WorldFlagValue::value);
        } catch (final IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public static void apply(final MultiWorldApi api, final Player player, final boolean restoreDefault) {
        final Optional<GameMode> configured = api.getWorldRegistry().find(player.getWorld()).flatMap(context -> configured(api, context));
        // Do not leak a forced creative/spectator mode into an unmanaged world.
        final GameMode target = configured.orElseGet(() -> restoreDefault ? Bukkit.getDefaultGameMode() : player.getGameMode());
        if (player.getGameMode() != target) player.setGameMode(target);
    }
}
