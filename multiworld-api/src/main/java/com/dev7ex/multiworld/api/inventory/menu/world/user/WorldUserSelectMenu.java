package com.dev7ex.multiworld.api.inventory.menu.world.user;

import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Represents a paginated selection of online world users.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public interface WorldUserSelectMenu {

    @NotNull
    WorldContext getWorldContext();

    /** Returns the users in the latest completed menu snapshot. */
    @NotNull
    List<WorldUser> getUsers();

}
