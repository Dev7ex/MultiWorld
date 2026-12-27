package com.dev7ex.multiworld.api.world.group.operation;

/**
 * @author Dev7ex
 * @since 28.12.2026
 */
public enum WorldGroupModifyOperation {

    NOT_FOUND,
    INVALID_PROPERTY,
    INVALID_VALUE,
    NAME_ALREADY_EXISTS,
    DEFAULT_GROUP,
    PARENT_NOT_FOUND,
    CIRCULAR_HIERARCHY,
    STORAGE_FAILURE,
    CANCELLED,
    CANCELLED_SILENTLY

}