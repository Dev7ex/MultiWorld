package com.dev7ex.multiworld.listener.world;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.MultiWorldListener;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.world.flag.WorldGameModePolicy;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;

/** Event-based flags are evaluated from immutable snapshots on the owning region. */
public final class WorldFlagListener extends MultiWorldListener {

    public WorldFlagListener(@NotNull final MultiWorldApi api) {
        super(api);
    }

    private boolean allows(final World world, final WorldFlag<Boolean> flag) {
        return this.multiWorldApi.getWorldRegistry().find(world).map(context -> {
            try {
                return this.multiWorldApi.getFlagManager().resolveConfigured(context, flag)
                        .map(com.dev7ex.multiworld.api.world.flag.WorldFlagValue::value).orElseGet(flag::getDefaultValue);
            } catch (final IllegalArgumentException exception) {
                // Invalid configs are reported by the manager at load, not on every event.
                return flag.getDefaultValue();
            }
        }).orElse(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCreatureSpawn(final CreatureSpawnEvent event) {
        if (!this.allows(event.getLocation().getWorld(), BuiltinWorldFlags.SPAWN_ENTITIES)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(final BlockBreakEvent event) {
        if (!this.allows(event.getBlock().getWorld(), BuiltinWorldFlags.BLOCK_BREAK)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(final BlockPlaceEvent event) {
        if (!this.allows(event.getBlock().getWorld(), BuiltinWorldFlags.BLOCK_PLACE)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(final EntityDamageEvent event) {
        if (event.getEntity() instanceof Player && event.getCause() == EntityDamageEvent.DamageCause.FALL
                && !this.allows(event.getEntity().getWorld(), BuiltinWorldFlags.FALL_DAMAGE)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHunger(final FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof final Player player && event.getFoodLevel() < player.getFoodLevel()
                && !this.allows(player.getWorld(), BuiltinWorldFlags.HUNGER)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplosion(final EntityExplodeEvent event) {
        if (!this.allows(event.getLocation().getWorld(), BuiltinWorldFlags.EXPLOSION_BLOCK_DAMAGE)) event.blockList().clear();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplosion(final BlockExplodeEvent event) {
        if (!this.allows(event.getBlock().getWorld(), BuiltinWorldFlags.EXPLOSION_BLOCK_DAMAGE)) event.blockList().clear();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginDisable(final org.bukkit.event.server.PluginDisableEvent event) {
        this.multiWorldApi.getFlagRegistry().unregisterAll(event.getPlugin());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(final PlayerJoinEvent event) {
        WorldGameModePolicy.apply(this.multiWorldApi, event.getPlayer(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(final PlayerChangedWorldEvent event) {
        final boolean previousConfigured = this.multiWorldApi.getWorldRegistry().find(event.getFrom())
                .flatMap(context -> WorldGameModePolicy.configured(this.multiWorldApi, context)).isPresent();
        WorldGameModePolicy.apply(this.multiWorldApi, event.getPlayer(), previousConfigured);
    }
}
