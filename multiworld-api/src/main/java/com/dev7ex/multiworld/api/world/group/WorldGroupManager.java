package com.dev7ex.multiworld.api.world.group;

import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupDeleteOperation;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 22.11.2026
 */
public interface WorldGroupManager {

    @NotNull
    OperationResult<WorldGroup, WorldGroupCreateOperation.Failure> create(final int groupId, @NotNull final String groupName, @NotNull final String creatorName);

    @NotNull
    OperationResult<WorldGroup, WorldGroupDeleteOperation.Failure> delete(final int groupId);

}
