package com.dev7ex.multiworld.world.group;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.world.group.WorldGroupCreateEvent;
import com.dev7ex.multiworld.api.event.world.group.WorldGroupDeleteEvent;
import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupManager;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupDeleteOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupMoveOperation;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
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
    public OperationResult<WorldGroup, WorldGroupCreateOperation> create(final int groupId, @Nullable final Integer parentId, @NotNull final String groupName, @NotNull final String creatorName) {
        final WorldGroupCreateOperation validation = this.validateCreate(groupId, parentId, groupName, creatorName);

        if (validation != null) {
            return OperationResult.failure(validation);
        }
        final WorldGroup worldGroup = this.multiWorldApi.getGroupFactory().create(groupId, parentId, groupName, creatorName);

        return this.create(worldGroup);
    }

    @Override
    @NotNull
    public OperationResult<WorldGroup, WorldGroupCreateOperation> create(@NotNull final WorldGroup group) {
        final WorldGroupCreateOperation validation = this.validateCreate(
                group.getId(),
                group.getParentId(),
                group.getName(),
                group.getCreatorName()
        );

        if (validation != null) {
            return OperationResult.failure(validation);
        }
        final WorldGroupCreateEvent event = new WorldGroupCreateEvent(group);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return OperationResult.failure(event.isNotifyOnCancel()
                    ? WorldGroupCreateOperation.CANCELLED
                    : WorldGroupCreateOperation.CANCELLED_SILENTLY);
        }
        final WorldGroup createdGroup = event.getGroup();

        final WorldGroupCreateOperation eventValidation = this.validateCreate(
                createdGroup.getId(),
                createdGroup.getParentId(),
                createdGroup.getName(),
                createdGroup.getCreatorName()
        );

        if (eventValidation != null) {
            return OperationResult.failure(eventValidation);
        }

        this.multiWorldApi.getGroupRepository().insert(createdGroup).join();
        this.multiWorldApi.getGroupRegistry().register(createdGroup);

        return OperationResult.success(createdGroup);
    }

    @Override
    @NotNull
    public OperationResult<WorldGroup, WorldGroupDeleteOperation> delete(final int groupId) {
        final WorldGroupRegistry groupRegistry = this.multiWorldApi.getGroupRegistry();
        final Optional<WorldGroup> optionalGroup = groupRegistry.find(groupId);

        if (optionalGroup.isEmpty()) {
            return OperationResult.failure(WorldGroupDeleteOperation.NOT_FOUND);
        }
        final WorldGroup worldGroup = optionalGroup.get();
        final WorldGroupDeleteOperation validation = this.validateDelete(worldGroup);

        if (validation != null) {
            return OperationResult.failure(validation);
        }
        final WorldGroupDeleteEvent event = new WorldGroupDeleteEvent(worldGroup);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return OperationResult.failure(event.isNotifyOnCancel()
                    ? WorldGroupDeleteOperation.CANCELLED
                    : WorldGroupDeleteOperation.CANCELLED_SILENTLY);
        }
        final WorldGroupDeleteOperation eventValidation = this.validateDelete(worldGroup);

        if (eventValidation != null) {
            return OperationResult.failure(eventValidation);
        }

        this.multiWorldApi.getGroupRepository().delete(groupId).join();
        groupRegistry.unregister(worldGroup);

        return OperationResult.success(worldGroup);
    }

    @Override
    @NotNull
    public OperationResult<WorldGroup, WorldGroupMoveOperation> move(final int groupId, @Nullable final Integer parentId) {
        final WorldGroupRegistry groupRegistry = this.multiWorldApi.getGroupRegistry();
        final Optional<WorldGroup> optionalGroup = groupRegistry.find(groupId);

        if (optionalGroup.isEmpty()) {
            return OperationResult.failure(WorldGroupMoveOperation.NOT_FOUND);
        }
        final WorldGroup worldGroup = optionalGroup.get();
        final WorldGroupMoveOperation validation = this.validateMove(worldGroup, parentId);

        if (validation != null) {
            return OperationResult.failure(validation);
        }
        final WorldGroup updatedGroup = this.multiWorldApi.getGroupFactory().builder(worldGroup)
                .parentId(parentId)
                .build();

        this.multiWorldApi.getGroupRepository().update(updatedGroup).join();

        worldGroup.setParentId(parentId);

        return OperationResult.success(worldGroup);
    }

    @Nullable
    private WorldGroupCreateOperation validateCreate(final int groupId,
                                                     @Nullable final Integer parentId,
                                                     @NotNull final String groupName,
                                                     @NotNull final String creatorName) {
        final WorldGroupRegistry groupRegistry = this.multiWorldApi.getGroupRegistry();

        if (groupId < 0) {
            return WorldGroupCreateOperation.INVALID_ID;
        }

        if (groupName.isBlank()) {
            return WorldGroupCreateOperation.INVALID_NAME;
        }

        if (creatorName.isBlank()) {
            return WorldGroupCreateOperation.INVALID_CREATOR_NAME;
        }

        if (groupRegistry.isRegistered(groupId)) {
            return WorldGroupCreateOperation.ID_ALREADY_EXISTS;
        }

        if (groupRegistry.isRegistered(groupName)) {
            return WorldGroupCreateOperation.NAME_ALREADY_EXISTS;
        }

        if (parentId != null) {
            if ((parentId < 0) || (parentId == groupId)) {
                return WorldGroupCreateOperation.INVALID_PARENT_ID;
            }

            if (!groupRegistry.isRegistered(parentId)) {
                return WorldGroupCreateOperation.PARENT_NOT_FOUND;
            }
        }

        return null;
    }

    @Nullable
    private WorldGroupDeleteOperation validateDelete(@NotNull final WorldGroup group) {
        final WorldGroupRegistry groupRegistry = this.multiWorldApi.getGroupRegistry();

        if (groupRegistry.find(group.getId()).filter(currentGroup -> currentGroup == group).isEmpty()) {
            return WorldGroupDeleteOperation.NOT_FOUND;
        }

        if (groupRegistry.isDefaultGroup(group)) {
            return WorldGroupDeleteOperation.DEFAULT_GROUP;
        }

        if (groupRegistry.hasSubGroups(group)) {
            return WorldGroupDeleteOperation.HAS_SUB_GROUPS;
        }

        if (this.multiWorldApi.getWorldRegistry().getWorlds().stream()
                .anyMatch(world -> Objects.equals(world.getGroupId(), group.getId()))) {
            return WorldGroupDeleteOperation.NOT_EMPTY;
        }

        return null;
    }

    @Nullable
    private WorldGroupMoveOperation validateMove(@NotNull final WorldGroup group, @Nullable final Integer parentId) {
        final WorldGroupRegistry groupRegistry = this.multiWorldApi.getGroupRegistry();

        if (groupRegistry.isDefaultGroup(group)) {
            return WorldGroupMoveOperation.DEFAULT_GROUP;
        }

        if (Objects.equals(group.getParentId(), parentId)) {
            return WorldGroupMoveOperation.ALREADY_ASSIGNED;
        }

        if (parentId == null) {
            return null;
        }

        if (parentId < 0) {
            return WorldGroupMoveOperation.INVALID_PARENT_ID;
        }

        if (!groupRegistry.isRegistered(parentId)) {
            return WorldGroupMoveOperation.PARENT_NOT_FOUND;
        }

        if ((group.getId() == parentId) || (groupRegistry.isDescendant(parentId, group.getId()))) {
            return WorldGroupMoveOperation.CIRCULAR_HIERARCHY;
        }

        return null;
    }

}