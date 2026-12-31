package com.dev7ex.multiworld.api.world.flag;

import com.dev7ex.multiworld.api.module.WorldModule;
import java.util.List;
import java.util.Optional;

public interface WorldFlagRegistry extends WorldModule {
    default List<WorldFlag> getFlags() {
        return List.of(WorldFlag.values());
    }

    default Optional<WorldFlag> find(final String key) {
        return WorldFlag.find(key);
    }
}
