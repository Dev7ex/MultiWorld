package com.dev7ex.multiworld.listener.player;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.MultiWorldListener;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.spigotmc.event.player.PlayerSpawnLocationEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Enforces the same immutable admission policy for portal, teleport, login and respawn destinations. */
public final class WorldAccessListener extends MultiWorldListener {

    public WorldAccessListener(@NotNull final MultiWorldApi api) {
        super(api);
    }

    private boolean permits(final Player player, @Nullable final World destination) {
        if (destination == null || MultiWorldPermission.GUI_WORLD_ACCESS_BYPASS.isGrantedTo(player)) return true;
        return this.multiWorldApi.getWorldRegistry().find(destination)
                .map(context -> context.getAccessPolicy().permits(player.getUniqueId())).orElse(true);
    }

    private void denied(final Player player) {
        player.sendMessage(this.multiWorldApi.getLocalizationManager().resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_DENIED));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(final PlayerTeleportEvent event) {
        if (event.getTo() != null && event.getFrom().getWorld() != event.getTo().getWorld()
                && !this.permits(event.getPlayer(), event.getTo().getWorld())) {
            event.setCancelled(true);
            this.denied(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPortal(final PlayerPortalEvent event) {
        this.onTeleport(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawn(final PlayerSpawnLocationEvent event) {
        if (!this.permits(event.getPlayer(), event.getSpawnLocation().getWorld())) {
            final Location fallback = this.fallback(event.getPlayer());
            if (fallback != null) event.setSpawnLocation(fallback);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(final PlayerRespawnEvent event) {
        if (!this.permits(event.getPlayer(), event.getRespawnLocation().getWorld())) {
            final Location fallback = this.fallback(event.getPlayer());
            if (fallback != null) event.setRespawnLocation(fallback);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(final PlayerChangedWorldEvent event) {
        this.checkAdmission(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(final org.bukkit.event.player.PlayerJoinEvent event) {
        this.checkAdmission(event.getPlayer());
    }

    private void checkAdmission(final Player player) {
        if (this.permits(player, player.getWorld())) return;
        this.multiWorldApi.getScheduler().runOnEntity(player, () -> {
            if (this.permits(player, player.getWorld())) return;
            final Location fallback = this.fallback(player);
            if (fallback == null) {
                player.kick(this.multiWorldApi.getLocalizationManager().resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_DENIED));
                return;
            }
            player.teleportAsync(fallback, PlayerTeleportEvent.TeleportCause.PLUGIN).whenComplete((success, error) -> {
                if (error != null || !Boolean.TRUE.equals(success)) {
                    this.multiWorldApi.getScheduler().runOnEntity(player, () -> {
                        if (!this.permits(player, player.getWorld())) {
                            player.kick(this.multiWorldApi.getLocalizationManager().resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_DENIED));
                        }
                    });
                }
            });
        });
    }

    @Nullable
    private Location fallback(final Player player) {
        final WorldContext context = this.multiWorldApi.getWorldRegistry().findDefaultWorld().orElse(null);
        final World world = context == null ? null : context.getWorld();
        return world == null || !this.permits(player, world) ? null : world.getSpawnLocation();
    }
}
