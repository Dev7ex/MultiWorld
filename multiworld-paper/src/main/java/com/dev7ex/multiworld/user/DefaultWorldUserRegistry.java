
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
        if (super.getMultiWorldApi().getUserRepository() instanceof final DefaultWorldUserRepository repository) {
            repository.open();
        }

        Bukkit.getOnlinePlayers().forEach(player -> super.getMultiWorldApi().getUserManager().login(
                player.getUniqueId(),
                player.getName(),
                DefaultWorldUserSkin.fromProfile(player.getPlayerProfile()),
                null));
    }

    @Override
    public void onDisable() {
        final long now = System.currentTimeMillis();
        final List<WorldUser> onlineUsers = this.users.values().stream()
                .filter(WorldUser.class::isInstance)
                .map(WorldUser.class::cast)
                .toList();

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

        super.getMultiWorldApi().getUserRepository().saveAll(onlineUsers)
                .exceptionally(exception -> {
                    super.getMultiWorldApi().getLogger().log(Level.SEVERE, "Can't save registered Users", exception);
                    return null;
                });

        if (super.getMultiWorldApi().getUserRepository() instanceof final DefaultWorldUserRepository repository) {
            repository.close();
        }

        this.users.clear();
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
    public @NotNull Optional<WorldOfflineUser> find(@NotNull final UUID uniqueId) {
        return Optional.ofNullable(this.users.get(uniqueId));
    }

    @Override
    public @NotNull Optional<WorldOfflineUser> find(@NotNull final String name) {
        return this.users.values().stream()
                .filter(user -> user.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public @NotNull Collection<WorldUser> getOnlineUsers() {
        return List.copyOf(this.users.values().stream()
                .filter(WorldUser.class::isInstance)
                .map(WorldUser.class::cast)
                .toList());
    }

    @Override
    public @NotNull Collection<WorldOfflineUser> getUsers() {
        return List.copyOf(this.users.values());
    }

}
