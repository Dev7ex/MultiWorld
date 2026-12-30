package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import com.dev7ex.multiworld.inventory.menu.world.color.DefaultWorldColorSelectMenu;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldAppearanceMenu extends AbstractWorldContextMenu {

    public DefaultWorldAppearanceMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 4);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.action(11, Material.NAME_TAG, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_DISPLAY_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_DISPLAY_LORE,
                MultiWorldPermission.GUI_WORLD_APPEARANCE, this.value(this.context.getDisplayName()), () -> this.input(MultiWorldPermission.GUI_WORLD_APPEARANCE, this.context.getDisplayName(), value -> !value.isBlank() && value.length() <= 64 && value.chars().noneMatch(Character::isISOControl), value -> this.persist(MultiWorldPermission.GUI_WORLD_APPEARANCE, WorldProperty.DISPLAY_NAME, value, this.context::setDisplayName)));
        this.action(13, Material.FIREWORK_STAR, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_COLOR_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_COLOR_LORE,
                MultiWorldPermission.GUI_WORLD_APPEARANCE, this.value(this.context.getColor().asHexString()), () -> this.open(() -> new DefaultWorldColorSelectMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_COLOR_SELECT_TITLE), this, this.context.getColor(), color -> this.persist(MultiWorldPermission.GUI_WORLD_APPEARANCE, WorldProperty.COLOR, color, this.context::setColor))));
        this.action(15, Material.ITEM_FRAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_ICON_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_ICON_LORE,
                MultiWorldPermission.GUI_WORLD_APPEARANCE, this.value(this.context.getIcon().name()), () -> this.open(() -> new DefaultWorldIconSelectMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ICON_TITLE), this, this.context)));

        this.action(22, Material.WRITABLE_BOOK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_DESCRIPTION_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_DESCRIPTION_LORE,
                MultiWorldPermission.GUI_WORLD_APPEARANCE, this.value(this.context.getDescription().isBlank() ? "-" : this.context.getDescription()), () -> this.input(MultiWorldPermission.GUI_WORLD_APPEARANCE, this.context.getDescription(), value -> value.length() <= 50 && value.chars().noneMatch(Character::isISOControl), value -> this.persist(MultiWorldPermission.GUI_WORLD_APPEARANCE, WorldProperty.DESCRIPTION, value, this.context::setDescription)));
    }

}
