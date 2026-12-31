package com.dev7ex.multiworld.api.world.generator.noise;

/**
 * Stateless, deterministic value noise for built-in terrain presets.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class SeededTerrainNoise {

    private SeededTerrainNoise() {
    }

    public static double random(final long seed, final int x, final int z) {
        long value = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53;
    }

    public static double sample(final long seed, final double x, final double z,
                                final double scale) {
        final double sx = x / scale;
        final double sz = z / scale;
        final int ix = (int) Math.floor(sx);
        final int iz = (int) Math.floor(sz);
        final double tx = smooth(sx - ix);
        final double tz = smooth(sz - iz);

        final double a = lerp(random(seed, ix, iz), random(seed, ix + 1, iz), tx);
        final double b = lerp(random(seed, ix, iz + 1), random(seed, ix + 1, iz + 1), tx);

        return lerp(a, b, tz) * 2.0 - 1.0;
    }

    public static double fractal(final long seed, final double x, final double z,
                                 final double scale) {
        return 0.57 * sample(seed, x, z, scale)
                + 0.28 * sample(seed ^ 0x6A09E667L, x, z, scale / 2.0)
                + 0.15 * sample(seed ^ 0xBB67AE85L, x, z, scale / 4.0);
    }

    public static double sample3D(final long seed, final double x, final double y,
                                  final double z, final double scale) {
        final double sy = y / scale;
        final int layer = (int) Math.floor(sy);
        final double lower = sample(seed ^ (layer * 0x9E3779B97F4A7C15L), x, z, scale);
        final double upper = sample(seed ^ ((layer + 1L) * 0x9E3779B97F4A7C15L), x, z, scale);
        return lerp(lower, upper, smooth(sy - layer));
    }

    public static double smooth(final double value) {
        final double t = Math.max(0.0, Math.min(1.0, value));
        return t * t * (3.0 - 2.0 * t);
    }

    public static double lerp(final double from, final double to, final double weight) {
        return from + (to - from) * weight;
    }
}
