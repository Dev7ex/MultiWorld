package com.dev7ex.multiworld.confirmation;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationManager;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRegistry;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRequest;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationTask;
import com.dev7ex.multiworld.api.event.confirmation.WorldConfirmationConfirmEvent;
import com.dev7ex.multiworld.api.event.confirmation.WorldConfirmationDenyEvent;
import com.dev7ex.multiworld.api.event.confirmation.WorldConfirmationSubmitEvent;
import com.dev7ex.multiworld.api.event.confirmation.WorldConfirmationTimeoutEvent;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author Dev7ex
 * @since 19.11.2026
 */
public class DefaultWorldConfirmationManager implements WorldConfirmationManager {

    private final MultiWorldApi multiWorldApi;
    private final WorldConfirmationRegistry confirmationRegistry;

    private final AtomicInteger tokenCounter = new AtomicInteger();
    private final Set<WorldConfirmationTask> confirmingTasks = ConcurrentHashMap.newKeySet();

    public DefaultWorldConfirmationManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
        this.confirmationRegistry = multiWorldApi.getConfirmationRegistry();
    }

    @Override
    public boolean submit(@NotNull final WorldConfirmationRequest request) {
        this.checkThread(request.getSender());

        if (request.getTimeout().isNegative() || request.getTimeout().isZero()) {
            throw new IllegalArgumentException("Timeout must be positive");
        }
        if (this.isPending(request.getSender(), request.getKey())) {
            return false;
        }
        final WorldConfirmationSubmitEvent event = new WorldConfirmationSubmitEvent(request.getSender(), request);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return false;
        }
        final int token = this.tokenCounter.incrementAndGet();
        final WorldConfirmationTask task = new DefaultWorldConfirmationTask(this.multiWorldApi, token, request);

        if (!this.confirmationRegistry.register(task)) {
            return false;
        }
        try {
            task.startTimeout(() -> this.handleTimeout(task));
        } catch (final RuntimeException exception) {
            this.confirmationRegistry.unregister(task);
            task.cancelTimeout();

            throw exception;
        }
        return true;
    }

    @Override
    public boolean isPending(@NotNull final CommandSender sender) {
        return !this.confirmationRegistry.findAll(sender).isEmpty();
    }

    @Override
    public boolean isPending(@NotNull final CommandSender sender, @NotNull final NamespacedKey key) {
        return this.confirmationRegistry.isRegistered(sender, key);
    }

    @Override
    public boolean confirm(@NotNull final CommandSender sender) {
        this.checkThread(sender);

        return this.findTask(sender)
                .map(task -> this.handleConfirm(sender, task))
                .orElse(false);
    }

    @Override
    public boolean confirm(@NotNull final CommandSender sender, @NotNull final NamespacedKey key) {
        this.checkThread(sender);

        return this.confirmationRegistry.find(sender, key)
                .map(task -> this.handleConfirm(sender, task))
                .orElse(false);
    }

    @Override
    public boolean confirm(@NotNull final CommandSender sender, final int token) {
        this.checkThread(sender);

        return this.findTask(sender, token)
                .map(task -> this.handleConfirm(sender, task))
                .orElse(false);
    }

    @Override
    public boolean deny(@NotNull final CommandSender sender) {
        this.checkThread(sender);

        return this.findTask(sender)
                .map(task -> this.handleDeny(sender, task))
                .orElse(false);
    }

    @Override
    public boolean deny(@NotNull final CommandSender sender, @NotNull final NamespacedKey key) {
        this.checkThread(sender);

        return this.confirmationRegistry.find(sender, key)
                .map(task -> this.handleDeny(sender, task))
                .orElse(false);
    }

    @Override
    public boolean deny(@NotNull final CommandSender sender, final int token) {
        this.checkThread(sender);

        return this.findTask(sender, token)
                .map(task -> this.handleDeny(sender, task))
                .orElse(false);
    }

    @Override
    public void discard(@NotNull final CommandSender sender, @NotNull final NamespacedKey key) {
        this.confirmationRegistry.unregister(sender, key)
                .ifPresent(WorldConfirmationTask::cancelTimeout);
    }

    @Override
    public void discardAll(@NotNull final CommandSender sender) {
        this.confirmationRegistry.unregisterAll(sender)
                .forEach(WorldConfirmationTask::cancelTimeout);
    }

    @Override
    public void discardAll() {
        this.confirmationRegistry.unregisterAll()
                .forEach(WorldConfirmationTask::cancelTimeout);
    }

    private boolean handleConfirm(@NotNull final CommandSender sender, @NotNull final WorldConfirmationTask task) {
        if (!this.confirmingTasks.add(task)) {
            return false;
        }
        try {
            final WorldConfirmationRequest request = task.getRequest();

            if (this.confirmationRegistry.find(sender, request.getKey()).orElse(null) != task) {
                return false;
            }
            final WorldConfirmationConfirmEvent event = new WorldConfirmationConfirmEvent(sender, request);

            Bukkit.getPluginManager().callEvent(event);

            if (event.isCancelled()) {
                return false;
            }
            if (!this.confirmationRegistry.unregister(task)) {
                return false;
            }
            task.cancelTimeout();
            request.handleConfirm(sender);

            return true;
        } finally {
            this.confirmingTasks.remove(task);
        }
    }

    private boolean handleDeny(@NotNull final CommandSender sender, @NotNull final WorldConfirmationTask task) {
        if (!this.confirmationRegistry.unregister(task)) {
            return false;
        }
        task.cancelTimeout();

        final WorldConfirmationRequest request = task.getRequest();

        Bukkit.getPluginManager().callEvent(new WorldConfirmationDenyEvent(sender, request));

        request.handleDeny(sender);

        return true;
    }

    private void handleTimeout(@NotNull final WorldConfirmationTask task) {
        if (!this.confirmationRegistry.unregister(task)) {
            return;
        }
        task.cancelTimeout();

        final WorldConfirmationRequest request = task.getRequest();

        this.runOnSender(request.getSender(), () -> {
            Bukkit.getPluginManager().callEvent(new WorldConfirmationTimeoutEvent(request.getSender(), request));

            request.handleTimeout(request.getSender());
        });
    }

    private void runOnSender(@NotNull final CommandSender sender, @NotNull final Runnable action) {
        if (sender instanceof final Player player) {
            this.multiWorldApi.getScheduler().runOnEntity(player, action);
            return;
        }
        this.multiWorldApi.getScheduler().runGlobal(action);
    }

    private void checkThread(@NotNull final CommandSender sender) {
        if (sender instanceof final Player player) {
            if (!this.multiWorldApi.getScheduler().isEntityThread(player)) {
                throw new IllegalStateException("Confirmation must be processed on the entity thread");
            }
            return;
        }
        if (!this.multiWorldApi.getScheduler().isGlobalThread()) {
            throw new IllegalStateException("Confirmation must be processed on the global thread");
        }
    }

    @NotNull
    private Optional<WorldConfirmationTask> findTask(@NotNull final CommandSender sender) {
        final Collection<WorldConfirmationTask> tasks = this.confirmationRegistry.findAll(sender);

        if (tasks.size() != 1) {
            return Optional.empty();
        }
        return tasks.stream().findFirst();
    }

    @NotNull
    private Optional<WorldConfirmationTask> findTask(@NotNull final CommandSender sender, final int token) {
        return this.confirmationRegistry.findAll(sender).stream()
                .filter(task -> task.getToken() == token)
                .findFirst();
    }

}