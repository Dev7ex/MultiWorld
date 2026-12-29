package com.dev7ex.multiworld.api.inventory.menu.world.backup;

import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.backup.WorldBackup;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Represents the paginated backup menu of a registered world.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public interface WorldBackupMainMenu {

    @NotNull
    WorldContext getWorldContext();

    @NotNull
    List<WorldBackup> getBackups();

}
