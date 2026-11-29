
package com.dev7ex.multiworld.user;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.user.*;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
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

        if ((storedUser != null) && (storedUser.getName().equals(name)) && (!this.isSkinChanged(storedSkin, skin))) {
            return;
        }

        final CompletableFuture<Void> saved = this.userRepository.save(user);

        if (storedUser != null) {
            saved.exceptionally(exception -> {
                this.multiWorldApi.getLogger().log(Level.WARNING, "Can't save User " + uniqueId, exception);
                return null;
            });
            return;
        }

        saved.thenCompose(ignored -> this.userRepository.find(uniqueId))
                .thenAccept(found -> found.ifPresent(stored -> {
                    if (this.userRegistry.find(uniqueId).filter(current -> current == user).isEmpty()) {
                        return;
                    }

                    user.setFirstLogin(stored.getFirstLogin());

                    if (user.getSkin() == null) {
                        user.setSkin(stored.getSkin());
                    }

                    stored.getLastLocations().values().stream()
                            .filter(location -> !user.getLastLocations().containsKey(location.getWorldKey()))
                            .forEach(user::setLastLocation);
                }))
                .exceptionally(exception -> {
                    this.multiWorldApi.getLogger().log(Level.WARNING, "Can't load User " + uniqueId, exception);
                    return null;
                });
    }

    @Override
    public void logout(@NotNull final UUID uniqueId, @Nullable final Location location) {
        this.userRegistry.find(uniqueId)
                .filter(WorldUser.class::isInstance)
                .map(WorldUser.class::cast)
                .ifPresent(user -> {
                    this.userRegistry.unregister(user);
                    user.setLastLogin(System.currentTimeMillis());

                    this.userRepository.save(user)
                            .exceptionally(exception -> {
                                this.multiWorldApi.getLogger().log(Level.WARNING, "Can't save User " + uniqueId, exception);
                                return null;
                            });

                    if ((location != null) && (location.getWorld() != null)) {
                        this.updateLocation(user, location);
                    }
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

        final var lastLocation = user.getLastLocations().get(location.getWorld().getKey());

        if (lastLocation == null) {
            return;
        }

        this.userRepository.saveLocation(user.getUniqueId(), lastLocation)
                .exceptionally(exception -> {
                    this.multiWorldApi.getLogger().log(Level.WARNING, "Can't save Location for User " + user.getUniqueId(), exception);
                    return null;
                });
    }

    private boolean isSkinChanged(@Nullable final WorldUserSkin storedSkin, @Nullable final WorldUserSkin skin) {
        if (skin == null) {
            return false;
        }

        if (storedSkin == null) {
            return true;
        }

        return (!Objects.equals(skin.getValue(), storedSkin.getValue()))
                || (!Objects.equals(skin.getSignature(), storedSkin.getSignature()));
    }

}
