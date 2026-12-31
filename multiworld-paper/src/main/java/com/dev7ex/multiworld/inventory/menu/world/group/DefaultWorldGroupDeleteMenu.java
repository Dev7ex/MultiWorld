package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

/** Explicit two-step group deletion; the manager enforces all protection rules. */
public final class DefaultWorldGroupDeleteMenu extends AbstractWorldGroupMenu {

    private final WorldGroup group;

    public DefaultWorldGroupDeleteMenu(final WorldUser viewer, final Component title, final WorldInventoryMenu parent, final WorldGroup group) {
        super(viewer, title, parent);
        this.group = group;
        this.onUpdate();
    }

    @Override public void onUpdate() {
        this.clear(true);
        super.setSlot(22, this.item(Material.BARRIER, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_DELETE_WARNING_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_DELETE_WARNING_LORE, this.values(this.group)));
        if (this.allowed(MultiWorldPermission.COMMAND_WORLD_GROUP_DELETE)) {
            this.action(49, Material.RED_DYE, WorldLocalizationEntry.INVENTORY_WORLD_GROUP_DELETE_CONFIRM_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_DELETE_CONFIRM_LORE, this.values(this.group),
                    event -> this.mutate(MultiWorldPermission.COMMAND_WORLD_GROUP_DELETE, () -> {
                        final var result = this.plugin.getGroupManager().delete(this.group.getId());
                        if (result.isSuccess()) return WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_SUCCESS;
                        return switch (result.getFailure()) {
                            case DEFAULT_GROUP -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_DEFAULT_GROUP;
                            case HAS_SUB_GROUPS -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_HAS_SUB_GROUPS;
                            case NOT_EMPTY -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_NOT_EMPTY;
                            case CANCELLED_SILENTLY -> null;
                            default -> WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED;
                        };
                    }, () -> this.open(() -> new com.dev7ex.multiworld.inventory.menu.world.group.main.DefaultWorldGroupMainMenu(
                            this.viewer, this.text(WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_TITLE), 1, null, null)), this.values(this.group)));
        }
    }
}
