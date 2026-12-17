package com.dev7ex.multiworld.api.confirmation;

import com.dev7ex.multiworld.api.module.WorldModule;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
public interface WorldConfirmationRegistry extends WorldModule {

    boolean register(@NotNull final WorldConfirmationTask task);

    boolean unregister(@NotNull final WorldConfirmationTask task);

    @NotNull
    Optional<WorldConfirmationTask> unregister(@NotNull final CommandSender sender, @NotNull final NamespacedKey key);

    @NotNull
    Collection<WorldConfirmationTask> unregisterAll(@NotNull final CommandSender sender);

    @NotNull
    Collection<WorldConfirmationTask> unregisterAll();

    boolean isRegistered(@NotNull final CommandSender sender, @NotNull final NamespacedKey key);

    @NotNull
    Optional<WorldConfirmationTask> find(@NotNull final CommandSender sender, @NotNull final NamespacedKey key);

    @NotNull
    Collection<WorldConfirmationTask> findAll(@NotNull final CommandSender sender);

    @NotNull
    Collection<WorldConfirmationTask> getTasks();

}