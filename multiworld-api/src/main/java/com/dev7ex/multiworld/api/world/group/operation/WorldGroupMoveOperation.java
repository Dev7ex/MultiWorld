package com.dev7ex.multiworld.api.world.group.operation;

/**
 * @author Dev7ex
 * @since 27.12.2026
 */
public enum WorldGroupMoveOperation {

    NOT_FOUND,
    DEFAULT_GROUP,
    INVALID_PARENT_ID,
    PARENT_NOT_FOUND,
    ALREADY_ASSIGNED,
    CIRCULAR_HIERARCHY,
    CANCELLED,
    CANCELLED_SILENTLY

}