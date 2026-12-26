package com.dev7ex.multiworld.api.user.inventory;

import com.dev7ex.multiworld.api.world.WorldContext;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Switches the inventory of players depending on the inventory flag of the world they are in.
 *
 * <p>A world has its own inventory if its own flag or the flag of its group is set.</p>
 *
 * @author Dev7ex
 * @since 26.12.2026
 */
public interface WorldUserInventoryManager {

    boolean isSeparated(@NotNull final WorldContext context);

    @NotNull
    WorldUserInventoryScope resolveScope(@NotNull final WorldContext context);

    /**
     * Makes the live inventory of the player match the world the player is in.
     *
     * <p>Must be called on the thread owning the player.</p>
     *
     * @param player the player to synchronize
     */
    void synchronize(@NotNull final Player player);

    /**
     * Synchronizes all online players on their own threads, for example after a flag changed.
     */
    void synchronizeAll();

}
