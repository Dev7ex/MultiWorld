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
import com.dev7ex.multiworld.api.world.*;
import com.dev7ex.multiworld.api.world.backup.WorldBackupFactory;
import com.dev7ex.multiworld.api.world.backup.WorldBackupManager;
import com.dev7ex.multiworld.api.world.backup.WorldBackupRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlagRegistry;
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

public interface MultiWorldApi extends Plugin, ConfigurationHolder {

    @NotNull
    default NamespacedKey createKey(@NotNull final String key) {
        return new NamespacedKey(this, key);
    }

    @NotNull
    MultiWorldApiConfiguration getConfiguration();

    @NotNull
    WorldScheduler getScheduler();

    @Nullable
    File getBackupDirectory();

    void setBackupDirectory(@NotNull final File backupDirectory);

    @Nullable
    File getDatabaseDirectory();

    void setDatabaseDirectory(@NotNull final File databaseDirectory);

    @Nullable
    File getGeneratorDirectory();

    void setGeneratorDirectory(@NotNull final File generatorDirectory);

    @Nullable
    File getLanguageDirectory();

    void setLanguageDirectory(@NotNull final File languageDirectory);

    @Nullable
    File getLogDirectory();

    void setLogDirectory(@NotNull final File logDirectory);

    @Nullable
    File getUserDirectory();

    void setUserDirectory(@NotNull final File userDirectory);

    @NotNull WorldConfirmationManager getConfirmationManager();

    @NotNull WorldConfirmationRegistry getConfirmationRegistry();

    @NotNull
    WorldInventoryMenuRegistry getInventoryMenuRegistry();

    void setInventoryMenuRegistry(@NotNull final WorldInventoryMenuRegistry inventoryMenuRegistry);

    @NotNull WorldLocalizationManager getLocalizationManager();

    void setLocalizationManager(@NotNull final WorldLocalizationManager localizationManager);

    @NotNull
    WorldLocalizationRegistry getLocalizationRegistry();

    void setLocalizationRegistry(@NotNull final WorldLocalizationRegistry localizationRegistry);

    @NotNull
    WorldModuleManager getModuleManager();

    void setModuleManager(@NotNull final WorldModuleManager moduleManager);

    @NotNull
    WorldStorageManager getStorageManager();

    void setStorageManager(@NotNull final WorldStorageManager storageManager);

    @NotNull
    default WorldStorageProviderRegistry getStorageProviderRegistry() {
        return this.getStorageManager().getProviderRegistry();
    }

    @NotNull
    WorldUserInventoryFactory getUserInventoryFactory();

    void setUserInventoryFactory(@NotNull final WorldUserInventoryFactory userInventoryFactory);

    @NotNull
    WorldUserInventoryRegistry getUserInventoryRegistry();

    void setUserInventoryRegistry(@NotNull final WorldUserInventoryRegistry userInventoryRegistry);

    @NotNull
    WorldUserFactory getUserFactory();

    void setUserFactory(@NotNull final WorldUserFactory userFactory);

    @NotNull
    WorldUserManager getUserManager();

    void setUserManager(@NotNull final WorldUserManager userManager);

    @NotNull
    WorldUserRegistry getUserRegistry();

    void setUserRegistry(@NotNull final WorldUserRegistry userRegistry);

    WorldUserRepository getUserRepository();

    void setUserRepository(@NotNull final WorldUserRepository userRepository);

    @NotNull WorldBackupFactory getBackupFactory();

    void setBackupFactory(@NotNull final WorldBackupFactory backupFactory);

    @NotNull
    WorldBackupManager getBackupManager();

    void setBackupManager(@NotNull final WorldBackupManager backupManager);

    @NotNull
    WorldBackupRegistry getBackupRegistry();

    void setBackupRegistry(@NotNull final WorldBackupRegistry backupRegistry);

    @NotNull
    WorldFlagRegistry getFlagRegistry();

    void setFlagRegistry(@NotNull final WorldFlagRegistry flagRegistry);

    @NotNull
    WorldGeneratorFactory getGeneratorFactory();

    void setGeneratorFactory(@NotNull final WorldGeneratorFactory generatorFactory);

    @NotNull
    WorldGeneratorRegistry getGeneratorRegistry();

    void setGeneratorRegistry(@NotNull final WorldGeneratorRegistry generatorRegistry);

    @NotNull
    WorldGeneratorRepository getGeneratorRepository();

    void setGeneratorRepository(@NotNull final WorldGeneratorRepository generatorRepository);

    @NotNull
    WorldGeneratorResolver getGeneratorResolver();

    void setGeneratorResolver(@NotNull final WorldGeneratorResolver generatorResolver);

    @NotNull
    WorldTerrainProviderRegistry getTerrainProviderRegistry();

    void setTerrainProviderRegistry(@NotNull final WorldTerrainProviderRegistry terrainProviderRegistry);

    @NotNull
    GenerationLayerRegistry getGenerationLayerRegistry();

    void setGenerationLayerRegistry(@NotNull final GenerationLayerRegistry generationLayerRegistry);

    @NotNull
    WorldGroupFactory getGroupFactory();

    void setGroupFactory(@NotNull final WorldGroupFactory groupFactory);

    @NotNull WorldGroupManager getGroupManager();

    void setGroupManager(@NotNull final WorldGroupManager groupManager);

    @NotNull
    WorldGroupRegistry getGroupRegistry();

    void setGroupRegistry(@NotNull final WorldGroupRegistry groupRegistry);

    WorldGroupRepository getGroupRepository();

    void setGroupRepository(@NotNull final WorldGroupRepository groupRepository);

    @NotNull
    WorldFactory getWorldFactory();

    void setWorldFactory(@NotNull final WorldFactory worldFactory);

    @NotNull
    WorldManager getWorldManager();

    void setWorldManager(@NotNull final WorldManager worldManager);

    @NotNull
    WorldRegistry getWorldRegistry();

    void setWorldRegistry(@NotNull final WorldRegistry worldRegistry);

    @NotNull WorldRepository getWorldRepository();

    void setWorldRepository(@NotNull final WorldRepository worldRepository);

    @NotNull
    WorldResolver getWorldResolver();

    void setWorldResolver(@NotNull final WorldResolver resolver);


}
