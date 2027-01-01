package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Separates personal game modes from temporarily enforced world policies. */
public final class WorldGameModePolicy {

    private static final String PERSONAL_MODE = "personal-game-mode";

    private WorldGameModePolicy() {
    }

    @NotNull
    public static Optional<GameMode> configured(@NotNull final MultiWorldApi api, @NotNull final WorldContext context) {
        return api.getFlagManager().resolveConfigured(context, BuiltinWorldFlags.GAME_MODE)
                .map(com.dev7ex.multiworld.api.world.flag.WorldFlagValue::value);
    }

    @NotNull
    public static Optional<GameMode> configured(@NotNull final MultiWorldApi api, @NotNull final Player player) {
        return api.getWorldRegistry().find(player.getWorld()).flatMap(context -> configured(api, context));
    }

    @Nullable
    public static GameMode remembered(@NotNull final MultiWorldApi api, @NotNull final Player player) {
        final String value = player.getPersistentDataContainer().get(key(api), PersistentDataType.STRING);
        return value == null ? null : GameMode.valueOf(value);
    }

    @NotNull
    public static GameMode personal(@NotNull final MultiWorldApi api, @NotNull final Player player, final boolean wasForced) {
        final GameMode remembered = remembered(api, player);
        if (remembered != null) return remembered;
        return wasForced ? Bukkit.getDefaultGameMode() : player.getGameMode();
    }

    public static void remember(@NotNull final MultiWorldApi api, @NotNull final Player player,
                                @Nullable final GameMode personalMode) {
        if (personalMode == null) {
            player.getPersistentDataContainer().remove(key(api));
        } else {
            player.getPersistentDataContainer().set(key(api), PersistentDataType.STRING, personalMode.name());
        }
    }

    public static void apply(@NotNull final MultiWorldApi api, @NotNull final Player player, final boolean restoreDefault) {
        final Optional<GameMode> configured = configured(api, player);
        // An older installation may have persisted the forced mode in vanilla data without a marker.
        final boolean legacyForced = configured.filter(mode -> mode == player.getGameMode()).isPresent();
        final GameMode personal = personal(api, player, restoreDefault || legacyForced);
        final GameMode target = configured.orElse(personal);
        if (player.getGameMode() != target) player.setGameMode(target);
        if (player.getGameMode() != target) throw new IllegalStateException("Game mode policy could not be applied");
        remember(api, player, configured.isPresent() ? personal : null);
    }

    @NotNull
    private static NamespacedKey key(@NotNull final MultiWorldApi api) {
        return api.createKey(PERSONAL_MODE);
    }

}
