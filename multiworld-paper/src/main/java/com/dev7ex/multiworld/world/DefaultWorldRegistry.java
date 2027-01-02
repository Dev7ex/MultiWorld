package com.dev7ex.multiworld.world;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.*;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.api.world.result.WorldLifecycleResult;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class DefaultWorldRegistry extends DefaultWorldModule implements WorldRegistry {

    private static final String DEFAULT_WORLD_ID = "world";

    private final WorldRepository repository;
    private final WorldGroupRegistry groupRegistry;
    private final WorldFactory factory;
    private final Map<NamespacedKey, WorldContext> reservations = new HashMap<>();
    private final Map<NamespacedKey, WorldContext> worldContexts = new ConcurrentHashMap<>();

    public DefaultWorldRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
        this.repository = multiWorldApi.getWorldRepository();
        this.groupRegistry = multiWorldApi.getGroupRegistry();
        this.factory = multiWorldApi.getWorldFactory();
    }


    @Override
    public void onEnable() {

        // Load persisted worlds into the registry.
        this.repository.findAll().forEach((worldKey, worldContext) -> {
            final WorldGroup group = this.groupRegistry
                    .find(worldContext.getGroupId())
                    .orElseGet(this.groupRegistry::getDefaultGroup);

            final boolean groupChanged = worldContext.getGroupId() != group.getId();
            worldContext.setGroup(group);
            worldContext.setDirectory(new WorldDirectory(super.getMultiWorldApi().getWorldResolver().resolveDirectory(worldContext)));

            if (groupChanged) this.repository.update(worldContext, WorldProperty.GROUP_ID, group.getId());
            this.register(worldContext);
        });

        // Discover loaded Bukkit worlds from legacy and namespaced layouts.
        final Map<World, WorldContext> pendingFlags = new LinkedHashMap<>();
        for (final World world : Bukkit.getWorlds()) {
            final NamespacedKey worldKey = world.getKey();
            final WorldContext registered = this.worldContexts.get(worldKey);

            if (registered != null) {
                this.applyStartupFlags(registered, world, pendingFlags);
                continue;
            }

            final WorldGroup group = this.groupRegistry.getDefaultGroup();

            final WorldContext worldContext = DefaultWorldContext.builder()
                    .setKey(worldKey)
                    .setName(world.getName())
                    .setDisplayName(world.getName())
                    .setColor(NamedTextColor.GRAY)
                    .setIcon(Material.GRASS_BLOCK)
                    .setCreatorName("Unknown")
                    .setRegistrationTimestamp(System.currentTimeMillis())
                    .setGroupId(group.getId())
                    .setGroup(group)
                    .setEnvironment(WorldEnvironment.ofBukkit(world.getEnvironment()))
                    .setType(WorldType.ofBukkit(world.getWorldType()))
                    .setSeed(world.getSeed())
                    .build();

            worldContext.setDirectory(new WorldDirectory(world.getWorldFolder()));

            if (!this.repository.exists(worldKey)) {
                this.repository.insert(worldContext);
            }

            this.register(worldContext);
            this.applyStartupFlags(worldContext, world, pendingFlags);
        }

        // Log the number of registered worlds.
        super.getMultiWorldApi().getLogger().info("Registered %d world(s).".formatted(this.worldContexts.size()));

        new DefaultWorldDimensionPack(super.getMultiWorldApi()).synchronize();

        super.getMultiWorldApi().getScheduler().scheduleGlobal(() -> {
            pendingFlags.forEach((world, context) -> {
                if ((this.worldContexts.get(context.getKey()) == context) && (Bukkit.getWorld(context.getKey()) == world)) {
                    this.multiWorldApi.getFlagManager().applyStored(context, world);
                }
            });
            if (this.multiWorldApi.getWorldManager() instanceof final DefaultWorldManager defaultWorldManager) {
                defaultWorldManager.cleanup(this::loadWorlds);
                return;
            }
            this.loadWorlds();
        });
    }


    @Override
    public void onDisable() {
        this.worldContexts.clear();
    }

    private void applyStartupFlags(@NotNull final WorldContext context, @NotNull final World world,
                                   @NotNull final Map<World, WorldContext> pendingFlags) {
        if (this.multiWorldApi.getScheduler().isGlobalThread()) {
            this.multiWorldApi.getFlagManager().applyStored(context, world);
            return;
        }
        pendingFlags.put(world, context);
    }

    private void loadWorlds() {
        final List<WorldContext> worlds = this.getUnloadedWorlds()
                .stream()
                .sorted(Comparator.comparing(WorldContext::getName))
                .toList();

        if (worlds.isEmpty()) {
            return;
        }

        int loaded = 0;

        for (final WorldContext context : worlds) {
            final WorldLifecycleResult result = this.multiWorldApi.getWorldManager().load(Bukkit.getConsoleSender(), context.getKey());

            if (result == WorldLifecycleResult.SUCCESS) {
                loaded++;
                continue;
            }

            if ((result == WorldLifecycleResult.UNSUPPORTED) && (super.getMultiWorldApi().getScheduler().isRegionized())) {
                super.getMultiWorldApi().getLogger().warning(String.format("The server can't load Worlds while running, [%d] World(s) not loaded", worlds.size() - loaded));
                return;
            }
        }
        super.getMultiWorldApi().getLogger().info(String.format("Loaded [%d/%d] World(s)", loaded, worlds.size()));
    }

    public boolean reserve(@NotNull final WorldContext context) {
        synchronized (this.repository) {
            return (this.repository == super.getMultiWorldApi().getWorldRepository())
                    && (this.worldContexts.get(context.getKey()) == context)
                    && (this.reservations.putIfAbsent(context.getKey(), context) == null);
        }
    }

    public void release(@NotNull final WorldContext context) {
        synchronized (this.repository) {
            if (this.reservations.get(context.getKey()) == context) {
                this.reservations.remove(context.getKey());
            }
        }
    }

    void unregisterReserved(@NotNull final WorldContext context) {
        synchronized (this.repository) {
            if ((this.reservations.get(context.getKey()) == context) && (this.worldContexts.get(context.getKey()) == context)) {
                this.worldContexts.remove(context.getKey());
            }
        }
    }

    void ensureAvailable(@NotNull final NamespacedKey key) {
        if (this.reservations.containsKey(key)) {
            throw new IllegalStateException("World operation in progress: " + key);
        }
    }

    boolean hasReservations() {
        return !this.reservations.isEmpty();
    }

    @Override
    public void register(@NotNull final WorldContext context) {
        synchronized (this.repository) {
            this.ensureAvailable(context.getKey());
            this.worldContexts.put(context.getKey(), context);
        }
    }

    @Override
    public void unregister(@NotNull final WorldContext context) {
        this.unregister(context.getKey());
    }

    @Override
    public void unregister(@NotNull final NamespacedKey key) {
        synchronized (this.repository) {
            this.ensureAvailable(key);
            this.worldContexts.remove(key);
        }
    }

    @Override
    public @NotNull Optional<WorldContext> find(@NotNull final String worldName) {
        return this.worldContexts.values()
                .stream()
                .filter(context -> context.getName().equalsIgnoreCase(worldName))
                .findFirst();
    }

    @Override
    public @NotNull Optional<WorldContext> find(@NotNull final NamespacedKey key) {
        return Optional.ofNullable(this.worldContexts.get(key));
    }

    @Override
    public @NotNull Optional<WorldContext> find(@NotNull final World world) {
        return Optional.ofNullable(this.worldContexts.get(world.getKey()));
    }

    @Override
    public @NotNull Optional<WorldContext> findDefaultWorld() {
        final List<World> worlds = Bukkit.getWorlds();
        return worlds.isEmpty() ? Optional.empty() : this.find(worlds.get(0));
    }

    @Override
    public @NotNull List<WorldContext> getWorlds() {
        return List.copyOf(this.worldContexts.values());
    }

    @Override
    public @NotNull List<WorldContext> getLoadedWorlds() {
        return this.getWorlds()
                .stream()
                .filter(WorldContext::isLoaded)
                .toList();
    }

    @Override
    public @NotNull List<WorldContext> getUnloadedWorlds() {
        return this.getWorlds()
                .stream()
                .filter(worldContext -> !worldContext.isLoaded())
                .toList();
    }

    @Override
    public @NotNull List<WorldContext> getWorldsWithCreator(@NotNull final String creatorName) {
        return this.getWorlds()
                .stream()
                .filter(worldContext -> worldContext.getCreatorName().equalsIgnoreCase(creatorName))
                .toList();
    }

}
