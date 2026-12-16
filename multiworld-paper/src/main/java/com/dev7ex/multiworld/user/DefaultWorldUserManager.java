package com.dev7ex.multiworld.user;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.*;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 29.11.2026
 */
public class DefaultWorldUserManager implements WorldUserManager {

    private final MultiWorldApi multiWorldApi;
    private final WorldUserFactory userFactory;
    private final WorldUserRegistry userRegistry;
    private final WorldUserRepository userRepository;

    public DefaultWorldUserManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
        this.userFactory = multiWorldApi.getUserFactory();
        this.userRegistry = multiWorldApi.getUserRegistry();
        this.userRepository = multiWorldApi.getUserRepository();
    }

    @Override
    public void login(@NotNull final UUID uniqueId, @NotNull final String name, @Nullable final WorldUserSkin skin, @Nullable final WorldUser storedUser) {
        final long now = System.currentTimeMillis();
        final long firstLogin = (storedUser == null) ? now : storedUser.getFirstLogin();

        final WorldUser user = this.userFactory.create(uniqueId, name, firstLogin, now);
        final WorldUserSkin storedSkin = (storedUser == null) ? null : storedUser.getSkin();

        user.setSkin((skin == null) ? storedSkin : skin);

        if (storedUser != null) {
            storedUser.getLastLocations().values().forEach(user::setLastLocation);
        }

        this.userRegistry.register(user);

        final CompletableFuture<Void> future = this.userRepository.save(user);

        if (storedUser != null) {
            this.handleFailure(future, "Failed to save User " + uniqueId);
            return;
        }

        this.handleFailure(
                future.thenCompose(ignored -> this.userRepository.find(uniqueId))
                        .thenAccept(found -> found.ifPresent(stored -> this.restoreUser(user, stored))),
                "Failed to persist or restore User " + uniqueId
        );
    }

    @Override
    public void logout(@NotNull final UUID uniqueId, @Nullable final Location location) {
        this.userRegistry.find(uniqueId)
                .filter(WorldUser.class::isInstance)
                .map(WorldUser.class::cast)
                .ifPresent(user -> {
                    this.userRegistry.unregister(user);

                    user.setLastLogin(System.currentTimeMillis());

                    if ((location != null) && (location.getWorld() != null)) {
                        user.setLastLocation(location);
                    }

                    this.handleFailure(
                            this.userRepository.saveAll(List.of(user)),
                            "Failed to save User " + uniqueId
                    );
                });
    }

    @Override
    public void changeWorld(@NotNull final UUID uniqueId, @NotNull final Location from) {
        this.userRegistry.find(uniqueId)
                .filter(WorldUser.class::isInstance)
                .map(WorldUser.class::cast)
                .ifPresent(user -> this.updateLocation(user, from));
    }

    private void updateLocation(@NotNull final WorldUser user, @NotNull final Location location) {
        if (location.getWorld() == null) {
            return;
        }

        user.setLastLocation(location);

        final WorldUserLocation lastLocation = user.getLastLocations().get(location.getWorld().getKey());

        if (lastLocation == null) {
            return;
        }

        this.handleFailure(
                this.userRepository.saveLocation(user.getUniqueId(), lastLocation),
                "Failed to save Location for User " + user.getUniqueId()
        );
    }

    private void restoreUser(@NotNull final WorldUser user, @NotNull final WorldUser storedUser) {
        if (this.userRegistry.find(user.getUniqueId()).filter(current -> current == user).isEmpty()) {
            return;
        }

        user.setFirstLogin(storedUser.getFirstLogin());

        if (user.getSkin() == null) {
            user.setSkin(storedUser.getSkin());
        }

        storedUser.getLastLocations().values().stream()
                .filter(location -> !user.getLastLocations().containsKey(location.getWorldKey()))
                .forEach(user::setLastLocation);
    }

    private void handleFailure(@NotNull final CompletableFuture<?> future, @NotNull final String message) {
        future.whenComplete((result, exception) -> {
            if (exception != null) {
                this.multiWorldApi.getLogger().log(Level.WARNING, message, exception);
            }
        });
    }

}