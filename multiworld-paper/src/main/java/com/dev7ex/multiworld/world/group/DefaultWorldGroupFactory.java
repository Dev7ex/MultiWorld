package com.dev7ex.multiworld.world.group;

import com.dev7ex.multiworld.api.world.group.WorldGroupBuilder;
import com.dev7ex.multiworld.api.world.group.WorldGroupFactory;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 16.10.2025
 */
public class DefaultWorldGroupFactory implements WorldGroupFactory {

    @Override
    public @NotNull WorldGroupBuilder builder() {
        return new DefaultWorldGroupBuilder();
    }

}