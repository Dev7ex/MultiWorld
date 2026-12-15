package com.dev7ex.multiworld.api.world.generator;

import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author Dev7ex
 * @since 12.12.2026
 *
 */
public enum WorldGeneratorSource {

    /**
     * A generator shipped with MultiWorld itself.
     */
    BUILTIN("builtin"),

    /**
     * A generator defined by the server owner in a YAML configuration file.
     */
    FILE("file"),

    /**
     * A generator provider that a third-party plugin actively registers
     * through the MultiWorld generator registry API.
     */
    API("api"),

    /**
     * A generator that MultiWorld obtains on its own from a third-party plugin
     * by calling that plugin's {@code getDefaultWorldGenerator} method.
     *
     * <p>Unlike {@link #API}, the plugin does not know about MultiWorld
     * and takes no part in the registration.</p>
     */
    EXTERNAL("external");

    private static final Map<String, WorldGeneratorSource> BY_KEY = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(WorldGeneratorSource::key, Function.identity()));

    private final String key;

    WorldGeneratorSource(@NotNull final String key) {
        if (!key.equals(normalize(key))) {
            throw new IllegalStateException("Source key must be normalized (trimmed, lowercase): '" + key + "'");
        }
        this.key = key;
    }

    /**
     * Returns the stable identifier associated with this source.
     *
     * @return the canonical, lowercase source identifier
     */
    public String key() {
        return this.key;
    }

    /**
     * Returns whether generators of this source belong to a third-party plugin.
     *
     * <p>Such generators depend on the lifecycle of their plugin and must be
     * unregistered when that plugin is disabled.</p>
     *
     * @return {@code true} for {@link #API} and {@link #EXTERNAL}
     */
    public boolean isPluginProvided() {
        return (this == API) || (this == EXTERNAL);
    }

    /**
     * Tests whether the specified key identifies this source.
     *
     * @param candidate the key to test, may be {@code null}
     * @return {@code true} if the key identifies this source
     */
    public boolean matches(final String candidate) {
        return find(candidate).filter(source -> source == this).isPresent();
    }

    /**
     * Finds the source associated with the specified key.
     *
     * @param key the key to resolve, may be {@code null}
     * @return the matching source, or an empty optional if the key is
     *         {@code null}, blank or unknown
     */
    public static Optional<WorldGeneratorSource> find(final String key) {
        return Optional.ofNullable(key)
                .map(WorldGeneratorSource::normalize)
                .map(BY_KEY::get);
    }

    /**
     * Returns the source associated with the specified key.
     *
     * @param key the key to resolve
     * @return the matching source
     * @throws IllegalArgumentException if the key is {@code null} or does not identify a known source
     */
    public static WorldGeneratorSource of(final String key) {
        return find(key).orElseThrow(() -> new IllegalArgumentException(
                "Unknown world generator source: '" + key + "' (available: " + availableKeys() + ")"));
    }

    private static String availableKeys() {
        return Arrays.stream(values()).map(WorldGeneratorSource::key).collect(Collectors.joining(", "));
    }

    private static String normalize(final String key) {
        return key.trim().toLowerCase(Locale.ROOT);
    }

}
