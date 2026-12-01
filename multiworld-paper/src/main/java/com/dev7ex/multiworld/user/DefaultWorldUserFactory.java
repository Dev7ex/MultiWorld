package com.dev7ex.multiworld.user;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.WorldUserFactory;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * @author Dev7ex
 * @since 14.11.2026
 */
public class DefaultWorldUserFactory implements WorldUserFactory {

    private final WorldScheduler scheduler;

    public DefaultWorldUserFactory(@NotNull final WorldScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public WorldUser create(@NotNull final UUID uniqueId, @NotNull final String name) {
        return new DefaultWorldUser(uniqueId, name, this.scheduler);
    }

    @Override
    public WorldUser create(@NotNull final UUID uniqueId, @NotNull final String name, final long firstLogin, final long lastLogin) {
        final WorldUser user = new DefaultWorldUser(uniqueId, name, this.scheduler);
        user.setFirstLogin(firstLogin);
        user.setLastLogin(lastLogin);
        return user;
    }

    @Override
    public WorldUser create(@NotNull final Player player) {
        return new DefaultWorldUser(player.getUniqueId(), player.getName(), this.scheduler);
    }

    @Override
    public WorldUser create(@NotNull final PlayerProfile profile) {
        return new DefaultWorldUser(Objects.requireNonNull(profile.getId()), Objects.requireNonNull(profile.getName()), this.scheduler);
    }

}
