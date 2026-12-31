package com.dev7ex.multiworld.listener.player;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.MultiWorldListener;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerPortalEvent;
import org.jetbrains.annotations.NotNull;

/** Redirects configured vanilla player portals before the access-policy listener. */
public final class WorldPortalLinkListener extends MultiWorldListener {

    public WorldPortalLinkListener(@NotNull final MultiWorldApi api) {
        super(api);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(@NotNull final PlayerPortalEvent event) {
        final WorldContext source = this.multiWorldApi.getWorldRegistry().find(event.getFrom().getWorld()).orElse(null);
        if (source == null) return;
        final WorldEnvironment desired = switch (event.getCause()) {
            case NETHER_PORTAL -> source.getEnvironment() == WorldEnvironment.NORMAL ? WorldEnvironment.NETHER
                    : source.getEnvironment() == WorldEnvironment.NETHER ? WorldEnvironment.NORMAL : null;
            case END_PORTAL -> source.getEnvironment() == WorldEnvironment.NORMAL ? WorldEnvironment.THE_END
                    : source.getEnvironment() == WorldEnvironment.THE_END ? WorldEnvironment.NORMAL : null;
            default -> null;
        };
        if (desired == null) return;
        final var key = source.getLinks().find(desired).orElse(null);
        if (key == null) return;

        final WorldContext target = this.multiWorldApi.getWorldRegistry().find(key).orElse(null);
        final World world = target == null || target.getEnvironment() != desired ? null : target.getWorld();
        if (world == null) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(event.getPlayer(),
                    WorldLocalizationEntry.COMMAND_WORLD_LINK_DESTINATION_UNAVAILABLE));
            return;
        }

        if (!MultiWorldPermission.GUI_WORLD_ACCESS_BYPASS.isGrantedTo(event.getPlayer())
                && !target.getAccessPolicy().permits(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(event.getPlayer(),
                    WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_DENIED));
            return;
        }

        if (event.getCause() == org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.END_PORTAL) {
            event.setTo(world.getSpawnLocation());
            return;
        }

        final Location from = event.getFrom();
        final double scale = desired == WorldEnvironment.NETHER ? 0.125D : 8.0D;
        final double x = Math.max(-29999872D, Math.min(29999872D, from.getX() * scale));
        final double z = Math.max(-29999872D, Math.min(29999872D, from.getZ() * scale));
        final double y = Math.max(world.getMinHeight() + 1, Math.min(world.getMaxHeight() - 2, from.getY()));
        event.setTo(new Location(world, x, y, z, from.getYaw(), from.getPitch()));
    }
}
