package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.*;

public final class DefaultWorldGroupCreateMenu extends AbstractWorldGroupMenu {

    private static final MultiWorldPermission CREATE = MultiWorldPermission.COMMAND_WORLD_GROUP_CREATE;
    private Integer parentId;
    private int id;
    private String name = "";
    private String displayName = "";
    private TextColor color = NamedTextColor.WHITE;
    private Material icon = Material.GRASS_BLOCK;

    public DefaultWorldGroupCreateMenu(final WorldUser viewer, final Component title, final WorldInventoryMenu parent, final Integer parentId) {
        super(viewer, title, parent);
        this.parentId = parentId;
        while (this.plugin.getGroupRegistry().isRegistered(this.id)) this.id++;
        this.onUpdate();
    }

    public DefaultWorldGroupCreateMenu(final Player player, final Component title, final WorldInventoryMenu parent, final Integer parentId) {
        this(user(player), title, parent, parentId);
    }

    public DefaultWorldGroupCreateMenu(final Player player, final Component title, final WorldInventoryMenu parent) {
        this(player, title, parent, null);
    }

    @Override public void onUpdate() {
        this.clear(true);
        if (!this.allowed(CREATE)) return;
        final Map<String, Component> values = this.preview();
        this.action(10, Material.NAME_TAG, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_NAME_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_NAME_LORE, values,
                event -> this.input(CREATE, this.name, value -> value.matches("[A-Za-z0-9_-]{1,64}"), value -> {
                    this.name = value;
                    if (this.displayName.isBlank()) this.displayName = value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
                    this.onUpdate();
                }));
        this.action(12, Material.PAPER, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ID_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ID_LORE, values,
                event -> this.input(CREATE, String.valueOf(this.id), this::validId, value -> { this.id = Integer.parseInt(value); this.onUpdate(); }));
        this.action(14, Material.OAK_SIGN, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_DISPLAY_NAME_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_DISPLAY_NAME_LORE, values,
                event -> this.input(CREATE, this.displayName, value -> !value.isBlank(), value -> { this.displayName = value; this.onUpdate(); }));
        this.action(16, Material.CHAIN, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_PARENT_GROUP_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_PARENT_GROUP_LORE, values,
                event -> this.input(CREATE, Objects.toString(this.parentId, "none"),
                        value -> "none".equalsIgnoreCase(value) || this.findParent(value).isPresent(),
                        value -> {
                            if ("none".equalsIgnoreCase(value)) this.parentId = null;
                            else this.findParent(value).ifPresent(group -> this.parentId = group.getId());
                            this.onUpdate();
                        }));
        this.action(21, Material.CYAN_DYE, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_COLOR_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_COLOR_LORE, values,
                event -> this.input(CREATE, this.color.asHexString(), value -> this.parseColor(value) != null, value -> { this.color = this.parseColor(value); this.onUpdate(); }));
        this.action(23, this.icon, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ICON_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ICON_LORE, values,
                event -> this.input(CREATE, this.icon.name(), value -> {
                    final Material material = Material.matchMaterial(value);
                    return material != null && material.isItem() && !material.isAir();
                }, value -> { this.icon = Material.matchMaterial(value); this.onUpdate(); }));
        super.setSlot(4, this.item(this.icon, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_OVERVIEW_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_OVERVIEW_LORE, values));
        this.action(49, Material.LIME_DYE, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_CONFIRM_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_CONFIRM_LORE, values,
                event -> {
                    if (this.name.isBlank() || !this.validId(String.valueOf(this.id))) {
                        super.getPlayer().sendMessage(this.text(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_INVALID));
                        return;
                    }
                    final var group = this.plugin.getGroupFactory().builder().id(this.id).parentId(this.parentId).name(this.name)
                            .displayName(this.displayName.isBlank() ? this.name : this.displayName).color(this.color).icon(this.icon)
                            .creatorName(this.viewer.getName()).build();
                    this.mutate(CREATE, () -> {
                        final var result = this.plugin.getGroupManager().create(group);
                        if (result.isSuccess()) return WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_SUCCESS;
                        return result.getFailure() == com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation.CANCELLED_SILENTLY
                                ? null : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED;
                    }, this::close);
                });
    }

    private Optional<com.dev7ex.multiworld.api.world.group.WorldGroup> findParent(final String value) {
        try {
            return this.plugin.getGroupRegistry().find(Integer.parseInt(value));
        } catch (final NumberFormatException exception) {
            return this.plugin.getGroupRegistry().find(value);
        }
    }

    private boolean validId(final String input) {
        try {
            final int id = Integer.parseInt(input);
            return id >= 0 && !this.plugin.getGroupRegistry().isRegistered(id);
        } catch (final NumberFormatException exception) { return false; }
    }

    private TextColor parseColor(final String value) {
        return value.startsWith("#") ? TextColor.fromHexString(value) : NamedTextColor.NAMES.value(value.toLowerCase(Locale.ROOT));
    }

    private Map<String, Component> preview() {
        return Map.of("%group_id%", Component.text(this.id), "%group_name%", Component.text(this.name.isBlank() ? "-" : this.name),
                "%group_display_name%", Component.text(this.displayName.isBlank() ? "-" : this.displayName, this.color),
                "%group_color%", Component.text(this.color.asHexString(), this.color), "%group_icon%", Component.text(this.icon.name()),
                "%creator_name%", Component.text(this.viewer.getName()),
                "%parent_group_display_name%", this.parentId == null ? Component.text("-") : this.plugin.getGroupRegistry().find(this.parentId)
                        .map(group -> group.getColoredDisplayName()).orElse(Component.text("-")));
    }
}
