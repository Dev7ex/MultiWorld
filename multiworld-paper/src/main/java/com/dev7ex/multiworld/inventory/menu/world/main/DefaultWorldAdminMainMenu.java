package com.dev7ex.multiworld.inventory.menu.world.main;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.main.WorldAdminMainMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.util.PaginationUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldCreateMenu;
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
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldAdminMainMenu extends WorldInventoryMenu implements WorldAdminMainMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;
    private static final int NAVIGATION_ROW_START = DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE + 9;

    private static final int CLOSE_MENU_SLOT = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START;
    private static final int PREVIOUS_PAGE_SLOT = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START + 1;
    private static final int GROUPS_SLOT = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START + 2;
    private static final int CREATE_WORLD_SLOT = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START + 3;
    private static final int OVERVIEW_SLOT = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START + 4;
    private static final int IMPORT_WORLD_SLOT = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START + 5;
    private static final int NEXT_PAGE_SLOT = DefaultWorldAdminMainMenu.NAVIGATION_ROW_START + 7;

    private static final String PLACEHOLDER_CURRENT_PAGE = "%current_page%";
    private static final String PLACEHOLDER_MAXIMAL_PAGES = "%maximal_pages%";

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();

    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldRegistry worldRegistry = this.plugin.getWorldRegistry();

    private final Component titleTemplate;
    private final int page;

    public DefaultWorldAdminMainMenu(@NotNull final Player player,
                                     @NotNull final Component title,
                                     final int page) {
        super(player, title.replaceText(builder -> builder.matchLiteral(DefaultWorldAdminMainMenu.PLACEHOLDER_CURRENT_PAGE)
                .replacement(String.valueOf(Math.max(1, page)))), DefaultWorldAdminMainMenu.ROWS);

        this.titleTemplate = title;
        this.page = Math.max(1, page);

        this.populateWorlds(player);
        this.populateNavigationBar(player);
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
        this.populateWorlds(super.getPlayer());
        this.populateNavigationBar(super.getPlayer());
    }

    @Override
    public void populateNavigationBar(@NotNull final Player player) {
        final int maximalPages = Math.max(1,
                PaginationUtil.getPageCount(this.getWorlds(), DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE));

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
            ), event -> this.openMenu(player, () -> new DefaultWorldAdminMainMenu(
                    player,
                    this.titleTemplate,
                    Math.min(this.page - 1, maximalPages)
            ))));
        }

        if (player.hasPermission("multiworld.command.world.group.gui")) {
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

        if (this.page < maximalPages) {
            super.setSlot(DefaultWorldAdminMainMenu.NEXT_PAGE_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.ARROW,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE,
                    Map.of()
            ), event -> this.openMenu(player, () -> new DefaultWorldAdminMainMenu(
                    player,
                    this.titleTemplate,
                    this.page + 1
            ))));
        }
    }

    @Override
    public void populateWorlds(@NotNull final Player player) {
        final List<WorldContext> worlds = this.getWorlds();
        final int maximalPages = Math.max(1,
                PaginationUtil.getPageCount(worlds, DefaultWorldAdminMainMenu.AMOUNT_PER_PAGE));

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
                if (!event.isLeftClick()) {
                    return;
                }

                player.getScheduler().run(this.plugin, task -> {
                    player.closeInventory();
                    player.performCommand("world info " + worldContext.getName());
                }, null);
            }));
        }
    }

    @Override
    @NotNull
    public List<WorldContext> getWorlds() {
        return this.worldRegistry.getWorlds().stream()
                .sorted()
                .toList();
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
            player.closeInventory();

            player.sendMessage(this.localizationManager.resolveComponent(player, entry)
                    .clickEvent(ClickEvent.suggestCommand(command)));
        }, null);
    }

}
