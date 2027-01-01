package com.dev7ex.multiworld.api.world.flag;

import java.util.Objects;

/** A typed value with its provenance and platform support. */
public record WorldFlagValue<T>(T value, Source source, boolean supported) {

    public WorldFlagValue {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(source, "source");
    }

    public enum Source {
        OVERRIDE, GROUP, PARENT_GROUP, CONFIGURATION, WORLD, DEFAULT
    }
}
