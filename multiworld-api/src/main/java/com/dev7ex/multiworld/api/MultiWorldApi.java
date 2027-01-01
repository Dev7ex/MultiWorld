package com.dev7ex.multiworld.api;

import com.dev7ex.multicommon.api.configuration.ConfigurationHolder;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationManager;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRegistry;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenuRegistry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import com.dev7ex.multiworld.api.module.WorldModuleManager;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.storage.WorldStorageManager;
import com.dev7ex.multiworld.api.storage.WorldStorageProviderRegistry;
import com.dev7ex.multiworld.api.user.WorldUserFactory;
import com.dev7ex.multiworld.api.user.WorldUserManager;
import com.dev7ex.multiworld.api.user.WorldUserRegistry;
import com.dev7ex.multiworld.api.user.WorldUserRepository;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryFactory;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryRegistry;
import com.dev7ex.multiworld.api.user.inventory.WorldUserInventoryManager;
import com.dev7ex.multiworld.api.world.*;
import com.dev7ex.multiworld.api.world.backup.WorldBackupFactory;
import com.dev7ex.multiworld.api.world.backup.WorldBackupManager;
import com.dev7ex.multiworld.api.world.backup.WorldBackupRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlagRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlagManager;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorFactory;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRepository;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorResolver;
import com.dev7ex.multiworld.api.world.generator.terrain.WorldTerrainProviderRegistry;
import com.dev7ex.multiworld.api.world.generator.terrain.layer.GenerationLayerRegistry;
import com.dev7ex.multiworld.api.world.group.WorldGroupFactory;
import com.dev7ex.multiworld.api.world.group.WorldGroupManager;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.api.world.group.WorldGroupRepository;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

/**
 * Provides the central access point to the MultiWorld API.
 *
 * <p>The API exposes the services responsible for world management, world groups,
 * generators, backups, user management, storage, localization and other
 * MultiWorld subsystems.</p>
 *
 * <p>Service instances are initialized and managed by the plugin implementation.
 * Unless otherwise documented, the service accessors are intended to be used
 * after MultiWorld has been successfully enabled and before it is disabled.</p>
 *
 * <p>Service references are exposed without replacement methods. Components
 * such as managers and registries may still provide their own operations.</p>
 *
 * @author Dev7ex
 */
public interface MultiWorldApi extends Plugin, ConfigurationHolder {

    // Core services

    /**
     * Returns the MultiWorld configuration.
     *
     * @return the plugin configuration
     */
    @NotNull
    MultiWorldApiConfiguration getConfiguration();

    /**
     * Returns the scheduler abstraction used to execute platform-compatible tasks.
     *
     * @return the world scheduler
     */
    @NotNull
    WorldScheduler getScheduler();

    /**
     * Returns the manager responsible for the lifecycle of MultiWorld modules.
     *
     * @return the module manager
     */
    @NotNull
    WorldModuleManager getModuleManager();

    // Directories

    /**
     * Returns the directory used to store world backups.
     *
     * @return the backup directory, or {@code null} if not initialized
     */
    @Nullable
    File getBackupDirectory();

    /**
     * Returns the directory used to store database files.
     *
     * @return the database directory, or {@code null} if not initialized
     */
    @Nullable
    File getDatabaseDirectory();

    /**
     * Returns the directory used for world generator resources.
     *
     * @return the generator directory, or {@code null} if not initialized
     */
    @Nullable
    File getGeneratorDirectory();

    /**
     * Returns the directory used to store localization resources.
     *
     * @return the language directory, or {@code null} if not initialized
     */
    @Nullable
    File getLanguageDirectory();

    /**
     * Returns the directory used to store MultiWorld log files.
     *
     * @return the log directory, or {@code null} if not initialized
     */
    @Nullable
    File getLogDirectory();

    /**
     * Returns the directory used to store user data.
     *
     * @return the user directory, or {@code null} if not initialized
     */
    @Nullable
    File getUserDirectory();

    // Confirmation

    /**
     * Returns the manager responsible for submitting and resolving confirmation requests.
     *
     * @return the confirmation manager
     */
    @NotNull
    WorldConfirmationManager getConfirmationManager();

    /**
     * Returns the registry containing pending confirmation tasks.
     *
     * @return the confirmation registry
     */
    @NotNull
    WorldConfirmationRegistry getConfirmationRegistry();

    // Inventory menus

    /**
     * Returns the registry responsible for managing world inventory menus.
     *
     * @return the inventory menu registry
     */
    @NotNull
    WorldInventoryMenuRegistry getInventoryMenuRegistry();

    // Localization

    /**
     * Returns the manager responsible for resolving localized messages and components.
     *
     * @return the localization manager
     */
    @NotNull
    WorldLocalizationManager getLocalizationManager();

    /**
     * Returns the registry of available localization resources.
     *
     * @return the localization registry
     */
    @NotNull
    WorldLocalizationRegistry getLocalizationRegistry();

    // Storage

    /**
     * Returns the manager responsible for storage initialization and shutdown.
     *
     * @return the storage manager
     */
    @NotNull
    WorldStorageManager getStorageManager();

    // Users

    /**
     * Returns the factory responsible for constructing world user objects.
     *
     * @return the world user factory
     */
    @NotNull
    WorldUserFactory getUserFactory();

    /**
     * Returns the manager responsible for world user lifecycle operations.
     *
     * @return the world user manager
     */
    @NotNull
    WorldUserManager getUserManager();

    /**
     * Returns the registry of world users managed at runtime.
     *
     * @return the world user registry
     */
    @NotNull
    WorldUserRegistry getUserRegistry();

    /**
     * Returns the repository responsible for persistent world user data.
     *
     * @return the world user repository
     */
    @NotNull
    WorldUserRepository getUserRepository();

    // User inventories

    /**
     * Returns the factory responsible for constructing user inventory objects.
     *
     * @return the user inventory factory
     */
    @NotNull
    WorldUserInventoryFactory getUserInventoryFactory();

    /**
     * Returns the registry of world user inventories.
     *
     * @return the user inventory registry
     */
    @NotNull
    WorldUserInventoryRegistry getUserInventoryRegistry();

    /** Returns the player-state and inventory scope manager. */
    @NotNull
    WorldUserInventoryManager getUserInventoryManager();

    // World backups

    /**
     * Returns the factory responsible for constructing world backup objects.
     *
     * @return the world backup factory
     */
    @NotNull
    WorldBackupFactory getBackupFactory();

    /**
     * Returns the manager responsible for world backup operations.
     *
     * @return the world backup manager
     */
    @NotNull
    WorldBackupManager getBackupManager();

    /**
     * Returns the registry of world backups.
     *
     * @return the world backup registry
     */
    @NotNull
    WorldBackupRegistry getBackupRegistry();

    // World flags

    /**
     * Returns the registry of available world flags.
     *
     * @return the world flag registry
     */
    @NotNull
    WorldFlagRegistry getFlagRegistry();

    /** Returns the central typed world flag manager. */
    @NotNull
    WorldFlagManager getFlagManager();

    // World generators

    /**
     * Returns the factory responsible for constructing world generator objects.
     *
     * @return the world generator factory
     */
    @NotNull
    WorldGeneratorFactory getGeneratorFactory();

    /**
     * Returns the registry of available world generator providers.
     *
     * @return the world generator registry
     */
    @NotNull
    WorldGeneratorRegistry getGeneratorRegistry();

    /**
     * Returns the repository responsible for persistent world generator data.
     *
     * @return the world generator repository
     */
    @NotNull
    WorldGeneratorRepository getGeneratorRepository();

    /**
     * Returns the resolver responsible for resolving registered world generators.
     *
     * @return the world generator resolver
     */
    @NotNull
    WorldGeneratorResolver getGeneratorResolver();

    /**
     * Returns the registry of available terrain providers.
     *
     * @return the terrain provider registry
     */
    @NotNull
    WorldTerrainProviderRegistry getTerrainProviderRegistry();

    /**
     * Returns the registry of available world generation layers.
     *
     * @return the generation layer registry
     */
    @NotNull
    GenerationLayerRegistry getGenerationLayerRegistry();

    // World groups

    /**
     * Returns the factory responsible for constructing world groups and their builders.
     *
     * @return the world group factory
     */
    @NotNull
    WorldGroupFactory getGroupFactory();

    /**
     * Returns the manager responsible for creating, deleting and modifying world groups.
     *
     * @return the world group manager
     */
    @NotNull
    WorldGroupManager getGroupManager();

    /**
     * Returns the registry of world groups and their hierarchy.
     *
     * @return the world group registry
     */
    @NotNull
    WorldGroupRegistry getGroupRegistry();

    /**
     * Returns the repository responsible for persistent world group data.
     *
     * @return the world group repository
     */
    @NotNull
    WorldGroupRepository getGroupRepository();

    // Worlds

    /**
     * Returns the factory responsible for constructing world-related objects.
     *
     * @return the world factory
     */
    @NotNull
    WorldFactory getWorldFactory();

    /**
     * Returns the manager responsible for world lifecycle and management operations.
     *
     * @return the world manager
     */
    @NotNull
    WorldManager getWorldManager();

    /**
     * Returns the registry of worlds managed by MultiWorld.
     *
     * @return the world registry
     */
    @NotNull
    WorldRegistry getWorldRegistry();

    /**
     * Returns the repository responsible for persistent world data.
     *
     * @return the world repository
     */
    @NotNull
    WorldRepository getWorldRepository();

    /**
     * Returns the resolver responsible for resolving world references.
     *
     * @return the world resolver
     */
    @NotNull
    WorldResolver getWorldResolver();

    // Convenience methods

    /**
     * Returns the registry of storage providers managed by the storage manager.
     *
     * <p>This method delegates to {@link #getStorageManager()}.</p>
     *
     * @return the storage provider registry
     */
    @NotNull
    default WorldStorageProviderRegistry getStorageProviderRegistry() {
        return this.getStorageManager().getProviderRegistry();
    }

    /**
     * Creates a namespaced key using the namespace of the MultiWorld plugin.
     *
     * @param key the key without its namespace
     * @return the namespaced key
     * @throws IllegalArgumentException if the key is invalid
     */
    @NotNull
    default NamespacedKey createKey(@NotNull final String key) {
        return new NamespacedKey(this, key);
    }

}
