package com.dev7ex.multiworld.inventory.menu.world.group.main;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.group.main.WorldGroupMainMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.inventory.menu.world.group.*;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class DefaultWorldGroupMainMenu extends AbstractWorldGroupMenu implements WorldGroupMainMenu {

    private final Integer parentId;
    private int page;
    private String query = "";

    public DefaultWorldGroupMainMenu(final WorldUser viewer, final Component title, final int page,
                                     @Nullable final Integer parentId, @Nullable final WorldInventoryMenu parent) {
        super(viewer, title.replaceText(builder -> builder.matchLiteral("%current_page%").replacement(String.valueOf(Math.max(1, page)))), parent);
        this.parentId = parentId;
        this.page = Math.max(1, page);
        this.onUpdate();
    }

    public DefaultWorldGroupMainMenu(final Player player, final Component title, final int page) {
        this(user(player), title, page, null, null);
    }

    public DefaultWorldGroupMainMenu(final Player player, final Component title, final int page, final Integer parentId) {
        this(user(player), title, page, parentId, null);
    }

    @Override public void onUpdate() {
        this.clear(false);
        this.populateGroups(super.getPlayer());
        this.populateNavigationBar(super.getPlayer());
    }

    @Override public void populateNavigationBar(@NotNull final Player player) {
        final int max = Math.max(1, (this.getGroups().size() + 35) / 36);
        this.navigation(this.page, max, next -> { this.page = next; this.onUpdate(); });
        this.action(53, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_SEARCH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_SEARCH_LORE, Map.of("%query%", Component.text(this.query.isBlank() ? "-" : this.query)),
                event -> {
                    if (event.getClick() == ClickType.RIGHT) { this.query = ""; this.page = 1; this.onUpdate(); }
                    else if (event.getClick() == ClickType.LEFT) this.input(MultiWorldPermission.COMMAND_WORLD_GROUP_GUI,
                            this.query, value -> true, value -> { this.query = value; this.page = 1; this.onUpdate(); });
                });
        if (this.allowed(MultiWorldPermission.COMMAND_WORLD_GROUP_CREATE)) {
            this.action(47, Material.CRAFTING_TABLE, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_CREATE_GROUP_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_CREATE_GROUP_LORE, Map.of(), event ->
                            this.open(() -> new DefaultWorldGroupCreateMenu(this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_TITLE), this, this.parentId)));
        }
        if (this.parentId != null) this.plugin.getGroupRegistry().find(this.parentId).ifPresent(group ->
                this.action(46, group.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_NAME,
                        WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_LORE, this.values(group), event ->
                                this.open(() -> new DefaultWorldGroupSettingsMenu(this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_TITLE), this, group))));
    }

    @Override public void populateGroups(@NotNull final Player player) {
        final List<WorldGroup> groups = this.getGroups();
        this.page = Math.min(this.page, Math.max(1, (groups.size() + 35) / 36));
        if (groups.isEmpty()) {
            super.setSlot(22, this.item(Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_EMPTY_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_EMPTY_LORE, Map.of()));
        }
        final int from = (this.page - 1) * 36;
        for (int index = from; index < Math.min(from + 36, groups.size()); index++) {
            final WorldGroup group = groups.get(index);
            this.action(index - from, group.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_GROUP_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_GROUP_LORE, this.values(group), event -> {
                        if (this.plugin.getGroupRegistry().find(group.getId()).isEmpty()) { this.onUpdate(); return; }
                        switch (event.getClick()) {
                            case LEFT -> this.open(() -> new DefaultWorldGroupSettingsMenu(this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_TITLE), this, group));
                            case RIGHT -> this.open(() -> new DefaultWorldGroupMainMenu(this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_TITLE), 1, group.getId(), this));
                            case SHIFT_LEFT -> this.command(MultiWorldPermission.COMMAND_WORLD_GROUP_INFO, "world group info " + group.getId());
                            default -> { }
                        }
                    });
        }
    }

    @Override @NotNull public List<WorldGroup> getGroups() {
        return this.plugin.getGroupRegistry().getGroups(Comparator.naturalOrder()).stream()
                .filter(group -> Objects.equals(group.getParentId(), this.parentId))
                .filter(group -> {
                    final String input = this.query.toLowerCase(Locale.ROOT);
                    return group.getName().toLowerCase(Locale.ROOT).contains(input)
                            || group.getDisplayName().toLowerCase(Locale.ROOT).contains(input)
                            || String.valueOf(group.getId()).contains(input);
                }).toList();
    }
}
