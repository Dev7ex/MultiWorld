package com.dev7ex.multiworld.api.world.group.operation;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
public enum WorldGroupCreateOperation {

    INVALID_ID,
    INVALID_NAME,
    INVALID_CREATOR_NAME,
    INVALID_PARENT_ID,
    ID_ALREADY_EXISTS,
    NAME_ALREADY_EXISTS,
    PARENT_NOT_FOUND,
    CANCELLED,
    CANCELLED_SILENTLY

}