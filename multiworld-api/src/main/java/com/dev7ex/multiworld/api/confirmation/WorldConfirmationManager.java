package com.dev7ex.multiworld.api.confirmation;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
public interface WorldConfirmationManager {

    boolean submit(@NotNull final WorldConfirmationRequest request);

    boolean isPending(@NotNull final CommandSender sender);

    boolean isPending(@NotNull final CommandSender sender, @NotNull final NamespacedKey key);

    boolean confirm(@NotNull final CommandSender sender);

    boolean confirm(@NotNull final CommandSender sender, @NotNull final NamespacedKey key);

    boolean confirm(@NotNull final CommandSender sender, final int token);

    boolean deny(@NotNull final CommandSender sender);

    boolean deny(@NotNull final CommandSender sender, @NotNull final NamespacedKey key);

    boolean deny(@NotNull final CommandSender sender, final int token);

    void discard(@NotNull final CommandSender sender, @NotNull final NamespacedKey key);

    void discardAll(@NotNull final CommandSender sender);

    void discardAll();

}