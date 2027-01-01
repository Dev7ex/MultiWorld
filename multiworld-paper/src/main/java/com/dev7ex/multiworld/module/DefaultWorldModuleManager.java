package com.dev7ex.multiworld.module;

import com.dev7ex.multiworld.api.module.WorldModule;
import com.dev7ex.multiworld.api.module.WorldModuleManager;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * @author Dev7ex
 * @since 13.04.2025
 */
public class DefaultWorldModuleManager implements WorldModuleManager {

    private final Map<UUID, WorldModule> modules = new LinkedHashMap<>();
    private final Map<UUID, WorldModuleState> states = new LinkedHashMap<>();

    @NotNull
    public synchronized Map<UUID, WorldModule> getModules() {
        return Map.copyOf(this.modules);
    }

    @NotNull
    public synchronized LinkedList<WorldModule> getRegisteredModules() {
        return this.modules.values().stream()
                .filter(module -> this.states.get(module.getUniqueId()) == WorldModuleState.REGISTERED)
                .collect(java.util.stream.Collectors.toCollection(LinkedList::new));
    }

    @NotNull
    public synchronized Optional<WorldModuleState> getState(@NotNull final WorldModule module) {
        return Optional.ofNullable(this.states.get(module.getUniqueId()));
    }

    @Override
    public synchronized void register(@NotNull final WorldModule module) {
        if (this.modules.putIfAbsent(module.getUniqueId(), module) != null) {
            throw new IllegalStateException("World module already registered: " + module.getUniqueId());
        }
        this.states.put(module.getUniqueId(), WorldModuleState.REGISTERED);
    }

    @Override
    public synchronized void unregister(@NotNull final WorldModule module) {
        if (this.modules.get(module.getUniqueId()) != module) return;
        this.disable(module);
        this.modules.remove(module.getUniqueId());
        this.states.remove(module.getUniqueId());
    }

    @Override
    public synchronized void unregister(@NotNull final Class<? extends WorldModule> moduleClazz) {
        this.find(moduleClazz).ifPresent(this::unregister);
    }

    @Override
    public synchronized Optional<WorldModule> find(@NotNull final Class<? extends WorldModule> moduleClazz) {
        return this.modules.values().stream().filter(module -> module.getClass().equals(moduleClazz)).findFirst();
    }

    @Override
    public synchronized void disable(@NotNull final WorldModule module) {
        final UUID id = module.getUniqueId();
        if (this.modules.get(id) != module || this.states.get(id) != WorldModuleState.ENABLED) return;
        this.states.put(id, WorldModuleState.DISABLING);
        try {
            module.onDisable();
            this.states.put(id, WorldModuleState.DISABLED);
        } catch (final RuntimeException | Error exception) {
            this.states.put(id, WorldModuleState.FAILED);
            throw exception;
        }
    }

    @Override
    public synchronized void disable(@NotNull final Class<? extends WorldModule> moduleClazz) {
        this.find(moduleClazz).ifPresent(this::disable);
    }

    @Override
    public synchronized void enableAll() {
        for (final WorldModule module : new ArrayList<>(this.modules.values())) {
            final UUID id = module.getUniqueId();
            if (this.states.get(id) != WorldModuleState.REGISTERED) continue;
            this.states.put(id, WorldModuleState.ENABLING);
            try {
                module.onEnable();
                this.states.put(id, WorldModuleState.ENABLED);
            } catch (final RuntimeException | Error exception) {
                this.states.put(id, WorldModuleState.FAILED);
                // Only successfully enabled modules may save or tear down state.
                try {
                    this.disableAll();
                } catch (final RuntimeException | Error cleanup) {
                    exception.addSuppressed(cleanup);
                }
                throw exception;
            }
        }
    }

    @Override
    public synchronized void disableAll() {
        final List<WorldModule> ordered = new ArrayList<>(this.modules.values());
        Collections.reverse(ordered);
        final IllegalStateException failure = new IllegalStateException("Failed to disable world modules");
        for (final WorldModule module : ordered) {
            try {
                this.disable(module);
            } catch (final RuntimeException | Error exception) {
                failure.addSuppressed(exception);
            }
        }
        this.modules.clear();
        this.states.clear();
        if (failure.getSuppressed().length != 0) throw failure;
    }

}
