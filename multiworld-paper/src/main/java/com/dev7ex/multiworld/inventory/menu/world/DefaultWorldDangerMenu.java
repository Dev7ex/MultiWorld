package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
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
public final class DefaultWorldDangerMenu extends AbstractWorldContextMenu {
    private final boolean delete;
    private boolean submitted;

    public DefaultWorldDangerMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                  @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context,
                                  final boolean delete) {
        super(viewer, title, parent, context, 3);
        this.delete = delete;
        this.onUpdate();
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        final MultiWorldPermission permission = this.delete ? MultiWorldPermission.COMMAND_WORLD_DELETE : MultiWorldPermission.COMMAND_WORLD_UNLOAD;
        this.info(13, Material.BARRIER, this.delete ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_DANGER_DELETE_NAME : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_DANGER_UNLOAD_NAME,
                this.delete ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_DANGER_DELETE_LORE : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_DANGER_UNLOAD_LORE, Map.of());
        this.action(11, Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CANCEL, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CANCEL_LORE,
                permission, Map.of(), this::back);
        super.registerNavigationSlot(11);
        this.action(15, Material.RED_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CONFIRM, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CONFIRM_LORE,
                permission, Map.of(), () -> {
                    if (this.submitted) return;
                    this.submitted = true;
                    if (this.delete) {
                        final var player = super.getPlayer();
                        player.closeInventory(org.bukkit.event.inventory.InventoryCloseEvent.Reason.PLUGIN);
                        this.plugin.getScheduler().runGlobal(() -> {
                            if (this.registered() && !this.plugin.getBackupRegistry().isLocked(this.context)) {
                                this.plugin.getWorldFactory().delete(player, this.context, result -> { });
                            } else {
                                this.later(() -> this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_UNAVAILABLE));
                            }
                        });
                    } else {
                        this.command(permission, "world unload " + this.context.getName());
                    }
                });
    }
}
