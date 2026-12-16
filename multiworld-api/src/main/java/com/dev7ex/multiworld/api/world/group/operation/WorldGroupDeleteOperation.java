package com.dev7ex.multiworld.api.world.group.operation;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
public interface WorldGroupDeleteOperation {

    enum Failure {

        NOT_FOUND,
        NOT_EMPTY,
        CANCELLED,
        CANCELLED_SILENTLY;
    }

}