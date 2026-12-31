package com.dev7ex.multiworld.listener.world;

import com.dev7ex.multiworld.api.world.generator.structure.SkylandsGuardian;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Skeleton;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Customizes only entities originating from generated Skylands spawners.
 * All modifications use vanilla entity types, equipment and item drops.
 */
public final class SkylandsGuardianListener implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onSpawnerSpawn(@NotNull final SpawnerSpawnEvent event) {
        final CreatureSpawner spawner = event.getSpawner();

        if (spawner == null || !(event.getEntity() instanceof final LivingEntity entity)) {
            return;
        }

        SkylandsGuardian.find(spawner.getPersistentDataContainer().get(SkylandsGuardian.MARKER,
                PersistentDataType.STRING)).filter(guardian -> guardian.type() == entity.getType())
                .ifPresent(guardian -> this.apply(entity, guardian));
    }

    private void apply(final LivingEntity entity, final SkylandsGuardian guardian) {
        entity.getPersistentDataContainer().set(SkylandsGuardian.MARKER, PersistentDataType.STRING, guardian.name());
        entity.customName(Component.text(guardian.displayName(), NamedTextColor.AQUA));
        entity.setCustomNameVisible(false);

        if (entity instanceof Skeleton skeleton) {
            final EntityEquipment equipment = skeleton.getEquipment();
            if (equipment != null) {
                equipment.setHelmet(new ItemStack(Material.IRON_HELMET));
                equipment.setHelmetDropChance(0.0F);
                equipment.setItemInMainHand(new ItemStack(Material.BOW));
                equipment.setItemInMainHandDropChance(0.0F);
            }
        }
    }

    @EventHandler
    public void onDeath(@NotNull final EntityDeathEvent event) {
        final LivingEntity entity = event.getEntity();
        if (entity.getKiller() == null) return;

        SkylandsGuardian.find(entity.getPersistentDataContainer().get(SkylandsGuardian.MARKER,
                PersistentDataType.STRING)).ifPresent(guardian -> {
            if (ThreadLocalRandom.current().nextDouble() < 0.22) {
                final Material reward = guardian == SkylandsGuardian.TEMPEST_KEEPER
                        ? Material.WIND_CHARGE : Material.AMETHYST_SHARD;
                event.getDrops().add(new ItemStack(reward, 1));
            }
        });
    }
}
