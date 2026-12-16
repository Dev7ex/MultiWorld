package com.dev7ex.multiworld.user;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.WorldUserRegistry;
import com.dev7ex.multiworld.api.user.offline.WorldOfflineUser;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 14.11.2026
 */
public class DefaultWorldUserRegistry extends DefaultWorldModule implements WorldUserRegistry {

    private final Map<UUID, WorldOfflineUser> users = new ConcurrentHashMap<>();

    public DefaultWorldUserRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        Bukkit.getOnlinePlayers().forEach(player -> super.getMultiWorldApi().getUserManager().login(
                player.getUniqueId(),
                player.getName(),
                DefaultWorldUserSkin.fromProfile(player.getPlayerProfile()),
                null
        ));
    }

    @Override
    public void onDisable() {
        final long now = System.currentTimeMillis();
        final Collection<WorldUser> onlineUsers = this.getOnlineUsers();

        onlineUsers.forEach(user -> {
            user.setLastLogin(now);

            if (super.getMultiWorldApi().getScheduler().isRegionized()) {
                return;
            }

            final Player player = Bukkit.getPlayer(user.getUniqueId());

            if (player != null) {
                user.setLastLocation(player.getLocation());
            }
        });

        try {
            super.getMultiWorldApi().getUserRepository()
                    .saveAll(onlineUsers)
                    .join();

        } catch (final RuntimeException exception) {
            super.getMultiWorldApi().getLogger().log(Level.SEVERE, "Failed to save registered Users", exception);

        } finally {
            this.users.clear();
        }
    }

    @Override
    public void register(@NotNull final WorldOfflineUser user) {
        this.users.put(user.getUniqueId(), user);
    }

    @Override
    public void unregister(@NotNull final WorldOfflineUser user) {
        this.users.remove(user.getUniqueId(), user);
    }

    @Override
    public void unregister(@NotNull final UUID uniqueId) {
        this.users.remove(uniqueId);
    }

    @Override
    @NotNull
    public Optional<WorldOfflineUser> find(@NotNull final UUID uniqueId) {
        return Optional.ofNullable(this.users.get(uniqueId));
    }

    @Override
    @NotNull
    public Optional<WorldOfflineUser> find(@NotNull final String name) {
        return this.users.values().stream()
                .filter(user -> user.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    @NotNull
    public Collection<WorldUser> getOnlineUsers() {
        return this.users.values().stream()
                .filter(WorldUser.class::isInstance)
                .map(WorldUser.class::cast)
                .toList();
    }

    @Override
    @NotNull
    public Collection<WorldOfflineUser> getUsers() {
        return List.copyOf(this.users.values());
    }

}