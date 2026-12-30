package com.dev7ex.multiworld.world.generator;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorSource;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import com.dev7ex.multiworld.world.generator.provider.PluginWorldGeneratorProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
public class DefaultWorldGeneratorRegistry extends DefaultWorldModule implements WorldGeneratorRegistry {

    private final Map<WorldGeneratorKey, WorldGeneratorProvider> providers = new ConcurrentHashMap<>();

    public DefaultWorldGeneratorRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        this.registerBuiltinGenerators();
        this.discoverServerGenerators();

        super.getMultiWorldApi().getLogger().info(() -> String.format("Registered [%d] World Generator(s): %s",
                this.providers.size(),
                this.providers.keySet().stream()
                        .map(WorldGeneratorKey::toString)
                        .sorted()
                        .collect(Collectors.joining(", "))));
    }

    private void registerBuiltinGenerators() {
        for (final BuiltinWorldGenerator generator : BuiltinWorldGenerator.values()) {
            this.register(generator.createProvider());
        }
    }

    private void discoverServerGenerators() {
        for (final Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
            if (!plugin.isEnabled() || !this.hasWorldGenerator(plugin)) {
                continue;
            }

            final WorldGeneratorProvider provider = new PluginWorldGeneratorProvider(plugin, "default");

            this.providers.putIfAbsent(provider.key(), provider);

            super.getMultiWorldApi().getLogger().info(String.format("Discovered external World Generator [%s]", provider.key()));
        }
    }

    private boolean hasWorldGenerator(@NotNull final Plugin plugin) {
        try {
            return plugin.getClass()
                    .getMethod("getDefaultWorldGenerator", String.class, String.class)
                    .getDeclaringClass() != JavaPlugin.class;
        } catch (final NoSuchMethodException exception) {
            return false;
        }
    }

    @Override
    public void onDisable() {
        this.unregisterAll();
    }

    @Override
    public void register(@NotNull final WorldGeneratorProvider provider) {
        this.providers.put(provider.key(), provider);
    }

    @Override
    public void unregister(@NotNull final WorldGeneratorKey key) {
        this.providers.remove(key);
    }

    @Override
    public void unregisterBySource(@NotNull final WorldGeneratorSource source) {
        this.providers.values().removeIf(provider -> provider.source() == source);
    }

    @Override
    public void unregisterByOwner(@NotNull final String owner) {
        this.providers.values().removeIf(provider -> provider.source().isPluginProvided()
                && provider.owner().equalsIgnoreCase(owner));
    }

    @Override
    public void unregisterAll() {
        this.providers.clear();
    }

    @Override
    public boolean isRegistered(@NotNull final WorldGeneratorKey key) {
        return this.providers.containsKey(key);
    }

    @Override
    @NotNull
    public Optional<WorldGeneratorProvider> find(@NotNull final WorldGeneratorKey key) {
        return Optional.ofNullable(this.providers.get(key));
    }

    @Override
    @NotNull
    public Collection<WorldGeneratorProvider> getProviders() {
        return this.providers.values().stream()
                .sorted(Comparator.comparing(provider -> provider.key().toString()))
                .toList();
    }

}
