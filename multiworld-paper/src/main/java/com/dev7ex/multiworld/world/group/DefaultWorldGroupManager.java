package com.dev7ex.multiworld.world.group;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.world.group.WorldGroupCreateEvent;
import com.dev7ex.multiworld.api.event.world.group.WorldGroupDeleteEvent;
import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupManager;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupDeleteOperation;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * @author Dev7ex
 * @since 22.11.2026
 */
public class DefaultWorldGroupManager implements WorldGroupManager {

    private final MultiWorldApi multiWorldApi;

    public DefaultWorldGroupManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    @Override
    @NotNull
    public OperationResult<WorldGroup, WorldGroupCreateOperation.Failure> create(final int groupId, @NotNull final String groupName, @NotNull final String creatorName) {
        if (groupId < 0) {
            return OperationResult.failure(WorldGroupCreateOperation.Failure.INVALID_ID);
        }

        if (groupName.isBlank()) {
            return OperationResult.failure(WorldGroupCreateOperation.Failure.INVALID_NAME);
        }

        if (creatorName.isBlank()) {
            return OperationResult.failure(WorldGroupCreateOperation.Failure.INVALID_CREATOR_NAME);
        }

        if (this.multiWorldApi.getGroupRegistry().find(groupId).isPresent()) {
            return OperationResult.failure(WorldGroupCreateOperation.Failure.ID_ALREADY_EXISTS);
        }

        if (this.multiWorldApi.getGroupRegistry().find(groupName).isPresent()) {
            return OperationResult.failure(WorldGroupCreateOperation.Failure.NAME_ALREADY_EXISTS);
        }

        final WorldGroup worldGroup = this.multiWorldApi.getGroupFactory().create(groupId, groupName, creatorName);
        final WorldGroupCreateEvent event = new WorldGroupCreateEvent(worldGroup);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return OperationResult.failure(event.isNotifyOnCancel()
                    ? WorldGroupCreateOperation.Failure.CANCELLED
                    : WorldGroupCreateOperation.Failure.CANCELLED_SILENTLY);
        }

        return OperationResult.success(event.getGroup());
    }

    @Override
    @NotNull
    public OperationResult<WorldGroup, WorldGroupDeleteOperation.Failure> delete(final int groupId) {
        final Optional<WorldGroup> optionalGroup = this.multiWorldApi.getGroupRegistry().find(groupId);

        if (optionalGroup.isEmpty()) {
            return OperationResult.failure(WorldGroupDeleteOperation.Failure.NOT_FOUND);
        }

        final WorldGroup worldGroup = optionalGroup.get();
        final WorldGroupDeleteEvent event = new WorldGroupDeleteEvent(worldGroup);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return OperationResult.failure(event.isNotifyOnCancel()
                    ? WorldGroupDeleteOperation.Failure.CANCELLED
                    : WorldGroupDeleteOperation.Failure.CANCELLED_SILENTLY);
        }

        this.multiWorldApi.getGroupRepository().delete(groupId);
        this.multiWorldApi.getGroupRegistry().unregister(groupId);

        return OperationResult.success(worldGroup);
    }

}