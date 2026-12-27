package com.dev7ex.multiworld.inventory.menu.world.group.main;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.group.main.WorldGroupMainMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.util.PaginationUtil;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.inventory.menu.world.group.DefaultWorldGroupCreateMenu;
import com.dev7ex.multiworld.inventory.menu.world.group.DefaultWorldGroupSettingsMenu;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * @author Dev7ex
 * @since 16.07.2025
 */
public class DefaultWorldGroupMainMenu extends WorldInventoryMenu implements WorldGroupMainMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;
    private static final int NAVIGATION_ROW_START = DefaultWorldGroupMainMenu.AMOUNT_PER_PAGE + 9;

    private static final int CLOSE_MENU_SLOT = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START;
    private static final int PREVIOUS_PAGE_SLOT = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START + 1;
    private static final int BACK_MENU_SLOT = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START + 2;
    private static final int CREATE_GROUP_SLOT = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START + 3;
    private static final int OVERVIEW_SLOT = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START + 4;
    private static final int DELETE_GROUP_SLOT = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START + 5;
    private static final int NEXT_PAGE_SLOT = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START + 7;

    private static final String PLACEHOLDER_CURRENT_PAGE = "%current_page%";
    private static final String PLACEHOLDER_MAXIMAL_PAGES = "%maximal_pages%";

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();

    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldGroupRegistry groupRegistry = this.plugin.getGroupRegistry();
    private final WorldRegistry worldRegistry = this.plugin.getWorldRegistry();

    private final Component titleTemplate;
    private final Integer parentId;
    private final int page;

    public DefaultWorldGroupMainMenu(@NotNull final Player player,
                                     @NotNull final Component title,
                                     final int page) {
        this(player, title, page, null);
    }

    public DefaultWorldGroupMainMenu(@NotNull final Player player,
                                     @NotNull final Component title,
                                     final int page,
                                     @Nullable final Integer parentId) {
        super(player, title.replaceText(builder -> builder.matchLiteral(DefaultWorldGroupMainMenu.PLACEHOLDER_CURRENT_PAGE)
                .replacement(String.valueOf(Math.max(1, page)))), DefaultWorldGroupMainMenu.ROWS);

        this.titleTemplate = title;
        this.parentId = parentId;
        this.page = Math.max(1, page);

        this.populateGroups(player);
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
        this.populateGroups(super.getPlayer());
        this.populateNavigationBar(super.getPlayer());
    }

    @Override
    public void populateNavigationBar(@NotNull final Player player) {
        final int maximalPages = Math.max(1,
                PaginationUtil.getPageCount(this.getGroups(), DefaultWorldGroupMainMenu.AMOUNT_PER_PAGE));

        for (int slot = DefaultWorldGroupMainMenu.AMOUNT_PER_PAGE; slot < DefaultWorldGroupMainMenu.NAVIGATION_ROW_START; slot++) {
            super.setSlot(slot, new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                    .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                    .build());
        }

        for (int slot = DefaultWorldGroupMainMenu.NAVIGATION_ROW_START; slot < DefaultWorldGroupMainMenu.ROWS * 9; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        super.setSlot(DefaultWorldGroupMainMenu.CLOSE_MENU_SLOT, new InventorySlot(this.createItem(
                player,
                Material.SLIME_BALL,
                this.localizationManager.resolveComponent(player, WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_NAME),
                WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_LORE,
                Map.of()
        ), event -> player.getScheduler().run(this.plugin,
                task -> player.closeInventory(), null)));

        if (this.page > 1) {
            super.setSlot(DefaultWorldGroupMainMenu.PREVIOUS_PAGE_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.ARROW,
                    this.localizationManager.resolveComponent(player, WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME),
                    WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_LORE,
                    Map.of()
            ), event -> this.openMenu(player, () -> new DefaultWorldGroupMainMenu(
                    player,
                    this.titleTemplate,
                    Math.min(this.page - 1, maximalPages),
                    this.parentId
            ))));
        }

        if (this.parentId != null) {
            super.setSlot(DefaultWorldGroupMainMenu.BACK_MENU_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.OAK_DOOR,
                    this.localizationManager.resolveComponent(player, WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME),
                    WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE,
                    Map.of()
            ), event -> {
                final Integer previousParentId = this.groupRegistry.find(this.parentId)
                        .map(WorldGroup::getParentId)
                        .orElse(null);

                this.openMenu(player, () -> new DefaultWorldGroupMainMenu(
                        player,
                        this.titleTemplate,
                        1,
                        previousParentId
                ));
            }));
        }

        super.setSlot(DefaultWorldGroupMainMenu.CREATE_GROUP_SLOT, new InventorySlot(this.createItem(
                player,
                Material.LIME_DYE,
                this.localizationManager.resolveComponent(player,
                        WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_CREATE_GROUP_NAME),
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_CREATE_GROUP_LORE,
                Map.of()
        ), event -> this.openMenu(player, () -> new DefaultWorldGroupCreateMenu(
                player,
                this.localizationManager.resolveComponent(player,
                        WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_TITLE),
                this,
                this.parentId
        ))));

        super.setSlot(DefaultWorldGroupMainMenu.OVERVIEW_SLOT, new InventorySlot(this.createItem(
                player,
                Material.PAPER,
                this.localizationManager.resolveComponent(player, WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME),
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_LORE,
                Map.of(
                        DefaultWorldGroupMainMenu.PLACEHOLDER_CURRENT_PAGE, String.valueOf(this.page),
                        DefaultWorldGroupMainMenu.PLACEHOLDER_MAXIMAL_PAGES, String.valueOf(maximalPages)
                )
        ), event -> player.playSound(Sound.sound()
                .type(SoundEventKeys.BLOCK_NOTE_BLOCK_BASS)
                .build())));

        super.setSlot(DefaultWorldGroupMainMenu.DELETE_GROUP_SLOT, new InventorySlot(this.createItem(
                player,
                Material.RED_DYE,
                this.localizationManager.resolveComponent(player,
                        WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_DELETE_GROUP_NAME),
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_DELETE_GROUP_LORE,
                Map.of()
        ), event -> player.getScheduler().run(this.plugin, task -> {
            player.closeInventory();

            player.sendMessage(this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_USAGE)
                    .clickEvent(ClickEvent.suggestCommand("/world group delete ")));

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null)));

        if (this.page < maximalPages) {
            super.setSlot(DefaultWorldGroupMainMenu.NEXT_PAGE_SLOT, new InventorySlot(this.createItem(
                    player,
                    Material.ARROW,
                    this.localizationManager.resolveComponent(player, WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME),
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE,
                    Map.of()
            ), event -> this.openMenu(player, () -> new DefaultWorldGroupMainMenu(
                    player,
                    this.titleTemplate,
                    this.page + 1,
                    this.parentId
            ))));
        }
    }

    @Override
    public void populateGroups(@NotNull final Player player) {
        final List<WorldGroup> groups = this.getGroups();
        final List<WorldGroup> registeredGroups = this.groupRegistry.getGroups();
        final int maximalPages = Math.max(1, PaginationUtil.getPageCount(groups, DefaultWorldGroupMainMenu.AMOUNT_PER_PAGE));

        final List<WorldGroup> visibleGroups = (this.page > maximalPages)
                ? List.of()
                : PaginationUtil.splitPage(groups, DefaultWorldGroupMainMenu.AMOUNT_PER_PAGE, this.page);

        for (int slot = 0; slot < DefaultWorldGroupMainMenu.AMOUNT_PER_PAGE; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        for (int index = 0; index < visibleGroups.size(); index++) {
            final WorldGroup group = visibleGroups.get(index);

            final long worldCount = this.worldRegistry.getWorlds().stream()
                    .filter(world -> Objects.equals(world.getGroupId(), group.getId()))
                    .count();

            final long subGroupCount = registeredGroups.stream()
                    .filter(candidate -> Objects.equals(candidate.getParentId(), group.getId()))
                    .count();

            final Map<String, String> placeholders = Map.of(
                    "%group_id%", String.valueOf(group.getId()),
                    "%group_name%", group.getName(),
                    "%group_display_name%", group.getDisplayName(),
                    "%creator_name%", group.getCreatorName(),
                    "%registration_timestamp%", this.localizationManager.resolveDateTimeFormatter(player)
                            .format(Instant.ofEpochMilli(group.getRegistrationTimestamp())
                                    .atZone(ZoneId.systemDefault())),
                    "%group_world_count%", String.valueOf(worldCount),
                    "%group_sub_group_count%", String.valueOf(subGroupCount)
            );

            final Component displayName = this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_GROUP_NAME)
                    .replaceText(builder -> builder.matchLiteral("%group_colored_display_name%")
                            .replacement(group.getColoredDisplayName()));

            final ItemStack itemStack = this.createItem(
                    player,
                    group.getIcon(),
                    displayName,
                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_ITEM_GROUP_LORE,
                    placeholders
            );

            super.setSlot(index, new InventorySlot(itemStack, event -> {
                if (event.isRightClick()) {
                    this.openMenu(player, () -> new DefaultWorldGroupSettingsMenu(
                            player,
                            this.localizationManager.resolveComponent(player,
                                    WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_TITLE),
                            this,
                            group
                    ));
                    return;
                }

                if (!event.isLeftClick()) {
                    return;
                }

                if (this.groupRegistry.hasSubGroups(group)) {
                    this.openMenu(player, () -> new DefaultWorldGroupMainMenu(
                            player,
                            this.titleTemplate,
                            1,
                            group.getId()
                    ));
                    return;
                }

                this.openMenu(player, () -> new DefaultWorldGroupSettingsMenu(
                        player,
                        this.localizationManager.resolveComponent(player,
                                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_TITLE),
                        this,
                        group
                ));
            }));
        }
    }

    @Override
    @NotNull
    public List<WorldGroup> getGroups() {
        return this.groupRegistry.getGroups(Comparator.naturalOrder()).stream()
                .filter(group -> Objects.equals(group.getParentId(), this.parentId))
                .toList();
    }

    @NotNull
    private ItemStack createItem(@NotNull final Player player,
                                 @NotNull final Material material,
                                 @NotNull final Component displayName,
                                 @NotNull final WorldLocalizationEntry loreEntry,
                                 @NotNull final Map<String, String> placeholders) {
        final List<Component> lore = this.localizationManager.resolveItemLore(player, loreEntry)
                .stream()
                .map(component -> {
                    Component resolvedComponent = component;

                    for (final Map.Entry<String, String> placeholder : placeholders.entrySet()) {
                        resolvedComponent = resolvedComponent.replaceText(builder -> builder
                                .matchLiteral(placeholder.getKey())
                                .replacement(placeholder.getValue()));
                    }
                    return resolvedComponent.decoration(TextDecoration.ITALIC, false);
                })
                .toList();

        return new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(displayName.decoration(TextDecoration.ITALIC, false));
                    itemMeta.lore(lore);
                })
                .build();
    }

    private void openMenu(@NotNull final Player player,
                          @NotNull final Supplier<? extends WorldInventoryMenu> menuSupplier) {
        player.getScheduler().run(this.plugin, task -> {
            final WorldInventoryMenu menu = menuSupplier.get();

            player.openInventory(menu.getInventory());

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null);
    }

}