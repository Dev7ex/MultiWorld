package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.inventory.menu.world.flag.DefaultWorldFlagSelectMenu;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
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
        final WorldFlagPresentation presentation = new WorldFlagPresentation(this.plugin);
        Map<String, Component> placeholders;
        try {
            final var value = this.plugin.getFlagManager().resolveConfigured(this.context, BuiltinWorldFlags.INVENTORY)
                    .orElse(new WorldFlagValue<>(BuiltinWorldFlags.INVENTORY.getDefaultValue(), WorldFlagValue.Source.DEFAULT, true));
            placeholders = Map.of("%value%", presentation.value(super.getPlayer(), value.value()),
                    "%source%", presentation.source(super.getPlayer(), value, false));
        } catch (final IllegalArgumentException exception) {
            placeholders = Map.of("%value%", Component.text("-"),
                    "%source%", this.text(WorldLocalizationEntry.FLAG_SOURCE_INVALID));
        }

        this.info(13, Material.ENDER_CHEST, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_INVENTORY_STATUS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_INVENTORY_STATUS_LORE, placeholders);
        this.action(15, Material.COMPARATOR, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_LORE, MultiWorldPermission.GUI_WORLD_FLAGS,
                Map.of(), () -> this.open(() -> new DefaultWorldFlagSelectMenu(this.viewer,
                        this.title(WorldLocalizationEntry.INVENTORY_WORLD_FLAG_TITLE), this, this.context)));
    }

}
