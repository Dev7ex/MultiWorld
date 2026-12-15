package com.dev7ex.multiworld.api.world.generator.noise;

import com.dev7ex.multicommon.api.math.FastNoiseLite;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Provides seed-dependent procedural noise computation based on a
 * predefined {@link WorldNoiseProfile}.
 *
 * <p>Noise instances are initialized lazily and cached by their
 * corresponding world seed to avoid redundant instance creation
 * during repeated noise computations.</p>
 *
 * <p>The internal cache supports concurrent access. Concurrent noise
 * computation is supported provided that the underlying noise
 * implementation does not modify its internal state during evaluation.</p>
 *
 * @see WorldNoiseProfile
 * @author Dev7ex
 * @since 15.12.2026
 */
@RequiredArgsConstructor
public final class WorldNoiseSource {

    /**
     * The immutable profile used to configure noise instances.
     */
    @Getter
    @NonNull
    @Accessors(fluent = true)
    private final WorldNoiseProfile profile;

    /**
     * Stores initialized noise instances indexed by their world seed.
     */
    private final Map<Long, FastNoiseLite> noiseCache = new ConcurrentHashMap<>();

    /**
     * Computes a two-dimensional noise value at the specified coordinates.
     *
     * <p>If no noise instance exists for the supplied seed, a new
     * instance is initialized and cached automatically.</p>
     *
     * @param seed the world seed used for noise generation
     * @param x    the x-coordinate
     * @param z    the z-coordinate
     * @return the computed noise value
     */
    public float computeNoise(final long seed, final float x, final float z) {
        return this.resolveNoise(seed).GetNoise(x, z);
    }

    /**
     * Computes a three-dimensional noise value at the specified coordinates.
     *
     * <p>If no noise instance exists for the supplied seed, a new
     * instance is initialized and cached automatically.</p>
     *
     * @param seed the world seed used for noise generation
     * @param x    the x-coordinate
     * @param y    the y-coordinate
     * @param z    the z-coordinate
     * @return the computed noise value
     */
    public float computeNoise(final long seed, final float x, final float y, final float z) {
        return this.resolveNoise(seed).GetNoise(x, y, z);
    }

    /**
     * Invalidates the cached noise instance associated with the specified seed.
     *
     * <p>A subsequent noise computation for the same seed will initialize
     * a new instance. Ongoing computations are not interrupted.</p>
     *
     * @param seed the world seed whose cached instance should be invalidated
     */
    public void invalidateCache(final long seed) {
        this.noiseCache.remove(seed);
    }

    /**
     * Removes all cached noise instances from this source.
     *
     * <p>Noise instances are initialized again on subsequent computations.
     * Concurrent computations may repopulate the cache.</p>
     */
    public void clearCache() {
        this.noiseCache.clear();
    }

    /**
     * Resolves the noise instance associated with the specified seed.
     *
     * <p>If no cached instance exists, a new instance is created using
     * the configured profile and stored atomically in the cache.</p>
     *
     * @param seed the world seed used to resolve the noise instance
     * @return the cached or newly initialized noise instance
     */
    @NotNull
    private FastNoiseLite resolveNoise(final long seed) {
        return this.noiseCache.computeIfAbsent(seed, this.profile::createNoise);
    }

}