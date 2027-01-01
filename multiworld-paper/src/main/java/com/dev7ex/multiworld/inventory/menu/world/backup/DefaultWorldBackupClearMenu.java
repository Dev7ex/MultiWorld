package com.dev7ex.multiworld.inventory.menu.world.backup;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.inventory.menu.world.AbstractWorldContextMenu;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.logging.Level;

/** Explicit confirmation for deleting all backups of one world. */
public final class DefaultWorldBackupClearMenu extends AbstractWorldContextMenu {
    private boolean running;

    public DefaultWorldBackupClearMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                       @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 3);
        this.onUpdate();
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.info(13, Material.TNT, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BACKUP_CLEAR_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BACKUP_CLEAR_LORE,
                this.value(this.plugin.getBackupRegistry().getBackupCount(this.context)));
        this.action(11, Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CANCEL, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CANCEL_LORE,
                MultiWorldPermission.COMMAND_WORLD_BACKUP_CLEAR, Map.of(), this::back);
        super.registerNavigationSlot(11);
        this.action(15, Material.RED_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CONFIRM, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CONFIRM_LORE,
                MultiWorldPermission.COMMAND_WORLD_BACKUP_CLEAR, Map.of(), this::clearBackups);
    }

    private void clearBackups() {
        if (this.running || !this.allowed(MultiWorldPermission.COMMAND_WORLD_BACKUP_CLEAR)
                || this.plugin.getBackupRegistry().isLocked(this.context)) return;
        this.running = true;
        try {
            this.plugin.getBackupFactory().clear(super.getPlayer(), this.context).whenComplete((count, failure) -> this.later(() -> {
                this.running = false;
                if (failure != null) {
                    this.plugin.getLogger().log(Level.WARNING, "Failed to clear backups", failure);
                    this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED);
                } else if (this.visible()) {
                    this.onUpdate();
                }
            }));
        } catch (final RuntimeException exception) {
            this.running = false;
            this.plugin.getLogger().log(Level.WARNING, "Failed to clear backups", exception);
            this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED);
        }
    }
}
