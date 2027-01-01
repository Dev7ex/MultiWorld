package com.dev7ex.multiworld.api.world.flag;

import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.operation.WorldFlagOperation;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Central access to stored and live world flags.
 * All reads of native world state and mutations must run on the global thread.
 */
public interface WorldFlagManager {

    /** Resolves configured values without accessing native world state; safe for region events. */
    @NotNull
    <T> Optional<WorldFlagValue<T>> resolveConfigured(@NotNull final WorldContext context, @NotNull final WorldFlag<T> flag);

    @NotNull
    <T> WorldFlagValue<T> getValue(@NotNull final WorldContext context, @NotNull final WorldFlag<T> flag);

    @NotNull
    <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> set(@NotNull final WorldContext context,
                                                                   @NotNull final WorldFlag<T> flag, @NotNull final T value);

    @NotNull
    default <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> setFromString(
            @NotNull final WorldContext context, @NotNull final WorldFlag<T> flag, @NotNull final String input) {
        final T value;
        try {
            value = flag.deserialize(input);
        } catch (final IllegalArgumentException exception) {
            return OperationResult.failure(WorldFlagOperation.INVALID_VALUE);
        }
        return this.set(context, flag, value);
    }

    /** Removes the override. Inherited values are reapplied; otherwise native world properties keep their current value. */
    @NotNull
    <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> reset(@NotNull final WorldContext context,
                                                                     @NotNull final WorldFlag<T> flag);

    @NotNull
    <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> setGroupFlag(final int groupId,
            @NotNull final WorldFlag<T> flag, @NotNull final T value);

    @NotNull
    <T> OperationResult<WorldFlagValue<T>, WorldFlagOperation> resetGroupFlag(final int groupId,
            @NotNull final WorldFlag<T> flag);

    @NotNull
    <T> WorldFlagValue<T> getGroupValue(final int groupId, @NotNull final WorldFlag<T> flag);

    /** Reapply configured flags to loaded worlds after hierarchy changes. */
    void refreshGroups();

    /** Validates every value before applying a single merged override snapshot. */
    @NotNull
    OperationResult<WorldFlags, WorldFlagOperation> modify(@NotNull final WorldContext context, @NotNull final WorldFlags overrides);

    @NotNull
    List<String> getProfileNames();

    /** Reload the JSON profiles; the old snapshot survives a failed read. */
    void reloadProfiles();

    @NotNull
    Optional<WorldFlagProfile> findProfile(@NotNull final String name);

    /** Applies supported stored runtime overrides to a loaded world. */
    void applyStored(@NotNull final WorldContext context, @NotNull final World world);
}
