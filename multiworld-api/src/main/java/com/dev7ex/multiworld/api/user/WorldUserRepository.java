package com.dev7ex.multiworld.api.user;

import com.dev7ex.multicommon.api.storage.repository.Repository;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * @author Dev7ex
 * @since 18.06.2023
 */
public interface WorldUserRepository extends Repository {

    @NotNull
    CompletableFuture<Optional<WorldUser>> find(@NotNull final UUID uniqueId);

    @NotNull
    CompletableFuture<Void> save(@NotNull final WorldUser user);

    @NotNull
    CompletableFuture<Void> saveLocation(@NotNull final UUID uniqueId, @NotNull final WorldUserLocation location);

    @NotNull
    CompletableFuture<Void> saveAll(@NotNull final Collection<? extends WorldUser> users);

}
