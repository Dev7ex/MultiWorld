package com.dev7ex.multiworld.inventory.menu.world.main;

import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Objects;

/**
 * Immutable view configuration retained when navigating the world menus.
 *
 * @author Dev7ex
 * @since 29.12.2026
 */
public record WorldMenuViewOptions(
        @NotNull String query,
        @NotNull LoadFilter loadFilter,
        @NotNull EnvironmentFilter environmentFilter,
        @NotNull SortOrder sortOrder
) {

    public WorldMenuViewOptions {
        query = Objects.requireNonNull(query, "query").trim();
        Objects.requireNonNull(loadFilter, "loadFilter");
        Objects.requireNonNull(environmentFilter, "environmentFilter");
        Objects.requireNonNull(sortOrder, "sortOrder");
    }

    @NotNull
    public static WorldMenuViewOptions defaults() {
        return new WorldMenuViewOptions("", LoadFilter.ALL, EnvironmentFilter.ALL, SortOrder.NAME);
    }

    @NotNull
    public WorldMenuViewOptions withQuery(@NotNull final String value) {
        return new WorldMenuViewOptions(value, this.loadFilter, this.environmentFilter, this.sortOrder);
    }

    @NotNull
    public WorldMenuViewOptions withLoadFilter(@NotNull final LoadFilter value) {
        return new WorldMenuViewOptions(this.query, value, this.environmentFilter, this.sortOrder);
    }

    @NotNull
    public WorldMenuViewOptions withEnvironmentFilter(@NotNull final EnvironmentFilter value) {
        return new WorldMenuViewOptions(this.query, this.loadFilter, value, this.sortOrder);
    }

    @NotNull
    public WorldMenuViewOptions withSortOrder(@NotNull final SortOrder value) {
        return new WorldMenuViewOptions(this.query, this.loadFilter, this.environmentFilter, value);
    }

    public boolean hasFilters() {
        return !this.query.isEmpty() || this.loadFilter != LoadFilter.ALL
                || this.environmentFilter != EnvironmentFilter.ALL;
    }

    public boolean matches(@NotNull final String name, @NotNull final String displayName,
                           final boolean loaded, @NotNull final WorldEnvironment environment) {
        final String normalized = this.query.toLowerCase(Locale.ROOT);
        return (name.toLowerCase(Locale.ROOT).contains(normalized)
                || displayName.toLowerCase(Locale.ROOT).contains(normalized))
                && this.loadFilter.matches(loaded)
                && this.environmentFilter.matches(environment);
    }

    public enum LoadFilter {

        ALL(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_ALL),
        LOADED(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_LOADED),
        UNLOADED(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_UNLOADED);

        private final WorldLocalizationEntry label;

        LoadFilter(@NotNull final WorldLocalizationEntry label) {
            this.label = label;
        }

        @NotNull
        public WorldLocalizationEntry getLabel() {
            return this.label;
        }

        public boolean matches(final boolean loaded) {
            return this == LoadFilter.ALL || (this == LoadFilter.LOADED) == loaded;
        }

    }

    public enum EnvironmentFilter {

        ALL(WorldLocalizationEntry.INVENTORY_WORLD_FILTER_ALL_ENVIRONMENTS, null),
        OVERWORLD(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_OVERWORLD, WorldEnvironment.NORMAL),
        NETHER(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_NETHER, WorldEnvironment.NETHER),
        THE_END(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_THE_END, WorldEnvironment.THE_END);

        private final WorldLocalizationEntry label;
        private final WorldEnvironment environment;

        EnvironmentFilter(@NotNull final WorldLocalizationEntry label, final WorldEnvironment environment) {
            this.label = label;
            this.environment = environment;
        }

        @NotNull
        public WorldLocalizationEntry getLabel() {
            return this.label;
        }

        public boolean matches(@NotNull final WorldEnvironment value) {
            return this == EnvironmentFilter.ALL || this.environment == value;
        }

    }

    public enum SortOrder {

        NAME(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_NAME),
        NAME_DESCENDING(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_NAME_DESCENDING),
        OLDEST(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_OLDEST),
        NEWEST(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_NEWEST),
        LOADED_FIRST(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_LOADED_FIRST),
        PLAYERS(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_PLAYERS);

        private final WorldLocalizationEntry label;

        SortOrder(@NotNull final WorldLocalizationEntry label) {
            this.label = label;
        }

        @NotNull
        public WorldLocalizationEntry getLabel() {
            return this.label;
        }

    }

}
