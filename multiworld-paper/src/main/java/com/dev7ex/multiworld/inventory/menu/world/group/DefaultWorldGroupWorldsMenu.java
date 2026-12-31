package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldSettingsMenu;
import net.kyori.adventure.text.Component;
import org.bukkit.event.inventory.ClickType;

import java.util.List;
import java.util.Map;

/** Displays worlds directly assigned to the selected group. */
public final class DefaultWorldGroupWorldsMenu extends AbstractWorldGroupMenu {

    private final WorldGroup group;
    private int page;

    public DefaultWorldGroupWorldsMenu(final WorldUser viewer, final Component title, final WorldInventoryMenu parent,
                                       final WorldGroup group, final int page) {
        super(viewer, title.replaceText(builder -> builder.matchLiteral("%group_colored_display_name%").replacement(group.getColoredDisplayName())), parent);
        this.group = group;
        this.page = Math.max(1, page);
        this.onUpdate();
    }

    @Override public void onUpdate() {
        this.clear(false);
        final List<WorldContext> worlds = this.plugin.getWorldRegistry().getWorlds().stream()
                .filter(world -> world.getGroupId() == this.group.getId()).sorted().toList();
        final int max = Math.max(1, (worlds.size() + 35) / 36);
        this.page = Math.min(this.page, max);
        final int from = (this.page - 1) * 36;
        for (int i = from; i < Math.min(from + 36, worlds.size()); i++) {
            final WorldContext world = worlds.get(i);
            this.action(i - from, world.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_GROUP_WORLDS_ITEM_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_WORLDS_ITEM_LORE, Map.of(
                            "%world_colored_display_name%", world.getColoredDisplayName(), "%world_name%", Component.text(world.getName()),
                            "%world_status%", this.text(world.isLoaded() ? WorldLocalizationEntry.COMMAND_WORLD_LIST_STATUS_LOADED : WorldLocalizationEntry.COMMAND_WORLD_LIST_STATUS_UNLOADED)),
                    event -> {
                        if (event.getClick() == ClickType.LEFT && this.allowed(MultiWorldPermission.COMMAND_WORLD_INFO)) {
                            this.open(() -> new DefaultWorldSettingsMenu(this.viewer, this.plugin.getLocalizationManager().resolveComponent(super.getPlayer(),
                                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_TITLE).replaceText(builder -> builder.matchLiteral("%world_name%").replacement(world.getName())), this, world));
                        } else if (event.getClick() == ClickType.RIGHT) {
                            this.command(MultiWorldPermission.COMMAND_WORLD_TELEPORT, "world teleport " + world.getName());
                        }
                    });
        }
        this.navigation(this.page, max, next -> { this.page = next; this.onUpdate(); });
    }
}
