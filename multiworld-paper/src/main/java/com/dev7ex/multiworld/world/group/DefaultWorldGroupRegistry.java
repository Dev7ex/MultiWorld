package com.dev7ex.multiworld.world.group;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.api.world.group.WorldGroupRepository;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author Dev7ex
 * @since 09.07.2025
 */
public class DefaultWorldGroupRegistry extends DefaultWorldModule implements WorldGroupRegistry {

    private static final int DEFAULT_GROUP_ID = 0;

    private final Map<Integer, WorldGroup> groups = new ConcurrentHashMap<>();
    private volatile WorldGroup defaultGroup;

    public DefaultWorldGroupRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        final WorldGroupRepository repository = super.getMultiWorldApi().getGroupRepository();

        this.groups.putAll(repository.findAll().join());

        if (!this.groups.containsKey(0)) {
            this.defaultGroup = super.getMultiWorldApi().getGroupFactory().builder()
                    .id(0)
                    .name("default")
                    .displayName("Default")
                    .color(TextColor.fromHexString("#3F51B5"))
                    .icon(Material.ENDER_EYE)
                    .creatorName(Bukkit.getConsoleSender().getName())
                    .registrationTimestamp(System.currentTimeMillis())
                    .build();

            repository.insert(this.defaultGroup).join();
            this.groups.put(0, this.defaultGroup);

        } else {
            this.defaultGroup = this.groups.get(0);
        }

        super.getMultiWorldApi().getLogger().info(
                "Registered %d world group(s).".formatted(this.groups.size())
        );
    }

    @Override
    public void onDisable() {
        this.groups.clear();
        this.defaultGroup = null;
    }

    @Override
    public void register(@NotNull final WorldGroup group) {
        this.groups.put(group.getId(), group);
    }

    @Override
    public void unregister(@NotNull final WorldGroup group) {
        this.unregister(group.getId());
    }

    @Override
    public void unregister(final int id) {
        this.groups.remove(id);
    }

    @Override
    public void unregisterAll() {
        this.groups.clear();
    }

    @Override
    public boolean isRegistered(final int id) {
        return this.groups.containsKey(id);
    }

    @Override
    public boolean isDefaultGroup(final int id) {
        return id == DefaultWorldGroupRegistry.DEFAULT_GROUP_ID;
    }

    @Override
    @NotNull
    public Optional<WorldGroup> find(final int id) {
        return Optional.ofNullable(this.groups.get(id));
    }

    @Override
    @NotNull
    public Optional<WorldGroup> find(@NotNull final String groupName) {
        return this.groups.values().stream()
                .filter(group -> group.getName().equalsIgnoreCase(groupName))
                .findFirst();
    }

    @Override
    @NotNull
    public WorldGroup getDefaultGroup() {
        return this.require(DefaultWorldGroupRegistry.DEFAULT_GROUP_ID);
    }

    @Override
    @NotNull
    public List<WorldGroup> getGroups() {
        return List.copyOf(this.groups.values());
    }

    @Override
    public int size() {
        return this.groups.size();
    }

    @Override
    public boolean isEmpty() {
        return this.groups.isEmpty();
    }

}