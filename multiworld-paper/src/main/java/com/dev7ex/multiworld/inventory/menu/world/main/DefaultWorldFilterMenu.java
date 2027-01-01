package com.dev7ex.multiworld.inventory.menu.world.main;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Configures independent world filters and sorting without modifying the parent until applied.
 *
 * @author Dev7ex
 * @since 29.12.2026
 */
public final class DefaultWorldFilterMenu extends WorldInventoryMenu {

    private static final int ROWS = 6;
    private static final int BACK_SLOT = 45;
    private static final int RESET_SLOT = 49;
    private static final int APPLY_SLOT = 53;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final Consumer<Selection> onApply;
    private final Runnable onCancel;
    private Selection options;
    private boolean completed;

    DefaultWorldFilterMenu(@NotNull final Player player, @NotNull final Component title,
                           @NotNull final Selection options,
                           @NotNull final Consumer<Selection> onApply,
                           @NotNull final Runnable onCancel) {
        super(player, title, DefaultWorldFilterMenu.ROWS);
        this.options = options;
        this.onApply = onApply;
        this.onCancel = onCancel;
        this.onUpdate();
    }

    @Override
    public void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onDrag(@NotNull final InventoryDragEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onOpen(@NotNull final InventoryOpenEvent event) {
        this.onUpdate();
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            this.finish(false);
        }
    }

    @Override
    public void onUpdate() {
        this.populateClickableItems(super.getPlayer());
    }

    public void populateClickableItems(@NotNull final Player player) {
        final ItemStack separator = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();

        for (int slot = 0; slot < DefaultWorldFilterMenu.ROWS * 9; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
            if (slot < 9 || slot >= 45 || slot % 9 == 0 || slot % 9 == 8) {
                super.setSlot(slot, separator.clone());
            }
        }

        // Category headers are informational, and cannot be clicked.
        super.setSlot(9, this.item(Material.REDSTONE_TORCH,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_LOAD_TITLE, null, false));
        super.setSlot(18, this.item(Material.COMPASS,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_ENVIRONMENT_TITLE, null, false));
        super.setSlot(27, this.item(Material.HOPPER,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_SORT_TITLE, null, false));

        this.loadOption(10, Material.CHEST, LoadFilter.ALL);
        this.loadOption(13, Material.LIME_DYE, LoadFilter.LOADED);
        this.loadOption(16, Material.GRAY_DYE, LoadFilter.UNLOADED);

        this.environmentOption(19, Material.COMPASS, EnvironmentFilter.ALL);
        this.environmentOption(21, Material.GRASS_BLOCK, EnvironmentFilter.OVERWORLD);
        this.environmentOption(23, Material.NETHERRACK, EnvironmentFilter.NETHER);
        this.environmentOption(25, Material.END_STONE, EnvironmentFilter.THE_END);

        this.sortOption(28, Material.BOOK, SortOrder.NAME);
        this.sortOption(29, Material.WRITABLE_BOOK, SortOrder.NAME_DESCENDING);
        this.sortOption(30, Material.CLOCK, SortOrder.OLDEST);
        this.sortOption(32, Material.SUNFLOWER, SortOrder.NEWEST);
        this.sortOption(33, Material.REDSTONE_TORCH, SortOrder.LOADED_FIRST);

        if (!this.plugin.getScheduler().isRegionized()) {
            this.sortOption(34, Material.PLAYER_HEAD, SortOrder.PLAYERS);
        } else {
            super.setSlot(34, this.item(Material.GRAY_DYE,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_PLAYERS,
                    WorldLocalizationEntry.INVENTORY_WORLD_FILTER_PLAYERS_UNAVAILABLE_LORE, false));
        }

        super.setSlot(40, this.item(Material.PAPER, WorldLocalizationEntry.INVENTORY_WORLD_FILTER_SUMMARY_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_SUMMARY_LORE, false));

        super.setSlot(DefaultWorldFilterMenu.BACK_SLOT, new InventorySlot(this.item(Material.ARROW,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE, false), event -> this.finish(false)));
        super.registerNavigationSlot(DefaultWorldFilterMenu.BACK_SLOT);
        super.setSlot(DefaultWorldFilterMenu.RESET_SLOT, new InventorySlot(this.item(Material.RED_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_RESET_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_RESET_LORE, false), event ->
                this.select(Selection.defaults())));
        super.setSlot(DefaultWorldFilterMenu.APPLY_SLOT, new InventorySlot(this.item(Material.LIME_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_APPLY_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FILTER_APPLY_LORE, false), event -> this.finish(true)));
    }

    private void loadOption(final int slot, @NotNull final Material material,
                            @NotNull final LoadFilter value) {
        this.option(slot, material, value.getLabel(), this.options.loadFilter() == value,
                () -> this.select(new Selection(value, this.options.environmentFilter(), this.options.sortOrder())));
    }

    private void environmentOption(final int slot, @NotNull final Material material,
                                   @NotNull final EnvironmentFilter value) {
        this.option(slot, material, value.getLabel(), this.options.environmentFilter() == value,
                () -> this.select(new Selection(this.options.loadFilter(), value, this.options.sortOrder())));
    }

    private void sortOption(final int slot, @NotNull final Material material,
                            @NotNull final SortOrder value) {
        this.option(slot, material, value.getLabel(), this.options.sortOrder() == value,
                () -> this.select(new Selection(this.options.loadFilter(), this.options.environmentFilter(), value)));
    }

    private void option(final int slot, @NotNull final Material material, @NotNull final WorldLocalizationEntry label,
                        final boolean selected, @NotNull final Runnable action) {
        super.setSlot(slot, new InventorySlot(this.item(material, label,
                selected ? WorldLocalizationEntry.INVENTORY_WORLD_FILTER_SELECTED_LORE
                        : WorldLocalizationEntry.INVENTORY_WORLD_FILTER_SELECT_LORE, selected), event -> action.run()));
    }

    private void select(@NotNull final Selection next) {
        if (this.completed || this.options.equals(next)) {
            return;
        }
        this.options = next;
        this.onUpdate();
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }

    @NotNull
    private ItemStack item(@NotNull final Material material, @NotNull final WorldLocalizationEntry name,
                           final WorldLocalizationEntry lore, final boolean selected) {
        final Player player = super.getPlayer();
        final Map<String, Component> placeholders = Map.of(
                "%load_filter%", this.localizationManager.resolveComponent(player, this.options.loadFilter().getLabel()),
                "%environment_filter%", this.localizationManager.resolveComponent(player, this.options.environmentFilter().getLabel()),
                "%sort%", this.localizationManager.resolveComponent(player, this.options.sortOrder().getLabel())
        );

        return new ItemStackBuilder(material).editMeta(ItemMeta.class, meta -> {
            meta.displayName(this.localizationManager.resolveComponent(player, name)
                    .decoration(TextDecoration.ITALIC, false));
            if (lore != null) {
                meta.lore(this.localizationManager.resolveItemLore(player, lore).stream().map(line -> {
                    Component resolved = line;
                    for (final Map.Entry<String, Component> entry : placeholders.entrySet()) {
                        resolved = resolved.replaceText(builder -> builder.matchLiteral(entry.getKey())
                                .replacement(entry.getValue()));
                    }
                    return resolved.decoration(TextDecoration.ITALIC, false);
                }).toList());
            }
            meta.setEnchantmentGlintOverride(selected);
        }).build();
    }

    private void finish(final boolean apply) {
        if (this.completed) {
            return;
        }
        this.completed = true;
        final Player player = super.getPlayer();

        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (!player.isOnline()) {
                return;
            }
            final InventoryType type = player.getOpenInventory().getTopInventory().getType();
            if (player.getOpenInventory().getTopInventory() != this.getInventory()
                    && type != InventoryType.CRAFTING && type != InventoryType.CREATIVE) {
                return;
            }
            if (apply) {
                this.onApply.accept(this.options);
            } else {
                this.onCancel.run();
            }
        });
    }

    /**
     * Filter selection local to the two cooperating inventory menus.
     */
    record Selection(LoadFilter loadFilter, EnvironmentFilter environmentFilter, SortOrder sortOrder) {

        static Selection defaults() {
            return new Selection(LoadFilter.ALL, EnvironmentFilter.ALL, SortOrder.NAME);
        }

        boolean matches(final boolean loaded, @NotNull final WorldEnvironment environment) {
            return this.loadFilter.matches(loaded) && this.environmentFilter.matches(environment);
        }

        boolean hasFilters() {
            return this.loadFilter != LoadFilter.ALL || this.environmentFilter != EnvironmentFilter.ALL;
        }

    }

    enum LoadFilter {

        ALL(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_ALL),
        LOADED(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_LOADED),
        UNLOADED(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_UNLOADED);

        private final WorldLocalizationEntry label;

        LoadFilter(@NotNull final WorldLocalizationEntry label) {
            this.label = label;
        }

        @NotNull
        WorldLocalizationEntry getLabel() {
            return this.label;
        }

        boolean matches(final boolean loaded) {
            return this == LoadFilter.ALL || (this == LoadFilter.LOADED) == loaded;
        }

    }

    enum EnvironmentFilter {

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
        WorldLocalizationEntry getLabel() {
            return this.label;
        }

        boolean matches(@NotNull final WorldEnvironment value) {
            return this == EnvironmentFilter.ALL || this.environment == value;
        }

    }

    enum SortOrder {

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
        WorldLocalizationEntry getLabel() {
            return this.label;
        }

    }

}
