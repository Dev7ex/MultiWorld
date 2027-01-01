package com.dev7ex.multiworld.world.group;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.world.group.WorldGroupCreateEvent;
import com.dev7ex.multiworld.api.event.world.group.WorldGroupDeleteEvent;
import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.group.*;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupDeleteOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupModifyOperation;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupMoveOperation;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 22.11.2026
 */
public class DefaultWorldGroupManager implements WorldGroupManager {

    private final MultiWorldApi multiWorldApi;

    public DefaultWorldGroupManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    // Group lifecycle operations
    @Override
    @NotNull
    public OperationResult<WorldGroup, WorldGroupCreateOperation> create(final int groupId,
                                                                         @Nullable final Integer parentId,
                                                                         @NotNull final String groupName,
                                                                         @NotNull final String creatorName) {
        this.checkThread();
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
        this.checkThread();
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
        this.checkThread();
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
    public OperationResult<WorldGroup, WorldGroupModifyOperation> modify(
            final int groupId,
            @NotNull final Map<WorldGroupProperty, ?> properties) {
        this.checkThread();

        final Optional<WorldGroup> optionalGroup = this.multiWorldApi.getGroupRegistry().find(groupId);

        if (optionalGroup.isEmpty()) {
            return OperationResult.failure(WorldGroupModifyOperation.NOT_FOUND);
        }

        final WorldGroup worldGroup = optionalGroup.get();
        final WorldGroupModifyOperation validation = this.validateModify(worldGroup, properties);

        if (validation != null) {
            return OperationResult.failure(validation);
        }

        final WorldGroupBuilder builder = this.multiWorldApi.getGroupFactory().builder(worldGroup);

        properties.forEach((property, value) -> {
            switch (property) {
                case NAME -> builder.name((String) value);
                case DISPLAY_NAME -> builder.displayName((String) value);
                case COLOR -> builder.color((TextColor) value);
                case ICON -> builder.icon((Material) value);
                case PARENT_ID -> builder.parentId((Integer) value);
                default -> throw new IllegalArgumentException("Unsupported property: " + property);
            }
        });

        final WorldGroup modifiedGroup = builder.build();

        try {
            this.multiWorldApi.getGroupRepository().update(modifiedGroup).join();

        } catch (final RuntimeException exception) {
            this.multiWorldApi.getLogger().log(Level.SEVERE,
                    "Failed to modify world group " + groupId, exception);

            return OperationResult.failure(WorldGroupModifyOperation.STORAGE_FAILURE);
        }

        worldGroup.setName(modifiedGroup.getName());
        worldGroup.setDisplayName(modifiedGroup.getDisplayName());
        worldGroup.setColor(modifiedGroup.getColor());
        worldGroup.setIcon(modifiedGroup.getIcon());
        worldGroup.setParentId(modifiedGroup.getParentId());
        this.multiWorldApi.getFlagManager().refreshGroups();

        return OperationResult.success(worldGroup);
    }

    @Override
    @NotNull
    public OperationResult<WorldGroup, WorldGroupMoveOperation> move(final int groupId, @Nullable final Integer parentId) {
        this.checkThread();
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
        this.multiWorldApi.getFlagManager().refreshGroups();

        return OperationResult.success(worldGroup);
    }

    private void checkThread() {
        if (!this.multiWorldApi.getScheduler().isGlobalThread()) {
            throw new IllegalStateException("World group operations require the global server thread");
        }
    }

    // Group lifecycle validation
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

    // Property and hierarchy validation
    @Nullable
    private WorldGroupModifyOperation validateModify(
            @NotNull final WorldGroup group,
            @NotNull final Map<WorldGroupProperty, ?> properties) {

        if (properties.isEmpty()) {
            return WorldGroupModifyOperation.INVALID_PROPERTY;
        }

        for (final Map.Entry<WorldGroupProperty, ?> entry : properties.entrySet()) {
            final WorldGroupProperty property = entry.getKey();
            final Object value = entry.getValue();

            if (property == null) {
                return WorldGroupModifyOperation.INVALID_PROPERTY;
            }

            if (!property.isValidType(value)) {
                return WorldGroupModifyOperation.INVALID_VALUE;
            }

            final WorldGroupModifyOperation validation = switch (property) {
                case NAME -> this.validateName(group, (String) value);

                case DISPLAY_NAME -> ((String) value).isBlank()
                        ? WorldGroupModifyOperation.INVALID_VALUE
                        : null;

                case COLOR -> null;

                case ICON -> {
                    final Material material = (Material) value;

                    yield (material.isAir() || !material.isItem())
                            ? WorldGroupModifyOperation.INVALID_VALUE
                            : null;
                }

                case PARENT_ID -> this.validateModifiedParent(group, (Integer) value);

                default -> WorldGroupModifyOperation.INVALID_PROPERTY;
            };

            if (validation != null) {
                return validation;
            }
        }

        return null;
    }

    @Nullable
    private WorldGroupModifyOperation validateName(
            @NotNull final WorldGroup group,
            @NotNull final String name) {

        if (name.isBlank()) {
            return WorldGroupModifyOperation.INVALID_VALUE;
        }

        return this.multiWorldApi.getGroupRegistry().find(name)
                .filter(existingGroup -> existingGroup.getId() != group.getId())
                .map(existingGroup -> WorldGroupModifyOperation.NAME_ALREADY_EXISTS)
                .orElse(null);
    }

    @Nullable
    private WorldGroupModifyOperation validateModifiedParent(@NotNull final WorldGroup group,
                                                             @Nullable final Integer parentId) {
        if (Objects.equals(group.getParentId(), parentId)) {
            return null;
        }

        final WorldGroupMoveOperation validation = this.validateMove(group, parentId);

        if (validation == null) {
            return null;
        }

        return switch (validation) {
            case NOT_FOUND -> WorldGroupModifyOperation.NOT_FOUND;
            case DEFAULT_GROUP -> WorldGroupModifyOperation.DEFAULT_GROUP;
            case PARENT_NOT_FOUND -> WorldGroupModifyOperation.PARENT_NOT_FOUND;
            case CIRCULAR_HIERARCHY -> WorldGroupModifyOperation.CIRCULAR_HIERARCHY;
            case INVALID_PARENT_ID -> WorldGroupModifyOperation.INVALID_VALUE;
            case ALREADY_ASSIGNED -> null;
            case CANCELLED -> WorldGroupModifyOperation.CANCELLED;
            case CANCELLED_SILENTLY -> WorldGroupModifyOperation.CANCELLED_SILENTLY;
        };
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
