package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldGroupSelectMenu extends AbstractWorldContextMenu {
    private static final int PAGE_SIZE = 45;
    private int page = 1;

    public DefaultWorldGroupSelectMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                      @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 6);
        this.onUpdate();
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        final List<WorldGroup> groups = this.plugin.getGroupRegistry().getGroups(Comparator.naturalOrder());
        final int maximum = Math.max(1, (groups.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.min(this.page, maximum);
        final int start = (this.page - 1) * PAGE_SIZE;
        for (int index = start; index < Math.min(start + PAGE_SIZE, groups.size()); index++) {
            final WorldGroup group = groups.get(index);
            this.action(index - start, group.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GROUP_ITEM_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GROUP_ITEM_LORE,
                    MultiWorldPermission.GUI_WORLD_GROUP_ASSIGN, this.value(group.getColoredDisplayName().append(Component.text(" (#" + group.getId() + ")"))),
                    () -> this.change(MultiWorldPermission.GUI_WORLD_GROUP_ASSIGN, false, () -> {
                        if (this.plugin.getGroupRegistry().find(group.getId()).orElse(null) != group) {
                            throw new IllegalStateException("Group is no longer registered");
                        }
                        this.plugin.getWorldRepository().update(this.context, WorldProperty.GROUP_ID, group.getId());
                        this.context.setGroupId(group.getId());
                        this.context.setGroup(group);
                        this.plugin.getFlagManager().refreshGroups();
                    }));
        }
        this.navigation(this.page, maximum, next -> { this.page = next; this.onUpdate(); });
    }
}
