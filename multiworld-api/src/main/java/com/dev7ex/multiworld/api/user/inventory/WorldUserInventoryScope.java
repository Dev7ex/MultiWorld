package com.dev7ex.multiworld.api.user.inventory;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Identifies a global, world or world-group inventory slot.
 * Group registration timestamps prevent reuse of an old group's inventory.
 *
 * @author Dev7ex
 * @since 26.12.2026
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@EqualsAndHashCode
public final class WorldUserInventoryScope {

    private static final String GLOBAL_ID = "global";
    private static final String GROUP_PREFIX = "group/";

    public static final WorldUserInventoryScope GLOBAL = new WorldUserInventoryScope(null, null, 0L);

    @Getter(AccessLevel.PUBLIC)
    @Nullable
    private final NamespacedKey worldKey;

    @Getter(AccessLevel.PUBLIC)
    @Nullable
    private final Integer groupId;

    private final long groupRegistrationTimestamp;

    @NotNull
    public static WorldUserInventoryScope of(@NotNull final NamespacedKey worldKey) {
        return new WorldUserInventoryScope(java.util.Objects.requireNonNull(worldKey), null, 0L);
    }

    @NotNull
    public static WorldUserInventoryScope ofGroup(final int groupId, final long registrationTimestamp) {
        if (groupId < 0 || registrationTimestamp < 0) {
            throw new IllegalArgumentException("Invalid group inventory scope");
        }
        return new WorldUserInventoryScope(null, groupId, registrationTimestamp);
    }

    @Nullable
    public static WorldUserInventoryScope fromString(@NotNull final String id) {
        if (id.equals(GLOBAL_ID)) {
            return GLOBAL;
        }
        if (id.startsWith(GROUP_PREFIX) && !id.contains(":")) {
            final String[] parts = id.split("/", -1);
            if (parts.length != 3) {
                return null;
            }
            try {
                return ofGroup(Integer.parseInt(parts[1]), Long.parseLong(parts[2]));
            } catch (final IllegalArgumentException exception) {
                return null;
            }
        }
        final NamespacedKey worldKey = NamespacedKey.fromString(id);
        return (worldKey == null) ? null : of(worldKey);
    }

    public boolean isGlobal() {
        return this.worldKey == null && this.groupId == null;
    }

    @NotNull
    public String asString() {
        if (this.groupId != null) {
            return GROUP_PREFIX + this.groupId + "/" + this.groupRegistrationTimestamp;
        }
        return this.worldKey == null ? GLOBAL_ID : this.worldKey.asString();
    }

    @Override
    public String toString() {
        return this.asString();
    }

}
