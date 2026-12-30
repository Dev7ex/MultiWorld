package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldInventoryStatusMenu extends AbstractWorldContextMenu {

    public DefaultWorldInventoryStatusMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 3);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.info(13, Material.ENDER_CHEST, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_INVENTORY_STATUS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_INVENTORY_STATUS_LORE, Map.of());
    }

}
