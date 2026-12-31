package com.dev7ex.multiworld.api.world.generator.structure;

import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Weighted Vanilla-item tables for the different Skylands landmarks.
 * A local deterministic random source is supplied by the populator.
 */
public enum SkylandsLootTable {

    RUIN(4, 6, List.of(
            new Entry(Material.AMETHYST_SHARD, 2, 8, 24),
            new Entry(Material.GOLD_INGOT, 1, 4, 12),
            new Entry(Material.BREAD, 2, 5, 18),
            new Entry(Material.EXPERIENCE_BOTTLE, 1, 4, 15),
            new Entry(Material.ENDER_PEARL, 1, 2, 8),
            new Entry(Material.SPYGLASS, 1, 1, 5),
            new Entry(Material.GOLDEN_APPLE, 1, 1, 2)
    )),
    SANCTUARY(5, 7, List.of(
            new Entry(Material.AMETHYST_SHARD, 4, 12, 20),
            new Entry(Material.IRON_INGOT, 2, 7, 16),
            new Entry(Material.GLOWSTONE_DUST, 3, 10, 14),
            new Entry(Material.GOLDEN_CARROT, 2, 6, 12),
            new Entry(Material.PHANTOM_MEMBRANE, 1, 3, 8),
            new Entry(Material.WIND_CHARGE, 2, 6, 10),
            new Entry(Material.DIAMOND, 1, 2, 4),
            new Entry(Material.GOLDEN_APPLE, 1, 1, 3),
            new Entry(Material.MUSIC_DISC_OTHERSIDE, 1, 1, 1)
    )),
    VAULT(6, 9, List.of(
            new Entry(Material.AMETHYST_SHARD, 4, 16, 24),
            new Entry(Material.IRON_INGOT, 3, 9, 20),
            new Entry(Material.GOLD_INGOT, 2, 6, 16),
            new Entry(Material.WIND_CHARGE, 4, 12, 14),
            new Entry(Material.ENDER_PEARL, 2, 4, 10),
            new Entry(Material.DIAMOND, 1, 3, 7),
            new Entry(Material.GOLDEN_APPLE, 1, 2, 6),
            new Entry(Material.ECHO_SHARD, 1, 2, 3),
            new Entry(Material.PHANTOM_MEMBRANE, 2, 4, 9),
            new Entry(Material.BREEZE_ROD, 1, 2, 6),
            new Entry(Material.ELYTRA, 1, 1, 1)
    ));

    private record Entry(Material material, int minimum, int maximum, int weight) {
    }

    private final int minimumRolls;
    private final int maximumRolls;
    private final List<Entry> entries;
    private final int totalWeight;

    SkylandsLootTable(final int minimumRolls, final int maximumRolls, final List<Entry> entries) {
        this.minimumRolls = minimumRolls;
        this.maximumRolls = maximumRolls;
        this.entries = List.copyOf(entries);
        this.totalWeight = entries.stream().mapToInt(Entry::weight).sum();
    }

    @NotNull
    public List<ItemStack> roll(@NotNull final Random random) {
        final int count = this.minimumRolls + random.nextInt(this.maximumRolls - this.minimumRolls + 1);
        final List<ItemStack> items = new ArrayList<>();

        for (int index = 0; index < count; index++) {
            int target = random.nextInt(this.totalWeight);
            for (final Entry entry : this.entries) {
                target -= entry.weight();
                if (target < 0) {
                    items.add(new ItemStack(entry.material(), entry.minimum()
                            + random.nextInt(entry.maximum() - entry.minimum() + 1)));
                    break;
                }
            }
        }
        return List.copyOf(items);
    }

    public static SkylandsLootTable forLandmark(final SkylandsTerrainProvider.Landmark landmark) {
        return switch (landmark) {
            case VAULT -> VAULT;
            case SANCTUARY -> SANCTUARY;
            default -> RUIN;
        };
    }
}
