package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.flag.BuiltinWorldFlags;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagRegistry;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class DefaultWorldFlagRegistry extends DefaultWorldModule implements WorldFlagRegistry {

    private final Map<NamespacedKey, Registration> registrations = new ConcurrentHashMap<>();

    public DefaultWorldFlagRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        BuiltinWorldFlags.values().forEach(flag -> this.register(this.multiWorldApi, flag));
        this.multiWorldApi.getLogger().info(() -> "Registered " + this.registrations.size() + " world flags");
    }

    @Override
    public void onDisable() {
        this.registrations.clear();
    }

    @Override
    public void register(@NotNull final WorldFlag<?> flag) {
        final Plugin owner = Arrays.stream(Bukkit.getPluginManager().getPlugins())
                .filter(plugin -> this.owns(plugin, flag.getKey()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No plugin owns " + flag.getKey()));
        this.register(owner, flag);
    }

    @Override
    public void register(@NotNull final Plugin owner, @NotNull final WorldFlag<?> flag) {
        if (!this.owns(owner, flag.getKey())) {
            throw new IllegalArgumentException("Flag must use its owning plugin namespace: " + flag.getKey());
        }
        if (BuiltinWorldFlags.values().stream().anyMatch(builtin -> builtin.getKey().equals(flag.getKey()) && builtin != flag)) {
            throw new IllegalArgumentException("Reserved built-in flag key: " + flag.getKey());
        }
        if (!flag.getIcon().isItem() || flag.getIcon().isAir()) {
            throw new IllegalArgumentException("Invalid flag icon: " + flag.getIcon());
        }
        this.validateDefault(flag);
        final Registration registration = new Registration(owner, flag);
        final Registration previous = this.registrations.putIfAbsent(flag.getKey(), registration);
        if (previous != null && !previous.equals(registration)) {
            throw new IllegalArgumentException("World flag already registered: " + flag.getKey());
        }
        if (previous == null && owner != this.multiWorldApi) {
            this.multiWorldApi.getFlagManager().refreshGroups();
        }
    }

    private boolean owns(@NotNull final Plugin owner, @NotNull final NamespacedKey key) {
        return new NamespacedKey(owner, key.getKey()).equals(key);
    }

    private <T> void validateDefault(@NotNull final WorldFlag<T> flag) {
        if (!flag.getDefaultValue().equals(flag.deserialize(flag.serialize(flag.getDefaultValue())))) {
            throw new IllegalArgumentException("Flag default does not round trip: " + flag.getKey());
        }
    }

    @Override
    public boolean unregister(@NotNull final NamespacedKey key) {
        return this.findOwner(key).map(owner -> this.unregister(owner, key)).orElse(false);
    }

    @Override
    public boolean unregister(@NotNull final Plugin owner, @NotNull final NamespacedKey key) {
        final Registration registration = this.registrations.get(key);
        return (registration != null) && (registration.owner() == owner)
                && (owner != this.multiWorldApi) && this.registrations.remove(key, registration);
    }

    @Override
    public void unregisterAll(@NotNull final Plugin owner) {
        if (owner != this.multiWorldApi) {
            this.registrations.entrySet().removeIf(entry -> entry.getValue().owner() == owner);
        }
    }

    @Override
    @NotNull
    public Optional<Plugin> findOwner(@NotNull final NamespacedKey key) {
        return Optional.ofNullable(this.registrations.get(key)).map(Registration::owner);
    }

    @Override
    @NotNull
    public Optional<WorldFlag<?>> find(@NotNull final NamespacedKey key) {
        return Optional.ofNullable(this.registrations.get(key)).map(Registration::flag);
    }

    @Override
    @NotNull
    public Optional<WorldFlag<?>> find(@NotNull final String input) {
        final String normalized = input.toLowerCase(Locale.ROOT);
        final NamespacedKey key = NamespacedKey.fromString(normalized.contains(":")
                ? normalized : "multiworld:" + normalized.replace('_', '-'));
        return key == null ? Optional.empty() : this.find(key);
    }

    @Override
    @NotNull
    public <F extends WorldFlag<?>> Optional<F> find(@NotNull final Class<F> type) {
        final List<F> matches = this.getFlags().stream().filter(type::isInstance).map(type::cast).toList();
        return matches.size() == 1 ? Optional.of(matches.get(0)) : Optional.empty();
    }

    @Override
    @NotNull
    public List<WorldFlag<?>> getFlags() {
        return this.registrations.values().stream().map(Registration::flag)
                .sorted(Comparator.comparing(flag -> flag.getKey().toString())).toList();
    }

    private record Registration(Plugin owner, WorldFlag<?> flag) {
    }

}
