package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.group.WorldGroupSettingsMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.group.*;
import com.dev7ex.multiworld.inventory.menu.world.group.main.DefaultWorldGroupMainMenu;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class DefaultWorldGroupSettingsMenu extends AbstractWorldGroupMenu implements WorldGroupSettingsMenu {

    private static final MultiWorldPermission MODIFY = MultiWorldPermission.COMMAND_WORLD_GROUP_MODIFY;
    private WorldGroup group;

    public DefaultWorldGroupSettingsMenu(final WorldUser viewer, final Component title, final WorldInventoryMenu parent, final WorldGroup group) {
        super(viewer, title.replaceText(builder -> builder.matchLiteral("%group_colored_display_name%").replacement(group.getColoredDisplayName())), parent);
        this.group = group;
        this.onUpdate();
    }

    public DefaultWorldGroupSettingsMenu(final Player player, final Component title, final WorldInventoryMenu parent, final WorldGroup group) {
        this(user(player), title, parent, group);
    }

    @Override public void onUpdate() {
        this.clear(true);
        final var current = this.plugin.getGroupRegistry().find(this.group.getId());
        if (current.isEmpty()) return;
        this.group = current.get();
        this.populateSettings(super.getPlayer());
        this.populateNavigationBar(super.getPlayer());
    }

    @Override public void populateSettings(@NotNull final Player player) {
        final var values = this.values(this.group);
        super.setSlot(4, this.item(this.group.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_LORE, values));
        if (this.allowed(MODIFY)) {
            this.property(10, Material.NAME_TAG, WorldGroupProperty.NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_NAME_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_NAME_LORE, this.group.getName());
            this.property(12, Material.OAK_SIGN, WorldGroupProperty.DISPLAY_NAME, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DISPLAY_NAME_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DISPLAY_NAME_LORE, this.group.getDisplayName());
            this.property(14, Material.CYAN_DYE, WorldGroupProperty.COLOR, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_COLOR_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_COLOR_LORE, this.group.getColor().asHexString());
            this.property(16, this.group.getIcon(), WorldGroupProperty.ICON, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_ICON_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_ICON_LORE, this.group.getIcon().name());
            if (!this.plugin.getGroupRegistry().isDefaultGroup(this.group)) {
                this.property(19, Material.CHAIN, WorldGroupProperty.PARENT_ID, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_PARENT_GROUP_NAME,
                        WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_PARENT_GROUP_LORE, Objects.toString(this.group.getParentId(), "none"));
            }
        }
        this.action(21, Material.BOOKSHELF, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_SUB_GROUPS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_SUB_GROUPS_LORE, values, event ->
                        this.open(() -> new DefaultWorldGroupMainMenu(this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_TITLE), 1, this.group.getId(), this)));
        this.action(23, Material.GRASS_BLOCK, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_WORLDS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_WORLDS_LORE, values, event ->
                        this.open(() -> new DefaultWorldGroupWorldsMenu(this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_WORLDS_TITLE), this, this.group, 1)));
        if (this.allowed(MultiWorldPermission.COMMAND_WORLD_GROUP_FLAG)) {
            this.action(29, Material.COMPARATOR, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_LORE, values, event ->
                            this.open(() -> new DefaultWorldGroupFlagMenu(this.viewer,
                                    this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_FLAG_TITLE), this, this.group)));
        }
        this.action(25, Material.BOOK, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_INFORMATION_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_INFORMATION_LORE, values, event ->
                        this.command(MultiWorldPermission.COMMAND_WORLD_GROUP_INFO, "world group info " + this.group.getId()));
        if (this.allowed(MultiWorldPermission.COMMAND_WORLD_GROUP_DELETE) && !this.plugin.getGroupRegistry().isDefaultGroup(this.group)) {
            this.action(31, Material.BARRIER, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DELETE_GROUP_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DELETE_GROUP_LORE, values, event ->
                            this.open(() -> new DefaultWorldGroupDeleteMenu(this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_DELETE_TITLE), this, this.group)));
        }
    }

    @Override public void populateNavigationBar(@NotNull final Player player) { }

    @Override @NotNull public WorldGroup getGroup() { return this.group; }

    private void property(final int slot, final Material material, final WorldGroupProperty property,
                          final WorldLocalizationEntry name, final WorldLocalizationEntry lore, final String initial) {
        this.action(slot, material, name, lore, this.values(this.group), event ->
                this.input(MODIFY, initial, value -> this.valid(property, value), value -> {
                    this.mutate(MODIFY, () -> {
                        final Map<WorldGroupProperty, Object> properties = new EnumMap<>(WorldGroupProperty.class);
                        properties.put(property, this.parse(property, value));
                        final var result = this.plugin.getGroupManager().modify(this.group.getId(), properties);
                        if (result.isSuccess()) return WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_SUCCESS;
                        return switch (result.getFailure()) {
                            case CANCELLED_SILENTLY -> null;
                            case DEFAULT_GROUP -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_DEFAULT_GROUP;
                            case CIRCULAR_HIERARCHY -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_CIRCULAR_HIERARCHY;
                            default -> WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED;
                        };
                    }, this::onUpdate);
                }));
    }

    private boolean valid(final WorldGroupProperty property, final String value) {
        try {
            this.parse(property, value);
            return true;
        } catch (final IllegalArgumentException exception) { return false; }
    }

    private Object parse(final WorldGroupProperty property, final String value) {
        if (value.isBlank()) throw new IllegalArgumentException("Empty property");
        return switch (property) {
            case NAME -> {
                if (!value.matches("[A-Za-z0-9_-]{1,64}")) throw new IllegalArgumentException("Invalid name");
                yield value;
            }
            case DISPLAY_NAME -> value;
            case COLOR -> {
                final TextColor color = value.startsWith("#") ? TextColor.fromHexString(value) : NamedTextColor.NAMES.value(value.toLowerCase(Locale.ROOT));
                if (color == null) throw new IllegalArgumentException("Invalid color");
                yield color;
            }
            case ICON -> {
                final Material icon = Material.matchMaterial(value);
                if (icon == null || !icon.isItem() || icon.isAir()) throw new IllegalArgumentException("Invalid icon");
                yield icon;
            }
            case PARENT_ID -> {
                if ("none".equalsIgnoreCase(value)) yield null;
                final WorldGroup parent = this.plugin.getGroupRegistry().find(value)
                        .or(() -> { try { return this.plugin.getGroupRegistry().find(Integer.parseInt(value)); }
                            catch (final NumberFormatException exception) { return Optional.empty(); } })
                        .orElseThrow(() -> new IllegalArgumentException("Unknown group"));
                yield parent.getId();
            }
            default -> throw new IllegalArgumentException("Unsupported property");
        };
    }
}
