package com.dev7ex.multiworld.api.world.flag;

import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.HashSet;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * Resolves explicit overrides in order: world, group, ancestors.
 * Does not read native world state or cache potentially stale group relationships.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class WorldFlagResolver {

    private final IntFunction<Optional<WorldGroup>> groupLookup;
    private final Supplier<WorldFlags> defaults;

    public WorldFlagResolver(@NotNull final IntFunction<Optional<WorldGroup>> groupLookup) {
        this(groupLookup, () -> WorldFlags.EMPTY);
    }

    public WorldFlagResolver(@NotNull final IntFunction<Optional<WorldGroup>> groupLookup,
                             @NotNull final Supplier<WorldFlags> defaults) {
        this.groupLookup = groupLookup;
        this.defaults = defaults;
    }

    @NotNull
    public <T> Optional<WorldFlagValue<T>> resolve(@NotNull final WorldContext context,
                                                    @NotNull final WorldFlag<T> flag) {
        final Optional<T> override = context.getFlags().find(flag);
        if (override.isPresent()) {
            return override.map(value -> new WorldFlagValue<>(value, WorldFlagValue.Source.OVERRIDE, true));
        }
        return this.resolve(context.getGroupId(), flag);
    }

    @NotNull
    public <T> Optional<WorldFlagValue<T>> resolve(final int groupId, @NotNull final WorldFlag<T> flag) {
        final Set<Integer> visited = new HashSet<>();
        Integer current = groupId;
        while (current != null && visited.add(current)) {
            final WorldGroup group = this.groupLookup.apply(current).orElse(null);
            if (group == null) {
                break;
            }
            final Optional<T> value = group.getFlags().find(flag);
            if (value.isPresent()) {
                final WorldFlagValue.Source source = current == groupId
                        ? WorldFlagValue.Source.GROUP : WorldFlagValue.Source.PARENT_GROUP;
                return value.map(resolved -> new WorldFlagValue<>(resolved, source, true));
            }
            current = group.getParentId();
        }
        return this.defaults.get().find(flag).map(value -> new WorldFlagValue<>(value, WorldFlagValue.Source.CONFIGURATION, true));
    }

}
