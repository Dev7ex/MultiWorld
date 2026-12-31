package com.dev7ex.multiworld.api.world.generator.terrain.defaults;

import com.dev7ex.multiworld.api.world.generator.noise.SeededTerrainNoise;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * A large, seed-shaped volcanic island and smaller offshore islands.
 * Features include warped coves, reefs, high ridges, valleys and gentle beaches.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class IslandTerrainProvider implements WorldTerrainProvider {

    public static final int SEA_LEVEL = 62;
    public static final int SPAWN_SURFACE = 102;

    private record Satellite(double x, double z, double radius) {
    }

    private record Layout(long seed, double sin, double cos, List<Satellite> satellites) {
    }

    // Only the latest immutable seed layout is cached; correctness does not
    // depend on cache hits or on the order of concurrent calls.
    private volatile Layout cachedLayout;

    public enum Zone {
        DEEP_OCEAN, REEF, BEACH, COAST, MEADOW, FOREST, HIGHLANDS, ALPINE
    }

    @Override
    public int computeHeight(final long seed, final int x, final int z) {
        final double wx = x + SeededTerrainNoise.fractal(seed ^ 0x101L, x, z, 210) * 102.0;
        final double wz = z + SeededTerrainNoise.fractal(seed ^ 0x102L, x, z, 210) * 102.0;
        final Layout layout = this.layout(seed);
        final double rx = wx * layout.cos() - wz * layout.sin();
        final double rz = wx * layout.sin() + wz * layout.cos();
        final double main = Math.hypot(rx / 545.0, rz / 410.0);
        final double coast = SeededTerrainNoise.fractal(seed ^ 0x104L, x, z, 98) * 0.17;
        double radial = main + coast;

        // A handful of irregular satellite islands outside the main coastline.
        for (final Satellite satellite : layout.satellites()) {
            final double shape = Math.hypot(wx - satellite.x(), wz - satellite.z())
                    / satellite.radius() + coast * 0.7;
            radial = Math.min(radial, shape);
        }

        final double seabed = 30 + SeededTerrainNoise.fractal(seed ^ 0x108L, x, z, 150) * 15;
        final double shore = SeededTerrainNoise.smooth((radial - 0.94) / 0.36);
        final double interior = SeededTerrainNoise.smooth((1.0 - radial) / 0.72);
        final double ridge = Math.pow(1.0 - Math.abs(
                SeededTerrainNoise.fractal(seed ^ 0x109L, x, z, 172)), 2.5);
        final double peak = interior * (42.0 + ridge * (main < 1 ? 76.0 : 24.0));
        final double detail = SeededTerrainNoise.fractal(seed ^ 0x110L, x, z, 53) * 22 * interior;
        final double valley = Math.pow(1.0 - Math.min(1.0, Math.abs(
                SeededTerrainNoise.sample(seed ^ 0x111L, x, z, 110)) * 4.0), 2) * 18 * interior;
        final double land = 63 + peak + detail - valley;
        final double height = SeededTerrainNoise.lerp(land, seabed, shore);
        final double spawnBlend = SeededTerrainNoise.smooth((Math.hypot(x, z) - 10.0) / 55.0);

        return (int) Math.round(SeededTerrainNoise.lerp(SPAWN_SURFACE,
                Math.max(12, Math.min(205, height)), spawnBlend));
    }

    private Layout layout(final long seed) {
        final Layout current = this.cachedLayout;
        if (current != null && current.seed() == seed) return current;

        final double rotation = SeededTerrainNoise.random(seed ^ 0x103L, 0, 0) * Math.PI * 2;
        final List<Satellite> satellites = new ArrayList<>();
        for (int index = 0; index < 5; index++) {
            final double angle = rotation + index * (Math.PI * 2.0 / 5.0)
                    + SeededTerrainNoise.random(seed ^ 0x105L, index, 0) * 0.65;
            final double orbit = 660 + SeededTerrainNoise.random(seed ^ 0x106L, index, 0) * 170;
            final double size = 58 + SeededTerrainNoise.random(seed ^ 0x107L, index, 0) * 64;
            satellites.add(new Satellite(Math.cos(angle) * orbit, Math.sin(angle) * orbit, size));
        }
        final Layout result = new Layout(seed, Math.sin(rotation), Math.cos(rotation), List.copyOf(satellites));
        this.cachedLayout = result;
        return result;
    }

    public Zone zone(final long seed, final int x, final int z, final int height) {
        if (height <= 40) return Zone.DEEP_OCEAN;
        if (height <= 61) return Zone.REEF;
        if (height <= 66) return Zone.BEACH;
        if (height <= 78) return Zone.COAST;
        if (height >= 160) return Zone.ALPINE;
        if (height >= 132) return Zone.HIGHLANDS;
        return SeededTerrainNoise.fractal(seed ^ 0x112L, x, z, 120) > -0.15
                ? Zone.FOREST : Zone.MEADOW;
    }
}
