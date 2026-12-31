package com.dev7ex.multiworld.api.world.generator.structure;

import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsFeaturePlanner;
import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import net.kyori.adventure.text.Component;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Initializes generated treasure and guardian spawners using the bounded
 * generation region. Only the chunk owning a tile may initialize it.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class SkylandsStructurePopulator extends BlockPopulator {

    private final SkylandsTerrainProvider terrain;
    private final SkylandsFeaturePlanner planner;

    public SkylandsStructurePopulator(@NotNull final SkylandsTerrainProvider terrain,
                                      @NotNull final SkylandsFeaturePlanner planner) {
        this.terrain = Objects.requireNonNull(terrain);
        this.planner = Objects.requireNonNull(planner);
    }

    @Override
    public void populate(@NotNull final WorldInfo info, @NotNull final Random random,
                         final int chunkX, final int chunkZ, @NotNull final LimitedRegion region) {
        final long seed = info.getSeed();
        final SkylandsTerrainProvider.Island island = this.terrain.islandAt(seed, chunkX * 16 + 8, chunkZ * 16 + 8);

        for (final SkylandsFeaturePlanner.Marker marker : this.planner.markers(island)) {
            if (!owns(chunkX, chunkZ, marker) || !region.isInRegion(marker.x(), marker.y(), marker.z())) {
                continue;
            }

            final BlockState state = region.getBlockState(marker.x(), marker.y(), marker.z());
            if (marker.type() == SkylandsFeaturePlanner.MarkerType.TREASURE && state instanceof final Chest chest) {
                this.fillChest(chest, island.landmark(), seed, marker);
                region.setBlockState(marker.x(), marker.y(), marker.z(), chest);
            } else if (marker.type() == SkylandsFeaturePlanner.MarkerType.GUARDIAN && state instanceof final CreatureSpawner spawner) {
                this.configureSpawner(spawner, SkylandsGuardian.forLandmark(island.landmark()));
                region.setBlockState(marker.x(), marker.y(), marker.z(), spawner);
            }
        }
    }

    private void fillChest(final Chest chest, final SkylandsTerrainProvider.Landmark landmark,
                           final long seed, final SkylandsFeaturePlanner.Marker marker) {
        final Random random = new Random(seed ^ ((long) marker.x() * 341873128712L)
                ^ ((long) marker.z() * 132897987541L) ^ (marker.y() * 0x9E3779B97F4A7C15L));
        final Inventory inventory = chest.getSnapshotInventory();
        inventory.clear();
        chest.setLootTable(null);
        chest.customName(Component.text(switch (landmark) {
            case VAULT -> "Vault of the Winds";
            case SANCTUARY -> "Sanctuary Relics";
            default -> "Forgotten Relics";
        }));

        final List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) slots.add(slot);
        Collections.shuffle(slots, random);

        final List<ItemStack> items = SkylandsLootTable.forLandmark(landmark).roll(random);
        for (int i = 0; i < Math.min(items.size(), slots.size()); i++) {
            inventory.setItem(slots.get(i), items.get(i));
        }
    }

    private void configureSpawner(final CreatureSpawner spawner, final SkylandsGuardian guardian) {
        spawner.setSpawnedType(guardian.type());
        spawner.setMinSpawnDelay(160);
        spawner.setMaxSpawnDelay(420);
        spawner.setDelay(80);
        spawner.setRequiredPlayerRange(16);
        spawner.setSpawnRange(3);
        spawner.setSpawnCount(2);
        spawner.setMaxNearbyEntities(5);
        spawner.getPersistentDataContainer().set(SkylandsGuardian.MARKER, PersistentDataType.STRING, guardian.name());
    }

    private static boolean owns(final int chunkX, final int chunkZ, final SkylandsFeaturePlanner.Marker marker) {
        return Math.floorDiv(marker.x(), 16) == chunkX && Math.floorDiv(marker.z(), 16) == chunkZ;
    }
}
