package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldSpawnMenu extends AbstractWorldContextMenu {

    public DefaultWorldSpawnMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 3);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.snapshot(world -> {
            final Location location = world.getSpawnLocation();
            return new Spawn(location, world.getMinHeight(), world.getMaxHeight());
        }, this::render);
    }

    private void render(final Spawn spawn) {
        final Location location = spawn.location();
        final String value = location.getBlockX() + " " + location.getBlockY() + " " + location.getBlockZ() + " " + location.getYaw();
        this.action(11, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_CURRENT_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_CURRENT_LORE,
                MultiWorldPermission.COMMAND_WORLD_SETSPAWN, this.value(value), () -> this.input(MultiWorldPermission.COMMAND_WORLD_SETSPAWN, value, input -> valid(input, spawn.minY(), spawn.maxY()), input -> this.change(MultiWorldPermission.COMMAND_WORLD_SETSPAWN, world -> { final String[] p = input.trim().split("\\s+"); world.setSpawnLocation(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Float.parseFloat(p[3])); })));
        this.action(13, Material.ENDER_PEARL, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_TELEPORT_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_TELEPORT_LORE,
                MultiWorldPermission.COMMAND_WORLD_TELEPORT, Map.of(), () -> { if (!super.getPlayer().hasPermission("multiworld.command.world.teleport." + this.context.getName())) return; if (this.context.getWorld() != location.getWorld()) return; super.getPlayer().closeInventory(InventoryCloseEvent.Reason.PLUGIN); super.getPlayer().teleportAsync(location, PlayerTeleportEvent.TeleportCause.PLUGIN); });
        if (super.getPlayer().getWorld() == this.context.getWorld()) {
        this.action(15, Material.RECOVERY_COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_HERE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_HERE_LORE,
                MultiWorldPermission.COMMAND_WORLD_SETSPAWN, Map.of(), () -> { if (super.getPlayer().getWorld() == this.context.getWorld()) this.command(MultiWorldPermission.COMMAND_WORLD_SETSPAWN, "world setspawn"); });
        }
    }

    private static boolean valid(final String input, final int minY, final int maxY) {
        final String[] p = input.trim().split("\\s+");
        if (p.length != 4) return false;
        try {
            final int x = Integer.parseInt(p[0]);
            final int y = Integer.parseInt(p[1]);
            final int z = Integer.parseInt(p[2]);
            final float yaw = Float.parseFloat(p[3]);
            return Math.abs((long) x) <= 29999984 && Math.abs((long) z) <= 29999984
                    && y >= minY && y < maxY && Float.isFinite(yaw) && yaw >= -360 && yaw <= 360;
        } catch (final NumberFormatException exception) { return false; }
    }

    private record Spawn(Location location, int minY, int maxY) {}

}
