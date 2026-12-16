package com.dev7ex.multiworld.api.world.group.operation;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
public interface WorldGroupCreateOperation {

    enum Failure {

        INVALID_ID,
        INVALID_NAME,
        INVALID_CREATOR_NAME,
        ID_ALREADY_EXISTS,
        NAME_ALREADY_EXISTS,
        CANCELLED,
        CANCELLED_SILENTLY

    }

}