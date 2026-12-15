package com.dev7ex.multiworld.world.generator;

import com.dev7ex.multiworld.api.util.BukkitUtil;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorResolver;
import com.dev7ex.multiworld.world.generator.provider.PluginWorldGeneratorProvider;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Represents the default implementation of the world generator resolver.
 *
 * <p>Resolves world generators through registered generator providers
 * and supports external generators provided by Bukkit plugins.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@RequiredArgsConstructor
public class DefaultWorldGeneratorResolver implements WorldGeneratorResolver {

    @NonNull
    private final Plugin plugin;

    @NonNull
    private final WorldGeneratorRegistry generatorRegistry;

    @Override
    @NotNull
    public Optional<ChunkGenerator> resolve(@NotNull final WorldGeneratorKey key, @NotNull final String worldName) {
        return this.generatorRegistry.find(key)
                .map(provider -> provider.createGenerator(worldName))
                .orElseGet(() -> this.resolveExternal(key, worldName));
    }

    /**
     * Resolves a world generator provided by an external Bukkit plugin.
     *
     * @param key the world generator key
     * @param worldName the name of the target world
     * @return an optional containing the resolved world generator
     */
    @NotNull
    private Optional<ChunkGenerator> resolveExternal(@NotNull final WorldGeneratorKey key, @NotNull final String worldName) {
        if (key.namespace().equalsIgnoreCase(this.plugin.getName())) {
            return Optional.empty();
        }

        return BukkitUtil.findEnabledPlugin(key.namespace())
                .flatMap(plugin -> this.resolveFromPlugin(plugin, key, worldName));
    }

    /**
     * Resolves a world generator from the specified plugin and registers
     * its provider upon successful resolution.
     *
     * @param plugin the plugin providing the world generator
     * @param key the world generator key
     * @param worldName the name of the target world
     * @return an optional containing the resolved world generator
     */
    @NotNull
    private Optional<ChunkGenerator> resolveFromPlugin(@NotNull final Plugin plugin, @NotNull final WorldGeneratorKey key, @NotNull final String worldName) {
        final PluginWorldGeneratorProvider provider = new PluginWorldGeneratorProvider(plugin, key.key());
        final Optional<ChunkGenerator> generator = provider.createGenerator(worldName);

        generator.ifPresent(chunkGenerator -> this.generatorRegistry.register(provider));

        return generator;
    }

}