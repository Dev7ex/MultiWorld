package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Inspects JSON template values without accessing native world state.
 * Unknown keys remain visible and are never silently discarded.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class WorldFlagProfilePreview {

    private final MultiWorldApi api;

    public WorldFlagProfilePreview(@NotNull final MultiWorldApi api) {
        this.api = api;
    }

    @NotNull
    public List<Entry> read(@NotNull final WorldFlagProfile profile) {
        return profile.flags().values().entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                .map(entry -> this.read(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Entry read(final NamespacedKey key, final String raw) {
        final WorldFlag<?> flag = this.api.getFlagRegistry().find(key).orElse(null);
        if (flag == null) {
            return new Entry(key, null, raw, Status.UNKNOWN);
        }
        final Object value;
        try {
            value = flag.deserialize(raw);
        } catch (final IllegalArgumentException | ClassCastException exception) {
            return new Entry(key, flag, raw, Status.INVALID);
        }
        final boolean supported = !this.api.getScheduler().isRegionized()
                || flag.getRuntime().map(RuntimeWorldFlag::supportsRegionized).orElse(true);
        return new Entry(key, flag, value, supported ? Status.AVAILABLE : Status.UNSUPPORTED);
    }

    public enum Status {
        AVAILABLE,
        UNKNOWN,
        INVALID,
        UNSUPPORTED
    }

    public record Entry(@NotNull NamespacedKey key, @Nullable WorldFlag<?> flag, @NotNull Object value, @NotNull Status status) {

        public boolean isAvailable() {
            return this.status == Status.AVAILABLE;
        }
    }
}
