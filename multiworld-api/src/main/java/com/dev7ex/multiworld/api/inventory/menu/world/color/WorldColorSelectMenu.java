package com.dev7ex.multiworld.api.inventory.menu.world.color;

import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;

/**
 * Represents a reusable selector for world and group presentation colors.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public interface WorldColorSelectMenu {

    @NotNull
    TextColor getSelectedColor();

}
