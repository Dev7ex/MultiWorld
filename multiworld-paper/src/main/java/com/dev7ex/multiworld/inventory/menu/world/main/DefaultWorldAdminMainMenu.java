package com.dev7ex.multiworld.inventory.menu.world.main;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.main.WorldAdminMainMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import com.dev7ex.multiworld.api.world.WorldType;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldCreateMenu;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldImportMenu;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldSettingsMenu;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Supplier;

/**
 * Paged world administration with independent filters, search and sorting.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldAdminMainMenu extends WorldInventoryMenu implements WorldAdminMainMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;
    private static final int NAVIGATION_ROW_START = 45;

    private static final int CLOSE_MENU_SLOT = 45;
    private static final int CREATE_WORLD_SLOT = 47;
    private static final int PREVIOUS_PAGE_SLOT = 48;
    private static final int OVERVIEW_SLOT = 49;
    private static final int NEXT_PAGE_SLOT = 50;
    private static final int IMPORT_WORLD_SLOT = 51;
    private static final int FILTER_SLOT = 53;
    private static final int EMPTY_SLOT = 13;

    private static final String PLACEHOLDER_CURRENT_PAGE = "%current_page%";
    private static final String PLACEHOLDER_MAXIMAL_PAGES = "%maximal_pages%";
    private static final String PLACEHOLDER_WORLD_DISPLAY_NAME = "%world_colored_display_name%";

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();

    private final Component titleTemplate;
    private final String query;
    private final DefaultWorldFilterMenu.Selection filters;
    @Nullable
    private WorldContext expandedWorld;
    private final int page;

    public DefaultWorldAdminMainMenu(@NotNull final Player player, @NotNull final Component title, final int page) {
        this(player, title, page, "", DefaultWorldFilterMenu.Selection.defaults());
    }

    private DefaultWorldAdminMainMenu(@NotNull final Player player, @NotNull final Component title,
                                      final int page, @NotNull final String query,
                                      @NotNull final DefaultWorldFilterMenu.Selection filters) {
        this(player, title, page, query, filters, DefaultWorldAdminMainMenu.snapshot(query, filters));
    }

    private DefaultWorldAdminMainMenu(@NotNull final Player player, @NotNull final Component title,
                                      final int page, @NotNull final String query,
                                      @NotNull final DefaultWorldFilterMenu.Selection filters,
                                      @NotNull final Snapshot snapshot) {
        super(player, title.replaceText(builder -> builder.matchLiteral(DefaultWorldAdminMainMenu.PLACEHOLDER_CURRENT_PAGE)
                .replacement(String.valueOf(DefaultWorldAdminMainMenu.clampPage(page, snapshot)))), DefaultWorldAdminMainMenu.ROWS);
        this.titleTemplate = title;
        this.query = query.trim();
        this.filters = filters;
        this.page = DefaultWorldAdminMainMenu.clampPage(page, snapshot);

        this.render(player, snapshot);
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
    public void onClose(@NotNull final InventoryCloseEvent event) {
        if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_CLOSE).build());
        }
    }

    @Override
    public void onOpen(@NotNull final InventoryOpenEvent event) {
        this.onUpdate();
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_OPEN).build());
    }

    @Override
    public void onUpdate() {
        final Player player = super.getPlayer();
        final Snapshot snapshot = DefaultWorldAdminMainMenu.snapshot(this.query, this.filters);

        if (this.page > snapshot.maximalPages()) {
            this.reopen(player, snapshot.maximalPages(), this.query, this.filters);
            return;
        }

        this.render(player, snapshot);
    }

    private void render(@NotNull final Player player, @NotNull final Snapshot snapshot) {
        this.populateWorlds(player, snapshot);
        this.populateNavigationBar(player, snapshot);
    }

    @Override
    public void populateNavigationBar(@NotNull final Player player) {
        this.populateNavigationBar(player, DefaultWorldAdminMainMenu.snapshot(this.query, this.filters));
    }

    private void populateNavigationBar(@NotNull final Player player, @NotNull final Snapshot snapshot) {
        final ItemStack separator = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();

        for (int slot = DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE; slot < DefaultWorldAdminMainMenu.NAVIGATION_ROW_START; slot++) {
            super.setSlot(slot, separator.clone());
        }
        for (int slot = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START; slot < DefaultWorldAdminMainMenu.ROWS * 9; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        this.action(DefaultWorldAdminMainMenu.CLOSE_MENU_SLOT, Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_NAME, WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_LORE,
                Map.of(), () -> this.schedule(player, null, player::closeInventory));
        super.registerNavigationSlot(DefaultWorldAdminMainMenu.CLOSE_MENU_SLOT);

        this.populateFilter(player);
        this.populatePageButton(player, snapshot, true);
        this.populatePageButton(player, snapshot, false);

        this.populateOverview(player, snapshot);

        if (MultiWorldPermission.COMMAND_WORLD_CREATE.isGrantedTo(player)) {
            this.action(DefaultWorldAdminMainMenu.CREATE_WORLD_SLOT, Material.CRAFTING_TABLE,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_LORE, Map.of(),
                    () -> this.openMenu(player, MultiWorldPermission.COMMAND_WORLD_CREATE,
                            () -> new DefaultWorldCreateMenu(player,
                                    this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_CREATE_TITLE), this)));
        }

        if (MultiWorldPermission.COMMAND_WORLD_IMPORT.isGrantedTo(player)) {
            this.action(DefaultWorldAdminMainMenu.IMPORT_WORLD_SLOT, Material.CHEST_MINECART,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_LORE, Map.of(),
                    () -> this.openMenu(player, MultiWorldPermission.COMMAND_WORLD_IMPORT,
                            () -> new DefaultWorldImportMenu(player,
                                    this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_TITLE), this, 1)));
        }
    }

    private void populateOverview(@NotNull final Player player, @NotNull final Snapshot snapshot) {
        final ItemStack item = this.createItem(player, Material.PAPER,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_OVERVIEW_LORE,
                Map.of(DefaultWorldAdminMainMenu.PLACEHOLDER_CURRENT_PAGE, Component.text(this.page),
                        DefaultWorldAdminMainMenu.PLACEHOLDER_MAXIMAL_PAGES, Component.text(snapshot.maximalPages()),
                        "%result_count%", Component.text(snapshot.rows().size()),
                        "%world_count%", Component.text(snapshot.total()),
                        "%loaded_count%", Component.text(snapshot.loaded()),
                        "%search_query%", this.query.isEmpty()
                                ? this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SEARCH_ALL)
                                : Component.text(this.query)));

        super.setSlot(DefaultWorldAdminMainMenu.OVERVIEW_SLOT, new InventorySlot(item, event -> {
            switch (event.getClick()) {
                case LEFT -> this.schedule(player, null, () -> {
                    this.onUpdate();
                    this.playClick(player);
                });
                case RIGHT -> this.openMenu(player, null, () -> new DefaultWorldSearchMenu(player,
                        this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_SEARCH_TITLE),
                        this.query,
                        query -> this.openFromChild(player, 1, query, this.filters),
                        () -> this.openFromChild(player, this.page, this.query, this.filters)));
                case SHIFT_RIGHT -> this.reopen(player, 1, "", this.filters);
                default -> {
                }
            }
        }));
    }

    private void populateFilter(@NotNull final Player player) {
        final ItemStack item = this.createItem(player, Material.HOPPER,
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_FILTER_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_FILTER_LORE,
                Map.of("%load_filter%", this.text(player, this.filters.loadFilter().getLabel()),
                        "%environment_filter%", this.text(player, this.filters.environmentFilter().getLabel()),
                        "%sort%", this.text(player, this.filters.sortOrder().getLabel())));

        super.setSlot(DefaultWorldAdminMainMenu.FILTER_SLOT, new InventorySlot(item, event -> {
            if (event.isRightClick()) {
                this.reopen(player, 1, this.query, DefaultWorldFilterMenu.Selection.defaults());
            } else if (event.isLeftClick()) {
                this.openMenu(player, null, () -> new DefaultWorldFilterMenu(player,
                        this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_FILTER_TITLE), this.filters,
                        filters -> this.openFromChild(player, 1, this.query, filters),
                        () -> this.openFromChild(player, this.page, this.query, this.filters)));
            }
        }));
    }

    private void populatePageButton(@NotNull final Player player, @NotNull final Snapshot snapshot,
                                    final boolean previous) {
        final int slot = previous ? DefaultWorldAdminMainMenu.PREVIOUS_PAGE_SLOT : DefaultWorldAdminMainMenu.NEXT_PAGE_SLOT;
        final boolean available = previous ? this.page > 1 : this.page < snapshot.maximalPages();

        if (!available) {
            super.setSlot(slot, this.createItem(player, Material.ARROW,
                    previous ? WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME
                            : WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_NAME,
                    previous ? WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE
                            : WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_LORE, Map.of()));
            return;
        }

        final ItemStack item = this.createItem(player, Material.ARROW,
                previous ? WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME
                        : WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME,
                previous ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_PREVIOUS_LORE
                        : WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_NEXT_LORE, Map.of());

        super.setSlot(slot, new InventorySlot(item, event -> {
            if (!event.isLeftClick() && !event.isRightClick()) {
                return;
            }
            final int target = event.isShiftClick()
                    ? (previous ? 1 : snapshot.maximalPages())
                    : (previous ? this.page - 1 : this.page + 1);
            this.reopen(player, target, this.query, this.filters);
        }));
    }

    @Override
    public void populateWorlds(@NotNull final Player player) {
        this.populateWorlds(player, DefaultWorldAdminMainMenu.snapshot(this.query, this.filters));
    }

    private void populateWorlds(@NotNull final Player player, @NotNull final Snapshot snapshot) {
        for (int slot = 0; slot < DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        if (snapshot.rows().isEmpty()) {
            final boolean filtered = !this.query.isEmpty() || this.filters.hasFilters();
            final ItemStack item = this.createItem(player, Material.BARRIER,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_EMPTY_NAME,
                    filtered ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_EMPTY_FILTERED_LORE
                            : WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_EMPTY_LORE, Map.of());
            if (filtered) {
                super.setSlot(DefaultWorldAdminMainMenu.EMPTY_SLOT, new InventorySlot(item, event ->
                        this.reopen(player, 1, "", DefaultWorldFilterMenu.Selection.defaults())));
            } else {
                super.setSlot(DefaultWorldAdminMainMenu.EMPTY_SLOT, item);
            }
            return;
        }

        final int start = (DefaultWorldAdminMainMenu.clampPage(this.page, snapshot) - 1) * DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE;
        final int end = Math.min(start + DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE, snapshot.rows().size());

        for (int index = start; index < end; index++) {
            final WorldRow row = snapshot.rows().get(index);
            super.setSlot(index - start, new InventorySlot(this.worldItem(player, row),
                    event -> this.handleWorldClick(player, row.world(), event)));
        }
    }

    @NotNull
    private ItemStack worldItem(@NotNull final Player player, @NotNull final WorldRow row) {
        final WorldContext world = row.world();
        final boolean expanded = this.expandedWorld == world
                && MultiWorldPermission.COMMAND_WORLD_INFO.isGrantedTo(player);
        final Map<String, Component> placeholders = new HashMap<>();

        placeholders.put("%world_name%", Component.text(row.name()));
        placeholders.put(DefaultWorldAdminMainMenu.PLACEHOLDER_WORLD_DISPLAY_NAME, world.getColoredDisplayName());
        placeholders.put("%creator_name%", Component.text(world.getCreatorName()));
        placeholders.put("%loaded%", this.text(player, row.loaded()
                ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_STATUS_LOADED
                : WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_STATUS_UNLOADED));
        placeholders.put("%world_environment%", this.environmentName(player, row.environment()));
        placeholders.put("%world_type%", this.typeName(player, world.getType()));
        final String generator = world.getGeneratorName();
        placeholders.put("%generator%", generator == null || generator.isBlank()
                ? this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_GENERATOR_DEFAULT)
                : Component.text(generator));
        placeholders.put("%world_player_count%", row.players() < 0
                ? Component.text("-", NamedTextColor.DARK_GRAY) : Component.text(row.players()));
        placeholders.put("%registration_timestamp%", Component.text(this.registrationDate(player, row.registered(), expanded)));
        placeholders.put("%details_action%", this.text(player, expanded
                ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_DETAILS_HIDE
                : WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_DETAILS_SHOW));
        placeholders.put("%load_action%", this.text(player, row.loaded()
                ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ACTION_UNLOAD
                : WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ACTION_LOAD));

        if (expanded) {
            placeholders.put("%world_seed%", Component.text(world.getSeed()));
            placeholders.put("%world_key%", Component.text(world.getKey().toString()));
            final var group = world.getGroup();
            placeholders.put("%world_group_display_name%", group == null
                    ? Component.text("-") : group.getColoredDisplayName());
        }

        return this.createItem(player, this.resolveIcon(world, row.environment()),
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_NAME,
                expanded ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_EXPANDED_LORE
                        : WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_LORE, placeholders);
    }

    @NotNull
    private String registrationDate(@NotNull final Player player, final long timestamp, final boolean expanded) {
        final var dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault());
        if (expanded) {
            return this.localizationManager.resolveDateTimeFormatter(player).format(dateTime);
        }

        final String pattern = PlainTextComponentSerializer.plainText().serialize(
                this.text(player, WorldLocalizationEntry.FORMAT_DATE));
        try {
            return DateTimeFormatter.ofPattern(pattern).format(dateTime);
        } catch (final IllegalArgumentException exception) {
            return DateTimeFormatter.ISO_LOCAL_DATE.format(dateTime);
        }
    }

    @NotNull
    private Material resolveIcon(@NotNull final WorldContext world, @NotNull final WorldEnvironment environment) {
        final Material icon = world.getIcon();
        if (icon != null && !icon.isAir() && icon.isItem()) {
            return icon;
        }
        return switch (environment) {
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.GRASS_BLOCK;
        };
    }

    @NotNull
    private Component environmentName(@NotNull final Player player, @NotNull final WorldEnvironment environment) {
        return switch (environment) {
            case NORMAL -> this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_OVERWORLD);
            case NETHER -> this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_NETHER);
            case THE_END -> this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_THE_END);
            default -> Component.text(environment.toString());
        };
    }

    @NotNull
    private Component typeName(@NotNull final Player player, @NotNull final WorldType type) {
        final WorldLocalizationEntry entry = switch (type) {
            case NORMAL -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_NORMAL_NAME;
            case FLAT -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_FLAT_NAME;
            case LARGE_BIOMES -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_LARGE_BIOMES_NAME;
            case AMPLIFIED -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_AMPLIFIED_NAME;
            default -> null;
        };
        return entry == null ? Component.text(type.toString()) : Component.text(
                PlainTextComponentSerializer.plainText().serialize(this.text(player, entry)));
    }

    private void handleWorldClick(@NotNull final Player player, @NotNull final WorldContext world,
                                  @NotNull final InventoryClickEvent event) {
        if (!this.isRegistered(world)) {
            this.onUpdate();
            return;
        }

        switch (event.getClick()) {
            case LEFT -> this.openSettings(player, world);
            case RIGHT ->
                    this.runWorldCommand(player, MultiWorldPermission.COMMAND_WORLD_TELEPORT, "world teleport ", world);
            case SHIFT_LEFT -> this.toggleDetails(player, world);
            case SHIFT_RIGHT -> this.toggleLoading(player, world);
            default -> {
            }
        }
    }

    private void openSettings(@NotNull final Player player, @NotNull final WorldContext world) {
        this.schedule(player, MultiWorldPermission.COMMAND_WORLD_GUI, () -> {
            if (!this.isRegistered(world)) {
                this.onUpdate();
                return;
            }
            final Component title = this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_TITLE)
                    .replaceText(builder -> builder.matchLiteral(DefaultWorldAdminMainMenu.PLACEHOLDER_WORLD_DISPLAY_NAME)
                            .replacement(world.getColoredDisplayName()));
            this.plugin.getUserRegistry().find(player.getUniqueId())
                    .filter(WorldUser.class::isInstance).map(WorldUser.class::cast)
                    .ifPresent(viewer -> {
                        player.openInventory(new DefaultWorldSettingsMenu(viewer, title, this, world).getInventory());
                        this.playClick(player);
                    });
        });
    }

    private void toggleDetails(@NotNull final Player player, @NotNull final WorldContext world) {
        this.schedule(player, MultiWorldPermission.COMMAND_WORLD_INFO, () -> {
            if (!this.isRegistered(world)) {
                this.onUpdate();
                return;
            }
            this.expandedWorld = this.expandedWorld == world ? null : world;
            this.onUpdate();
            this.playClick(player);
        });
    }

    private void toggleLoading(@NotNull final Player player, @NotNull final WorldContext world) {
        if (world.isLoaded()) {
            this.prompt(player, MultiWorldPermission.COMMAND_WORLD_UNLOAD,
                    WorldLocalizationEntry.COMMAND_WORLD_UNLOAD_USAGE, "/world unload " + world.getName(), world);
        } else {
            this.runWorldCommand(player, MultiWorldPermission.COMMAND_WORLD_LOAD, "world load ", world);
        }
    }

    private boolean isRegistered(@NotNull final WorldContext world) {
        return this.plugin.getWorldRegistry().getWorlds().stream().anyMatch(current -> current == world);
    }

    @Override
    @NotNull
    public List<WorldContext> getWorlds() {
        return DefaultWorldAdminMainMenu.snapshot(this.query, this.filters).rows().stream().map(WorldRow::world).toList();
    }

    @NotNull
    private static Snapshot snapshot(@NotNull final String query,
                                     @NotNull final DefaultWorldFilterMenu.Selection filters) {
        final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
        final boolean regionized = plugin.getScheduler().isRegionized();
        final List<WorldRow> rows = new ArrayList<>();
        final String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        int total = 0;
        int loaded = 0;

        for (final WorldContext world : plugin.getWorldRegistry().getWorlds()) {
            total++;
            final boolean active = world.isLoaded();
            if (active) {
                loaded++;
            }
            final String name = world.getName();
            final String displayName = world.getDisplayName();
            final WorldEnvironment environment = world.getEnvironment();

            if (!filters.matches(active, environment)
                    || (!name.toLowerCase(Locale.ROOT).contains(normalizedQuery)
                    && !displayName.toLowerCase(Locale.ROOT).contains(normalizedQuery))) {
                continue;
            }

            // Do not access cross-region Bukkit player collections on Folia.
            final World bukkitWorld = !regionized && active ? world.getWorld() : null;
            final int players = !active ? 0 : regionized ? -1 : bukkitWorld == null ? 0 : bukkitWorld.getPlayerCount();
            rows.add(new WorldRow(world, name, environment, active,
                    world.getRegistrationTimestamp(), players));
        }

        final Comparator<WorldRow> byName = Comparator.comparing(WorldRow::name, String.CASE_INSENSITIVE_ORDER);
        final Comparator<WorldRow> comparator = switch (filters.sortOrder()) {
            case NAME -> byName;
            case NAME_DESCENDING -> byName.reversed();
            case OLDEST -> Comparator.comparingLong(WorldRow::registered);
            case NEWEST -> Comparator.comparingLong(WorldRow::registered).reversed();
            case LOADED_FIRST -> Comparator.comparing(WorldRow::loaded).reversed();
            case PLAYERS -> regionized ? byName : Comparator.comparingInt(WorldRow::players).reversed();
        };
        rows.sort(comparator.thenComparing(byName).thenComparing(WorldRow::name));
        return new Snapshot(List.copyOf(rows), total, loaded);
    }

    private static int clampPage(final int page, @NotNull final Snapshot snapshot) {
        return Math.max(1, Math.min(page, snapshot.maximalPages()));
    }

    private void action(final int slot, @NotNull final Material material, @NotNull final WorldLocalizationEntry name,
                        @NotNull final WorldLocalizationEntry lore, @NotNull final Map<String, Component> placeholders,
                        @NotNull final Runnable action) {
        super.setSlot(slot, new InventorySlot(this.createItem(super.getPlayer(), material, name, lore, placeholders),
                event -> action.run()));
    }

    @NotNull
    private Component text(@NotNull final Player player, @NotNull final WorldLocalizationEntry entry) {
        return this.localizationManager.resolveComponent(player, entry);
    }

    @NotNull
    private ItemStack createItem(@NotNull final Player player, @NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry name, @NotNull final WorldLocalizationEntry lore,
                                 @NotNull final Map<String, Component> placeholders) {
        return new ItemStackBuilder(material).editMeta(ItemMeta.class, meta -> {
            meta.displayName(this.replace(this.text(player, name), placeholders));
            meta.lore(this.localizationManager.resolveItemLore(player, lore).stream()
                    .map(line -> this.replace(line, placeholders)).toList());
        }).build();
    }

    @NotNull
    private Component replace(@NotNull final Component template, @NotNull final Map<String, Component> placeholders) {
        Component result = template;
        for (final Map.Entry<String, Component> entry : placeholders.entrySet()) {
            result = result.replaceText(builder -> builder.matchLiteral(entry.getKey()).replacement(entry.getValue()));
        }
        return result.decoration(TextDecoration.ITALIC, false);
    }

    private void schedule(@NotNull final Player player, @Nullable final MultiWorldPermission permission,
                          @NotNull final Runnable action) {
        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (this.isDismissalRequested() || !player.isOnline() || player.getOpenInventory().getTopInventory() != this.getInventory()) {
                return;
            }
            if (permission != null && permission.isDeniedTo(player)) {
                player.sendMessage(this.text(player, WorldLocalizationEntry.MESSAGE_NO_PERMISSION));
                return;
            }
            action.run();
        });
    }

    private void openMenu(@NotNull final Player player, @Nullable final MultiWorldPermission permission,
                          @NotNull final Supplier<? extends WorldInventoryMenu> supplier) {
        this.schedule(player, permission, () -> {
            player.openInventory(supplier.get().getInventory());
            this.playClick(player);
        });
    }

    private void reopen(@NotNull final Player player, final int page, @NotNull final String query,
                        @NotNull final DefaultWorldFilterMenu.Selection filters) {
        this.openMenu(player, null, () -> new DefaultWorldAdminMainMenu(player, this.titleTemplate, page, query, filters));
    }

    private void openFromChild(@NotNull final Player player, final int page, @NotNull final String query,
                               @NotNull final DefaultWorldFilterMenu.Selection filters) {
        // Search and filter callbacks already run on the player scheduler and validate their inventory.
        if (player.isOnline()) {
            player.openInventory(new DefaultWorldAdminMainMenu(player, this.titleTemplate, page, query, filters).getInventory());
        }
    }

    private void runWorldCommand(@NotNull final Player player, @NotNull final MultiWorldPermission permission,
                                 @NotNull final String command, @NotNull final WorldContext world) {
        this.schedule(player, permission, () -> {
            if (!this.isRegistered(world)) {
                this.onUpdate();
                return;
            }
            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            player.performCommand(command + world.getName());
        });
    }

    private void prompt(@NotNull final Player player, @NotNull final MultiWorldPermission permission,
                        @NotNull final WorldLocalizationEntry entry, @NotNull final String command,
                        final WorldContext world) {
        this.schedule(player, permission, () -> {
            if (world != null && !this.isRegistered(world)) {
                this.onUpdate();
                return;
            }
            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            player.sendMessage(this.text(player, entry).clickEvent(ClickEvent.suggestCommand(command)));
        });
    }

    private void playClick(@NotNull final Player player) {
        player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }

    private record WorldRow(WorldContext world, String name,
                            WorldEnvironment environment, boolean loaded, long registered, int players) {
    }

    private record Snapshot(List<WorldRow> rows, int total, int loaded) {
        private int maximalPages() {
            return this.rows.isEmpty() ? 1 : 1 + (this.rows.size() - 1) / DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE;
        }
    }

}
