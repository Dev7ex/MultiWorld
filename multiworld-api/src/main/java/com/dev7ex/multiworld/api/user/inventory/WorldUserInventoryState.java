package com.dev7ex.multiworld.api.user.inventory;

import org.bukkit.GameMode;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Immutable non-item player state stored alongside an inventory.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public record WorldUserInventoryState(double health, int foodLevel, float saturation,
                                      float exhaustion, int level, float experience,
                                      int totalExperience, int heldItemSlot, GameMode gameMode,
                                      List<PotionEffect> effects) {

    public WorldUserInventoryState {
        if (!Double.isFinite(health) || health < 0 || foodLevel < 0 || foodLevel > 20
                || !Float.isFinite(saturation) || saturation < 0
                || !Float.isFinite(exhaustion) || exhaustion < 0
                || level < 0 || !Float.isFinite(experience) || experience < 0 || experience > 1
                || totalExperience < 0 || heldItemSlot < 0 || heldItemSlot > 8) {
            throw new IllegalArgumentException("Invalid player inventory state");
        }
        Objects.requireNonNull(gameMode);
        effects = List.copyOf(effects);
    }

    @NotNull
    public WorldUserInventoryState withGameMode(@NotNull final GameMode gameMode) {
        return new WorldUserInventoryState(this.health, this.foodLevel, this.saturation, this.exhaustion,
                this.level, this.experience, this.totalExperience, this.heldItemSlot, gameMode, this.effects);
    }

    @NotNull
    public static WorldUserInventoryState empty() {
        return new WorldUserInventoryState(20, 20, 5, 0, 0, 0, 0, 0, GameMode.SURVIVAL, List.of());
    }

}
