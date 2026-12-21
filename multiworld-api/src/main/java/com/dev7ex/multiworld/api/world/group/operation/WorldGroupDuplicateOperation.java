package com.dev7ex.multiworld.api.world.group.operation;

/**
 * @author Dev7ex
 * @since 19.12.2026
 */
public interface WorldGroupDuplicateOperation {

    enum Failure {

        NOT_FOUND,
        INVALID_ID,
        INVALID_NAME,
        INVALID_CREATOR_NAME,
        ID_ALREADY_EXISTS,
        NAME_ALREADY_EXISTS,
        CANCELLED,
        CANCELLED_SILENTLY,
        PERSISTENCE_FAILED;

    }

}