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
import com.dev7ex.multiworld.api.util.PaginationUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldCreateMenu;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldSettingsMenu;
import com.dev7ex.multiworld.inventory.menu.world.group.main.DefaultWorldGroupMainMenu;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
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

import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Supplier;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldAdminMainMenu extends WorldInventoryMenu implements WorldAdminMainMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;
    private static final int NAVIGATION_ROW_START = DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE + 9;

    private static final int CLOSE_MENU_SLOT = 45;
    private static final int PREVIOUS_PAGE_SLOT = 46;
    private static final int SEARCH_SLOT = 47;
    private static final int GROUPS_SLOT = 48;
    private static final int OVERVIEW_SLOT = 49;
    private static final int CREATE_WORLD_SLOT = 50;
    private static final int IMPORT_WORLD_SLOT = 51;
    private static final int NEXT_PAGE_SLOT = 52;
    private static final int FILTER_SLOT = 53;

    private static final String PLACEHOLDER_CURRENT_PAGE = "%current_page%";
    private static final String PLACEHOLDER_MAXIMAL_PAGES = "%maximal_pages%";

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();

    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldRegistry worldRegistry = this.plugin.getWorldRegistry();

    private final Component titleTemplate;
    private final int page;
    private final String query;
    private final Filter filter;
    private final SortOrder sortOrder;

    public DefaultWorldAdminMainMenu(@NotNull final Player player,
                                     @NotNull final Component title,
                                     final int page) {
        this(player, title, page, "", new Filter(FilterMode.ALL, null), SortOrder.NAME);
    }

    private DefaultWorldAdminMainMenu(@NotNull final Player player,
                                      @NotNull final Component title,
                                      final int page,
                                      @NotNull final String query,
                                      @NotNull final Filter filter,
                                      @NotNull final SortOrder sortOrder) {
        super(player, title.replaceText(builder -> builder.matchLiteral(DefaultWorldAdminMainMenu.PLACEHOLDER_CURRENT_PAGE)
                .replacement(String.valueOf(Math.max(1, page)))), DefaultWorldAdminMainMenu.ROWS);
        this.titleTemplate = title;
        this.page = Math.max(1, page);
        this.query = query.trim();
        this.filter = filter;
        this.sortOrder = sortOrder;

        this.onUpdate();
    }

    @Override
    public void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        super.getPlayer().playSound(Sound.sound()
                .type(SoundEventKeys.BLOCK_BARREL_CLOSE)
                .build());
    }

    @Override
    public void onDrag(@NotNull final InventoryDragEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onOpen(@NotNull final InventoryOpenEvent event) {
        this.onUpdate();

        super.getPlayer().playSound(Sound.sound()
                .type(SoundEventKeys.BLOCK_BARREL_OPEN)
                .build());
    }

    @Override
    public void onUpdate() {
        final Player player = super.getPlayer();
        final List<WorldContext> worlds = this.getWorlds();

        final int maximalPages = this.getMaximalPages(worlds);
        this.populateWorlds(player, worlds);
        this.populateNavigationBar(player, maximalPages);

        if (this.page > maximalPages && player.getOpenInventory().getTopInventory() == this.getInventory()) {
            this.openPage(player, maximalPages, this.query, this.filter, this.sortOrder);
        }
    }

    @Override
    public void populateNavigationBar(@NotNull final Player player) {
        this.populateNavigationBar(player, this.getMaximalPages(this.getWorlds()));
    }

    private void populateNavigationBar(@NotNull final Player player, final int maximalPages) {
        for (int slot = DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE; slot < DefaultWorldAdminMainMenu.NAVIGATION_ROW_START; slot++) {
            super.setSlot(slot, new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                    .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                    .build());
        }

        for (int slot = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START; slot < DefaultWorldAdminMainMenu.ROWS * 9; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        super.setSlot(DefaultWorldAdminMainMenu.CLOSE_MENU_SLOT, new InventorySlot(this.createItem(
                player,
                Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_LORE,
                Map.of()
        ), event -> player.getScheduler().run(this.plugin,
                task -> player.closeInventory(), null)));

        if (this.page > 1) {
            super.setSlot(DefaultWorldAdminMainMenu.PREVIOUS_PAGE_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.ARROW,
                    WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_LORE,
                    Map.of()
            ), event -> this.openPage(player, Math.min(this.page - 1, maximalPages), this.query, this.filter, this.sortOrder)));

        } else {
            super.setSlot(DefaultWorldAdminMainMenu.PREVIOUS_PAGE_SLOT, this.createItem(
                    player,
                    Material.GRAY_DYE,
                    WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE,
                    Map.of()
            ));
        }

        super.setSlot(DefaultWorldAdminMainMenu.SEARCH_SLOT, new InventorySlot(this.createItem(
                player, Material.COMPASS,
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_SEARCH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_SEARCH_LORE,
                Map.of("%search_query%", this.query.isEmpty() ? this.localizationManager.resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SEARCH_ALL) : Component.text(this.query))
        ), event -> {
            if (event.isRightClick()) {
                this.openPage(player, 1, "", this.filter, this.sortOrder);
                return;
            }

            this.openMenu(player, () -> new DefaultWorldSearchMenu(
                    player,
                    this.localizationManager.resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_SEARCH_TITLE),
                    this.query,
                    value -> this.openPage(player, 1, value, this.filter, this.sortOrder, false),
                    () -> this.openPage(player, this.page, this.query, this.filter, this.sortOrder, false)
            ));
        }));

        if (MultiWorldPermission.COMMAND_WORLD_GROUP_GUI.isGrantedTo(player)) {
            super.setSlot(DefaultWorldAdminMainMenu.GROUPS_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.BOOKSHELF,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_GROUPS_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_GROUPS_LORE,
                    Map.of()
            ), event -> this.openMenu(player, () -> new DefaultWorldGroupMainMenu(
                    player,
                    this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_TITLE),
                    1
            ))));
        }

        if (MultiWorldPermission.COMMAND_WORLD_CREATE.isGrantedTo(player)) {
            super.setSlot(DefaultWorldAdminMainMenu.CREATE_WORLD_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.CRAFTING_TABLE,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_LORE,
                    Map.of()
            ), event -> this.openMenu(player, () -> new DefaultWorldCreateMenu(
                    player,
                    this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_CREATE_TITLE),
                    this
            ))));
        }

        if (MultiWorldPermission.COMMAND_WORLD_IMPORT.isGrantedTo(player)) {
            super.setSlot(DefaultWorldAdminMainMenu.IMPORT_WORLD_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.CHEST_MINECART,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_LORE,
                    Map.of()
            ), event -> this.openCommandPrompt(
                    player,
                    WorldLocalizationEntry.COMMAND_WORLD_IMPORT_USAGE,
                    "/world import "
            )));
        }

        if (this.page < maximalPages) {
            super.setSlot(DefaultWorldAdminMainMenu.NEXT_PAGE_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.ARROW,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE,
                    Map.of()
            ), event -> this.openPage(player, this.page + 1, this.query, this.filter, this.sortOrder)));

        } else {
            super.setSlot(DefaultWorldAdminMainMenu.NEXT_PAGE_SLOT, this.createItem(
                    player,
                    Material.GRAY_DYE,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_LORE,
                    Map.of()
            ));
        }

        super.setSlot(DefaultWorldAdminMainMenu.OVERVIEW_SLOT, new InventorySlot(this.createItem(
                player,
                Material.PAPER,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_LORE,
                Map.of(
                        DefaultWorldAdminMainMenu.PLACEHOLDER_CURRENT_PAGE, Component.text(this.page),
                        DefaultWorldAdminMainMenu.PLACEHOLDER_MAXIMAL_PAGES, Component.text(maximalPages)
                )
        ), event -> player.playSound(Sound.sound()
                .type(SoundEventKeys.BLOCK_NOTE_BLOCK_BASS)
                .build())));

        super.setSlot(DefaultWorldAdminMainMenu.FILTER_SLOT, new InventorySlot(this.createItem(
                player, Material.HOPPER,
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_FILTER_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_FILTER_LORE,
                Map.of("%filter%", this.filterLabel(player),
                        "%sort%", this.localizationManager.resolveComponent(player, this.sortOrder.label))
        ), event -> {
            if (event.isShiftClick()) {
                this.openPage(player, 1, "", new Filter(FilterMode.ALL, null), SortOrder.NAME);
            } else if (event.isLeftClick()) {
                this.openPage(player, 1, this.query, this.nextFilter(), this.sortOrder);
            } else if (event.isRightClick()) {
                this.openPage(player, 1, this.query, this.filter, this.nextSort());
            }
        }));

    }

    @Override
    public void populateWorlds(@NotNull final Player player) {
        this.populateWorlds(player, this.getWorlds());
    }

    private void populateWorlds(@NotNull final Player player, @NotNull final List<WorldContext> worlds) {
        final int maximalPages = this.getMaximalPages(worlds);

        final List<WorldContext> visibleWorlds = (this.page > maximalPages)
                ? List.of()
                : PaginationUtil.splitPage(worlds, DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE, this.page);

        for (int slot = 0; slot < DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        for (int index = 0; index < visibleWorlds.size(); index++) {
            final WorldContext worldContext = visibleWorlds.get(index);
            final WorldGroup worldGroup = worldContext.getGroup();

            final Map<String, Component> placeholders = Map.of(
                    "%world_name%", Component.text(worldContext.getName()),
                    "%world_display_name%", Component.text(worldContext.getDisplayName()),
                    "%world_colored_display_name%", worldContext.getColoredDisplayName(),
                    "%creator_name%", Component.text(worldContext.getCreatorName()),
                    "%registration_timestamp%", Component.text(
                            this.localizationManager.resolveDateTimeFormatter(player)
                                    .format(Instant.ofEpochMilli(worldContext.getRegistrationTimestamp())
                                            .atZone(ZoneId.systemDefault()))
                    ),
                    "%loaded%", Component.text(
                            worldContext.isLoaded(),
                            worldContext.isLoaded() ? NamedTextColor.GREEN : NamedTextColor.RED
                    ),
                    "%world_player_count%", this.resolvePlayerCount(worldContext),
                    "%world_group_display_name%", worldGroup == null
                            ? Component.text("-", NamedTextColor.DARK_GRAY)
                            : worldGroup.getColoredDisplayName(),
                    "%whitelist_enabled%", Component.text("-", NamedTextColor.DARK_GRAY)
            );

            final ItemStack itemStack = this.createItem(
                    player,
                    worldContext.getIcon(),
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_LORE,
                    placeholders
            );

            super.setSlot(index, new InventorySlot(itemStack, event -> {
                if (this.worldRegistry.getWorlds().stream().noneMatch(world -> world == worldContext)) {
                    this.onUpdate();
                    return;
                }
                switch (event.getClick()) {
                    case LEFT -> this.runWorldCommand(player, MultiWorldPermission.COMMAND_WORLD_TELEPORT,
                            "world teleport ", worldContext);
                    case RIGHT -> this.openMenu(player, () -> new DefaultWorldSettingsMenu(
                            player,
                            this.localizationManager.resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_TITLE)
                                    .replaceText(builder -> builder.matchLiteral("%world_colored_display_name%")
                                            .replacement(worldContext.getColoredDisplayName())),
                            this,
                            worldContext
                    ));
                    case SHIFT_LEFT -> this.runWorldCommand(player, MultiWorldPermission.COMMAND_WORLD_INFO,
                            "world info ", worldContext);
                    case SHIFT_RIGHT -> {
                        if (worldContext.isLoaded()) {
                            if (MultiWorldPermission.COMMAND_WORLD_UNLOAD.isGrantedTo(player)) {
                                this.openCommandPrompt(player, WorldLocalizationEntry.COMMAND_WORLD_UNLOAD_USAGE,
                                        "/world unload " + worldContext.getName());
                            }
                        } else {
                            this.runWorldCommand(player, MultiWorldPermission.COMMAND_WORLD_LOAD,
                                    "world load ", worldContext);
                        }
                    }
                    default -> {
                    }
                }
            }));
        }
    }

    @Override
    @NotNull
    public List<WorldContext> getWorlds() {
        final String normalized = this.query.toLowerCase(Locale.ROOT);
        final Comparator<WorldContext> comparator = switch (this.sortOrder) {
            case NAME -> Comparator.comparing(WorldContext::getName, String.CASE_INSENSITIVE_ORDER);
            case OLDEST -> Comparator.comparingLong(WorldContext::getRegistrationTimestamp);
            case NEWEST -> Comparator.comparingLong(WorldContext::getRegistrationTimestamp).reversed();
            case LOADED_FIRST -> Comparator.comparing(WorldContext::isLoaded).reversed();
            case GROUP -> Comparator.comparingInt(WorldContext::getGroupId);
            case PLAYERS -> Comparator.comparing(WorldContext::getName, String.CASE_INSENSITIVE_ORDER);
        };

        // Take a count snapshot before sorting so live world population changes cannot invalidate comparison.
        final List<WorldContext> matches = this.worldRegistry.getWorlds().stream()
                .filter(world -> world.getName().toLowerCase(Locale.ROOT).contains(normalized)
                        || world.getDisplayName().toLowerCase(Locale.ROOT).contains(normalized))
                .filter(this.filter::matches)
                .toList();

        if (this.sortOrder == SortOrder.PLAYERS && !this.plugin.getScheduler().isRegionized()) {
            final Map<String, Integer> counts = new java.util.HashMap<>();
            matches.forEach(world -> counts.put(world.getName(), this.countPlayers(world)));
            return matches.stream().sorted(Comparator.<WorldContext>comparingInt(world -> counts.get(world.getName()))
                    .reversed().thenComparing(WorldContext::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        }

        return matches.stream()
                .sorted(comparator.thenComparing(WorldContext::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private int countPlayers(@NotNull final WorldContext worldContext) {
        if (this.plugin.getScheduler().isRegionized()) {
            return 0;
        }

        final World world = worldContext.getWorld();
        return world == null ? 0 : world.getPlayerCount();
    }

    private int getMaximalPages(@NotNull final List<WorldContext> worlds) {
        return Math.max(1, PaginationUtil.getPageCount(worlds, DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE));
    }

    @NotNull
    private Filter nextFilter() {
        final List<Filter> filters = new ArrayList<>();
        for (final FilterMode mode : FilterMode.values()) {
            if (mode != FilterMode.GROUP) {
                filters.add(new Filter(mode, null));
            }
        }

        this.plugin.getGroupRegistry().getGroups().stream()
                .sorted()
                .forEach(group -> filters.add(new Filter(FilterMode.GROUP, group.getId())));
        return filters.get((filters.indexOf(this.filter) + 1) % filters.size());
    }

    @NotNull
    private SortOrder nextSort() {
        final List<SortOrder> sorts = new ArrayList<>(List.of(SortOrder.values()));
        if (this.plugin.getScheduler().isRegionized()) {
            sorts.remove(SortOrder.PLAYERS);
        }
        return sorts.get((sorts.indexOf(this.sortOrder) + 1) % sorts.size());
    }

    @NotNull
    private Component filterLabel(@NotNull final Player player) {
        if (this.filter.mode() == FilterMode.GROUP && this.filter.groupId() != null) {
            return this.plugin.getGroupRegistry().find(this.filter.groupId())
                    .map(WorldGroup::getColoredDisplayName)
                    .orElse(Component.text(String.valueOf(this.filter.groupId())));
        }
        return this.localizationManager.resolveComponent(player, this.filter.mode().label);
    }

    private void openPage(@NotNull final Player player, final int targetPage, @NotNull final String query,
                          @NotNull final Filter filter, @NotNull final SortOrder sortOrder) {
        this.openPage(player, targetPage, query, filter, sortOrder, true);
    }

    private void openPage(@NotNull final Player player, final int targetPage, @NotNull final String query,
                          @NotNull final Filter filter, @NotNull final SortOrder sortOrder, final boolean fromThisMenu) {
        final Supplier<DefaultWorldAdminMainMenu> supplier = () ->
                new DefaultWorldAdminMainMenu(player, this.titleTemplate, targetPage, query, filter, sortOrder);
        if (fromThisMenu) {
            this.openMenu(player, supplier);
        } else {
            // Search menu invokes its callback on the player scheduler.
            player.openInventory(supplier.get().getInventory());
        }
    }

    private void runWorldCommand(@NotNull final Player player, @NotNull final MultiWorldPermission permission,
                                 @NotNull final String prefix, @NotNull final WorldContext worldContext) {
        player.getScheduler().run(this.plugin, task -> {
            if (!player.isOnline() || player.getOpenInventory().getTopInventory() != this.getInventory()
                    || permission.isDeniedTo(player)
                    || this.worldRegistry.getWorlds().stream().noneMatch(world -> world == worldContext)) {
                return;
            }
            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            player.performCommand(prefix + worldContext.getName());
        }, null);
    }

    @NotNull
    private Component resolvePlayerCount(@NotNull final WorldContext worldContext) {
        if (!worldContext.isLoaded()) {
            return Component.text(0);
        }

        if (this.plugin.getScheduler().isRegionized()) {
            return Component.text("-", NamedTextColor.DARK_GRAY);
        }
        final World world = worldContext.getWorld();

        return world == null
                ? Component.text(0)
                : Component.text(world.getPlayerCount());
    }

    @NotNull
    private ItemStack createItem(@NotNull final Player player,
                                 @NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry nameEntry,
                                 @NotNull final WorldLocalizationEntry loreEntry,
                                 @NotNull final Map<String, Component> placeholders) {
        final Component displayName = this.replacePlaceholders(
                this.localizationManager.resolveComponent(player, nameEntry),
                placeholders
        ).decoration(TextDecoration.ITALIC, false);

        final List<Component> lore = this.localizationManager.resolveItemLore(player, loreEntry)
                .stream()
                .map(component -> this.replacePlaceholders(component, placeholders)
                        .decoration(TextDecoration.ITALIC, false))
                .toList();

        return new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(displayName);
                    itemMeta.lore(lore);
                })
                .build();
    }

    @NotNull
    private Component replacePlaceholders(@NotNull final Component component,
                                          @NotNull final Map<String, Component> placeholders) {
        Component resolvedComponent = component;

        for (final Map.Entry<String, Component> placeholder : placeholders.entrySet()) {
            resolvedComponent = resolvedComponent.replaceText(builder -> builder
                    .matchLiteral(placeholder.getKey())
                    .replacement(placeholder.getValue()));
        }

        return resolvedComponent;
    }

    private void openMenu(@NotNull final Player player,
                          @NotNull final Supplier<? extends WorldInventoryMenu> menuSupplier) {
        player.getScheduler().run(this.plugin, task -> {
            if (!player.isOnline() || player.getOpenInventory().getTopInventory() != this.getInventory()) {
                return;
            }
            player.openInventory(menuSupplier.get().getInventory());

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null);
    }

    private void openCommandPrompt(@NotNull final Player player,
                                   @NotNull final WorldLocalizationEntry entry,
                                   @NotNull final String command) {
        player.getScheduler().run(this.plugin, task -> {
            if (!player.isOnline() || player.getOpenInventory().getTopInventory() != this.getInventory()) {
                return;
            }
            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);

            player.sendMessage(this.localizationManager.resolveComponent(player, entry)
                    .clickEvent(ClickEvent.suggestCommand(command)));
        }, null);
    }


    private enum SortOrder {
        NAME(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_NAME),
        OLDEST(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_OLDEST),
        NEWEST(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_NEWEST),
        LOADED_FIRST(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_LOADED_FIRST),
        GROUP(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_GROUP),
        PLAYERS(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_SORT_PLAYERS);

        private final WorldLocalizationEntry label;

        SortOrder(final WorldLocalizationEntry label) {
            this.label = label;
        }
    }

    private enum FilterMode {
        ALL(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_ALL),
        LOADED(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_LOADED),
        UNLOADED(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_UNLOADED),
        OVERWORLD(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_OVERWORLD),
        NETHER(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_NETHER),
        THE_END(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_THE_END),
        GROUP(WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_FILTER_ALL);

        private final WorldLocalizationEntry label;

        FilterMode(final WorldLocalizationEntry label) {
            this.label = label;
        }
    }

    private record Filter(FilterMode mode, Integer groupId) {

        private boolean matches(@NotNull final WorldContext world) {
            return switch (this.mode) {
                case ALL -> true;
                case LOADED -> world.isLoaded();
                case UNLOADED -> !world.isLoaded();
                case OVERWORLD -> world.getEnvironment() == WorldEnvironment.NORMAL;
                case NETHER -> world.getEnvironment() == WorldEnvironment.NETHER;
                case THE_END -> world.getEnvironment() == WorldEnvironment.THE_END;
                case GROUP -> Objects.equals(world.getGroupId(), this.groupId);
            };
        }
    }

}
