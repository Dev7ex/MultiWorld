package com.dev7ex.multiworld.api.world.group;

import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupDeleteOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupModifyOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupMoveOperation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Mutating operations must run on the global server thread.
 * Use WorldScheduler.runGlobal on regionized servers.
 *
 * @author Dev7ex
 * @since 22.11.2026
 */
public interface WorldGroupManager {

    @NotNull
    default OperationResult<WorldGroup, WorldGroupCreateOperation> create(final int groupId, @NotNull final String groupName, @NotNull final String creatorName) {
        return this.create(groupId, null, groupName, creatorName);
    }

    @NotNull
    OperationResult<WorldGroup, WorldGroupCreateOperation> create(final int groupId, @Nullable final Integer parentId, @NotNull final String groupName, @NotNull final String creatorName);

    @NotNull
    OperationResult<WorldGroup, WorldGroupCreateOperation> create(@NotNull final WorldGroup group);

    @NotNull
    OperationResult<WorldGroup, WorldGroupDeleteOperation> delete(final int groupId);

    @NotNull
    OperationResult<WorldGroup, WorldGroupMoveOperation> move(final int groupId, @Nullable final Integer parentId);

    @NotNull
    OperationResult<WorldGroup, WorldGroupModifyOperation> modify(
            final int groupId,
            @NotNull final Map<WorldGroupProperty, ?> properties
    );

}