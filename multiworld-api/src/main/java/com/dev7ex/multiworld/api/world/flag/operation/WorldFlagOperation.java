package com.dev7ex.multiworld.api.world.flag.operation;

/** Expected failures when modifying a world flag. */
public enum WorldFlagOperation {

    WORLD_NOT_FOUND,
    FLAG_NOT_REGISTERED,
    WORLD_BUSY,
    INVALID_VALUE,
    UNSUPPORTED,
    STORAGE_FAILURE,
    GROUP_NOT_FOUND,
    CANCELLED,
    APPLY_FAILURE
}
