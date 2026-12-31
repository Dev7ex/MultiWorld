package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class BuiltinTerrainProviderTest {

    @Test
    void originAndDistantOceanArePredictable() {
        final IslandTerrainProvider island = new IslandTerrainProvider();
        final SkylandsTerrainProvider skylands = new SkylandsTerrainProvider();
        for (long seed = 0; seed < 100; seed++) {
            assertEquals(IslandTerrainProvider.SPAWN_SURFACE, island.computeHeight(seed, 0, 0));
            assertEquals(SkylandsTerrainProvider.SPAWN_SURFACE, skylands.computeHeight(seed, 0, 0));
            assertTrue(island.computeHeight(seed, 2200, -2200) < IslandTerrainProvider.SEA_LEVEL);
            assertEquals(WorldTerrainProvider.NO_TERRAIN, skylands.computeHeight(seed, 208, 208));
            assertTrue(skylands.sample(seed, 0, 0).thickness() > 0);
        }
    }

    @Test
    void landscapeIncludesAllSkyBiomesAndLandmarks() {
        final SkylandsTerrainProvider sky = new SkylandsTerrainProvider();
        final SkylandsFeaturePlanner planner = new SkylandsFeaturePlanner(sky);
        final var zones = EnumSet.noneOf(SkylandsTerrainProvider.Zone.class);
        final var landmarks = EnumSet.noneOf(SkylandsTerrainProvider.Landmark.class);
        int giants = 0;
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                final var island = sky.island(91L, x, z);
                if (!island.present()) continue;
                zones.add(island.zone());
                landmarks.add(island.landmark());
                if (island.giant()) giants++;
                for (final var marker : planner.markers(island)) {
                    final var column = sky.sample(91L, marker.x(), marker.z());
                    assertTrue(column.present());
                    assertEquals(island.elevation(), column.top());
                    assertTrue(marker.y() >= column.bottom() + 1);
                }
            }
        }
        assertEquals(EnumSet.allOf(SkylandsTerrainProvider.Zone.class), zones);
        assertEquals(EnumSet.allOf(SkylandsTerrainProvider.Landmark.class), landmarks);
        assertTrue(giants > 0 && giants < 100);
    }

    @Test
    void terrainIsBoundedAndDeterministic() {
        final IslandTerrainProvider island = new IslandTerrainProvider();
        final SkylandsTerrainProvider sky = new SkylandsTerrainProvider();
        boolean islandVaries = false;
        boolean skyVaries = false;
        for (int x = -850; x <= 850; x += 16) {
            for (int z = -850; z <= 850; z += 16) {
                final int first = island.computeHeight(53L, x, z);
                assertEquals(first, island.computeHeight(53L, x, z));
                assertTrue(first >= 12 && first <= 205);
                islandVaries |= first != island.computeHeight(54L, x, z);
                final var column = sky.sample(53L, x, z);
                assertEquals(column, sky.sample(53L, x, z));
                skyVaries |= !column.equals(sky.sample(54L, x, z));
                if (column.present()) {
                    assertTrue(column.top() >= 70 && column.top() <= 263);
                    assertTrue(column.thickness() >= 3 && column.thickness() <= 96);
                } else {
                    assertEquals(0, column.thickness());
                }
            }
        }
        assertTrue(islandVaries && skyVaries);
    }
}
