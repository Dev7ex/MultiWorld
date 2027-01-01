package com.dev7ex.multiworld.api.world.flag.defaults;

import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.type.EnumFlag;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.bukkit.NamespacedKey;

/** Sets a player's game mode on entering a world when explicitly configured. */
public final class GameModeFlag extends EnumFlag<GameMode> {

    public GameModeFlag() {
        super(new NamespacedKey("multiworld", "gamemode"), GameMode.class, GameMode.ADVENTURE,
                Material.IRON_PICKAXE, "Game mode", "Sets the game mode when a player enters the world.");
    }

    @Override
    @NotNull
    public WorldFlagCategory getCategory() {
        return WorldFlagCategory.GAMEPLAY;
    }

}
