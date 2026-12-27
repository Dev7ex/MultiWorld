package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupProperty;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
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

import java.util.*;

/**
 * @author Dev7ex
 * @since 27.12.2026
 */
public class DefaultWorldGroupCreateMenu extends WorldInventoryMenu {

    private static final int ROWS = 5;

    private static final int NAME_SLOT = 10;
    private static final int ID_SLOT = 12;
    private static final int DISPLAY_NAME_SLOT = 14;
    private static final int PARENT_GROUP_SLOT = 16;

    private static final int COLOR_SLOT = 21;
    private static final int ICON_SLOT = 23;

    private static final int NAVIGATION_ROW_START = 36;
    private static final int CANCEL_SLOT = DefaultWorldGroupCreateMenu.NAVIGATION_ROW_START;
    private static final int OVERVIEW_SLOT = DefaultWorldGroupCreateMenu.NAVIGATION_ROW_START + 4;
    private static final int CONFIRM_SLOT = DefaultWorldGroupCreateMenu.NAVIGATION_ROW_START + 8;

    private static final List<String> COLORS = NamedTextColor.NAMES.keys().stream()
            .sorted()
            .toList();

    private static final List<Material> ICONS = List.of(
            Material.GRASS_BLOCK,
            Material.DIRT,
            Material.STONE,
            Material.OAK_LOG,
            Material.OAK_SAPLING,
            Material.SAND,
            Material.SNOW_BLOCK,
            Material.NETHERRACK,
            Material.END_STONE,
            Material.ENDER_EYE,
            Material.DIAMOND,
            Material.EMERALD,
            Material.GOLD_INGOT,
            Material.CHEST,
            Material.BOOK,
            Material.COMPASS,
            Material.NETHER_STAR,
            Material.BEACON
    );

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();

    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldGroupRegistry groupRegistry = this.plugin.getGroupRegistry();

    private final WorldInventoryMenu previousMenu;

    private int id;
    private Integer parentId;
    private boolean useCreatorName;

    private String color = "white";
    private Material icon = Material.GRASS_BLOCK;

    public DefaultWorldGroupCreateMenu(@NotNull final Player player,
                                       @NotNull final Component title,
                                       @NotNull final WorldInventoryMenu previousMenu) {
        this(player, title, previousMenu, null);
    }

    public DefaultWorldGroupCreateMenu(@NotNull final Player player,
                                       @NotNull final Component title,
                                       @NotNull final WorldInventoryMenu previousMenu,
                                       @Nullable final Integer parentId) {
        super(player, title, DefaultWorldGroupCreateMenu.ROWS);

        this.previousMenu = previousMenu;
        this.parentId = parentId;
        this.id = this.findAvailableId(0, 1);

        this.populateSettings(player);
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
        this.populateSettings(super.getPlayer());
        this.populateNavigationBar(super.getPlayer());
    }

    public void populateSettings(@NotNull final Player player) {
        final Map<String, String> placeholders = this.getPlaceholders(player);

        super.setSlot(DefaultWorldGroupCreateMenu.NAME_SLOT, new InventorySlot(this.createItem(
                player,
                Material.NAME_TAG,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_NAME_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_NAME_LORE,
                placeholders
        ), event -> {
            if (event.isRightClick()) {
                this.useCreatorName = !this.useCreatorName;
                this.onUpdate();

                player.playSound(Sound.sound()
                        .type(SoundEventKeys.UI_BUTTON_CLICK)
                        .build());
                return;
            }

            if (event.isLeftClick()) {
                this.openCommandPrompt(player);
            }
        }));

        super.setSlot(DefaultWorldGroupCreateMenu.ID_SLOT, new InventorySlot(this.createItem(
                player,
                Material.PAPER,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ID_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ID_LORE,
                placeholders
        ), event -> {
            this.id = this.findAvailableId(this.id, event.isRightClick() ? -1 : 1);

            this.onUpdate();

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }));

        super.setSlot(DefaultWorldGroupCreateMenu.DISPLAY_NAME_SLOT, new InventorySlot(this.createItem(
                player,
                Material.OAK_SIGN,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_DISPLAY_NAME_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_DISPLAY_NAME_LORE,
                placeholders
        ), event -> this.openCommandPrompt(player)));

        super.setSlot(DefaultWorldGroupCreateMenu.PARENT_GROUP_SLOT, new InventorySlot(this.createItem(
                player,
                Material.CHAIN,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_PARENT_GROUP_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_PARENT_GROUP_LORE,
                placeholders
        ), event -> {
            final List<Integer> parentIds = new ArrayList<>();

            parentIds.add(null);

            this.groupRegistry.getGroups(Comparator.naturalOrder())
                    .stream()
                    .map(WorldGroup::getId)
                    .forEach(parentIds::add);

            this.parentId = this.cycle(parentIds, this.parentId, event.isRightClick());

            this.onUpdate();

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }));

        super.setSlot(DefaultWorldGroupCreateMenu.COLOR_SLOT, new InventorySlot(this.createItem(
                player,
                Material.CYAN_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_COLOR_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_COLOR_LORE,
                placeholders
        ), event -> {
            this.color = this.cycle(DefaultWorldGroupCreateMenu.COLORS, this.color, event.isRightClick());

            this.onUpdate();

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }));

        super.setSlot(DefaultWorldGroupCreateMenu.ICON_SLOT, new InventorySlot(this.createItem(
                player,
                this.icon,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ICON_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_ICON_LORE,
                placeholders
        ), event -> {
            this.icon = this.cycle(DefaultWorldGroupCreateMenu.ICONS, this.icon, event.isRightClick());

            this.onUpdate();

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }));
    }

    public void populateNavigationBar(@NotNull final Player player) {
        final Map<String, String> placeholders = this.getPlaceholders(player);

        for (int slot = DefaultWorldGroupCreateMenu.NAVIGATION_ROW_START; slot < DefaultWorldGroupCreateMenu.ROWS * 9; slot++) {
            super.setSlot(slot, new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                    .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                    .build());
        }

        super.setSlot(DefaultWorldGroupCreateMenu.CANCEL_SLOT, new InventorySlot(this.createItem(
                player,
                Material.RED_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_CANCEL_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_CANCEL_LORE,
                placeholders
        ), event -> player.getScheduler().run(this.plugin, task -> {
            player.openInventory(this.previousMenu.getInventory());

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null)));

        super.setSlot(DefaultWorldGroupCreateMenu.OVERVIEW_SLOT, this.createItem(
                player,
                this.icon,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_OVERVIEW_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_OVERVIEW_LORE,
                placeholders
        ));

        super.setSlot(DefaultWorldGroupCreateMenu.CONFIRM_SLOT, new InventorySlot(this.createItem(
                player,
                Material.LIME_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_CONFIRM_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_ITEM_CONFIRM_LORE,
                placeholders
        ), event -> {
            final String command = this.buildCommand(player);

            player.getScheduler().run(this.plugin, task -> {
                player.closeInventory();
                player.performCommand(command);
            }, null);
        }));
    }

    @NotNull
    private Map<String, String> getPlaceholders(@NotNull final Player player) {
        final String parentDisplayName = this.parentId == null
                ? "-"
                : this.groupRegistry.find(this.parentId)
                .map(WorldGroup::getDisplayName)
                .orElse("-");

        return Map.of(
                "%group_id%", String.valueOf(this.id),
                "%group_name%", this.getGroupName(player),
                "%group_display_name%", this.getDisplayName(player),
                "%group_color%", this.color,
                "%group_icon%", this.icon.name(),
                "%parent_group_display_name%", parentDisplayName,
                "%creator_name%", player.getName()
        );
    }

    @NotNull
    private String getGroupName(@NotNull final Player player) {
        return this.useCreatorName ? player.getName() : "group_" + this.id;
    }

    @NotNull
    private String getDisplayName(@NotNull final Player player) {
        final String groupName = this.getGroupName(player);

        return groupName.substring(0, 1).toUpperCase(Locale.ROOT) + groupName.substring(1);
    }

    private int findAvailableId(final int currentId, final int direction) {
        for (long candidate = (long) currentId + direction;
             (candidate > 0) && (candidate <= Integer.MAX_VALUE);
             candidate += direction) {

            if (!this.groupRegistry.isRegistered((int) candidate)) {
                return (int) candidate;
            }
        }

        return currentId;
    }

    @Nullable
    private <T> T cycle(@NotNull final List<T> values,
                        @Nullable final T currentValue,
                        final boolean backwards) {
        if (values.isEmpty()) {
            return currentValue;
        }
        final int index = values.indexOf(currentValue);

        if (index < 0) {
            return values.get(0);
        }

        return values.get(Math.floorMod(
                index + (backwards ? -1 : 1),
                values.size()
        ));
    }

    @NotNull
    private String buildCommand(@NotNull final Player player) {
        final StringBuilder command = new StringBuilder("world group create ")
                .append(this.getGroupName(player))
                .append(" --id ").append(this.id)
                .append(" ").append(WorldGroupProperty.DISPLAY_NAME.getArgument())
                .append(" ").append(this.getDisplayName(player))
                .append(" ").append(WorldGroupProperty.COLOR.getArgument())
                .append(" ").append(this.color)
                .append(" ").append(WorldGroupProperty.ICON.getArgument())
                .append(" ").append(this.icon.name());

        if (this.parentId != null) {
            command.append(" --parent ").append(this.parentId);
        }

        return command.toString();
    }

    private void openCommandPrompt(@NotNull final Player player) {
        final String command = "/" + this.buildCommand(player);

        player.getScheduler().run(this.plugin, task -> {
            player.closeInventory();

            player.sendMessage(this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_GROUP_CREATE_COMMAND_PROMPT)
                    .clickEvent(ClickEvent.suggestCommand(command)));

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null);
    }

    @NotNull
    private ItemStack createItem(@NotNull final Player player,
                                 @NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry nameEntry,
                                 @NotNull final WorldLocalizationEntry loreEntry,
                                 @NotNull final Map<String, String> placeholders) {
        Component displayName = this.localizationManager.resolveComponent(player, nameEntry);

        for (final Map.Entry<String, String> placeholder : placeholders.entrySet()) {
            displayName = displayName.replaceText(builder -> builder
                    .matchLiteral(placeholder.getKey())
                    .replacement(placeholder.getValue()));
        }
        final Component resolvedDisplayName = displayName.decoration(TextDecoration.ITALIC, false);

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
                    itemMeta.displayName(resolvedDisplayName);
                    itemMeta.lore(lore);
                })
                .build();
    }

}