package com.dev7ex.multiworld.confirmation;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRegistry;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationTask;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
public final class DefaultWorldConfirmationRegistry extends DefaultWorldModule implements WorldConfirmationRegistry {

    private final Map<Object, Map<NamespacedKey, WorldConfirmationTask>> tasks = new HashMap<>();

    public DefaultWorldConfirmationRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
    }

    @Override
    public void onDisable() {
        this.unregisterAll().forEach(WorldConfirmationTask::cancelTimeout);
    }

    @Override
    public synchronized boolean register(@NotNull final WorldConfirmationTask task) {
        final Object senderKey = this.resolveSenderKey(task.getRequest().getSender());

        return this.tasks.computeIfAbsent(senderKey, key -> new HashMap<>())
                .putIfAbsent(task.getRequest().getKey(), task) == null;
    }

    @Override
    public synchronized boolean unregister(@NotNull final WorldConfirmationTask task) {
        final Object senderKey = this.resolveSenderKey(task.getRequest().getSender());
        final Map<NamespacedKey, WorldConfirmationTask> tasks = this.tasks.get(senderKey);

        if (tasks == null) {
            return false;
        }
        final NamespacedKey key = task.getRequest().getKey();

        if (tasks.get(key) != task) {
            return false;
        }
        tasks.remove(key);

        if (tasks.isEmpty()) {
            this.tasks.remove(senderKey);
        }
        return true;
    }

    @Override
    @NotNull
    public synchronized Optional<WorldConfirmationTask> unregister(@NotNull final CommandSender sender, @NotNull final NamespacedKey key) {
        final Object senderKey = this.resolveSenderKey(sender);
        final Map<NamespacedKey, WorldConfirmationTask> tasks = this.tasks.get(senderKey);

        if (tasks == null) {
            return Optional.empty();
        }
        final WorldConfirmationTask task = tasks.remove(key);

        if (tasks.isEmpty()) {
            this.tasks.remove(senderKey);
        }
        return Optional.ofNullable(task);
    }

    @Override
    @NotNull
    public synchronized Collection<WorldConfirmationTask> unregisterAll(@NotNull final CommandSender sender) {
        final Map<NamespacedKey, WorldConfirmationTask> tasks = this.tasks.remove(this.resolveSenderKey(sender));

        if (tasks == null) {
            return List.of();
        }
        return List.copyOf(tasks.values());
    }

    @Override
    @NotNull
    public synchronized Collection<WorldConfirmationTask> unregisterAll() {
        final Collection<WorldConfirmationTask> tasks = this.getTasks();

        this.tasks.clear();

        return tasks;
    }

    @Override
    public synchronized boolean isRegistered(@NotNull final CommandSender sender, @NotNull final NamespacedKey key) {
        return this.find(sender, key).isPresent();
    }

    @Override
    @NotNull
    public synchronized Optional<WorldConfirmationTask> find(@NotNull final CommandSender sender, @NotNull final NamespacedKey key) {
        return Optional.ofNullable(this.tasks.getOrDefault(this.resolveSenderKey(sender), Map.of()).get(key));
    }

    @Override
    @NotNull
    public synchronized Collection<WorldConfirmationTask> findAll(@NotNull final CommandSender sender) {
        return List.copyOf(this.tasks.getOrDefault(this.resolveSenderKey(sender), Map.of()).values());
    }

    @Override
    @NotNull
    public synchronized Collection<WorldConfirmationTask> getTasks() {
        return this.tasks.values().stream()
                .flatMap(tasks -> tasks.values().stream())
                .toList();
    }

    @NotNull
    private Object resolveSenderKey(@NotNull final CommandSender sender) {
        if (sender instanceof final Player player) {
            return player.getUniqueId();
        }
        return sender;
    }

}