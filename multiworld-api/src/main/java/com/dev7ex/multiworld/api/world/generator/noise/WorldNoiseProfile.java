package com.dev7ex.multiworld.api.world.generator.noise;

import com.dev7ex.multicommon.api.math.FastNoiseLite;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.NotNull;

/**
 * Represents an immutable configuration for procedural noise generation.
 *
 * <p>A noise profile defines the parameters used to configure a
 * {@link FastNoiseLite} instance independently of a specific world seed.
 * Profiles can be reused across multiple worlds and noise sources.</p>
 *
 * @see WorldNoiseSource
 * @author Dev7ex
 * @since 15.12.2026
 */
@Getter
@Builder(toBuilder = true)
@Accessors(fluent = true)
@EqualsAndHashCode
@ToString
public final class WorldNoiseProfile {

    /**
     * The default noise profile using OpenSimplex2 noise with
     * fractional Brownian motion and four octaves.
     */
    public static final WorldNoiseProfile DEFAULT = WorldNoiseProfile.builder().build();

    /**
     * The underlying noise algorithm.
     */
    @NonNull
    @Builder.Default
    private final FastNoiseLite.NoiseType type = FastNoiseLite.NoiseType.OpenSimplex2;

    /**
     * The fractal algorithm used to combine multiple noise octaves.
     */
    @NonNull
    @Builder.Default
    private final FastNoiseLite.FractalType fractal = FastNoiseLite.FractalType.FBm;

    /**
     * The spatial frequency of the noise function.
     * Higher values produce more frequent spatial variations.
     */
    @Builder.Default
    private final float frequency = 0.01f;

    /**
     * The number of noise layers used during fractal generation.
     */
    @Builder.Default
    private final int octaves = 4;

    /**
     * The frequency multiplier applied to each successive octave.
     */
    @Builder.Default
    private final float lacunarity = 2.0f;

    /**
     * The amplitude multiplier applied to each successive octave.
     */
    @Builder.Default
    private final float gain = 0.5f;

    /**
     * The offset applied to the derived noise seed.
     *
     * <p>Allows different noise fields to be generated from the same
     * world seed.</p>
     */
    @Builder.Default
    private final int seedOffset = 0;

    /**
     * Creates a new noise instance configured according to this profile.
     *
     * <p>The supplied seed is reduced to a 32-bit integer and combined
     * with the configured seed offset.</p>
     *
     * <p>Each invocation creates an independent noise instance.
     * This method does not perform any caching.</p>
     *
     * @param seed the world seed used for noise generation
     * @return the newly configured noise instance
     */
    @NotNull
    public FastNoiseLite createNoise(final long seed) {
        final FastNoiseLite noise = new FastNoiseLite(Long.hashCode(seed) + this.seedOffset);

        noise.SetNoiseType(this.type);
        noise.SetFractalType(this.fractal);
        noise.SetFrequency(this.frequency);
        noise.SetFractalOctaves(this.octaves);
        noise.SetFractalLacunarity(this.lacunarity);
        noise.SetFractalGain(this.gain);

        return noise;
    }

}