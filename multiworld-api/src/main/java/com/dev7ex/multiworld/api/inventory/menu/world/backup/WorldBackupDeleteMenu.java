package com.dev7ex.multiworld.api.inventory.menu.world.backup;

import com.dev7ex.multiworld.api.world.backup.WorldBackup;
import org.jetbrains.annotations.NotNull;

/**
 * Represents the confirmation menu for deleting a backup.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public interface WorldBackupDeleteMenu {

    @NotNull
    WorldBackup getBackup();

}
