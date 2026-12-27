package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.group.WorldGroupSettingsMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupProperty;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.inventory.menu.world.group.main.DefaultWorldGroupMainMenu;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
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
import java.util.Map;
import java.util.Objects;

/**
 * @author Dev7ex
 * @since 27.12.2026
 */
public class DefaultWorldGroupSettingsMenu extends WorldInventoryMenu implements WorldGroupSettingsMenu {

    private static final int ROWS = 5;

    private static final int NAME_SLOT = 10;
    private static final int DISPLAY_NAME_SLOT = 12;
    private static final int COLOR_SLOT = 14;
    private static final int ICON_SLOT = 16;

    private static final int PARENT_GROUP_SLOT = 19;
    private static final int SUB_GROUPS_SLOT = 21;
    private static final int WORLDS_SLOT = 23;
    private static final int INFORMATION_SLOT = 25;

    private static final int DELETE_GROUP_SLOT = 31;

    private static final int NAVIGATION_ROW_START = 36;
    private static final int CLOSE_MENU_SLOT = DefaultWorldGroupSettingsMenu.NAVIGATION_ROW_START;
    private static final int BACK_MENU_SLOT = DefaultWorldGroupSettingsMenu.NAVIGATION_ROW_START + 1;
    private static final int OVERVIEW_SLOT = DefaultWorldGroupSettingsMenu.NAVIGATION_ROW_START + 4;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();

    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldGroupRegistry groupRegistry = this.plugin.getGroupRegistry();
    private final WorldRegistry worldRegistry = this.plugin.getWorldRegistry();

    private final WorldInventoryMenu previousMenu;
    private final WorldGroup group;

    public DefaultWorldGroupSettingsMenu(@NotNull final Player player,
                                         @NotNull final Component title,
                                         @NotNull final WorldInventoryMenu previousMenu,
                                         @NotNull final WorldGroup group) {
        super(player, title.replaceText(builder -> builder.matchLiteral("%group_colored_display_name%")
                .replacement(group.getColoredDisplayName())), DefaultWorldGroupSettingsMenu.ROWS);

        this.previousMenu = previousMenu;
        this.group = group;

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

    @Override
    public void populateSettings(@NotNull final Player player) {
        final Map<String, String> placeholders = this.getPlaceholders(player);

        super.setSlot(DefaultWorldGroupSettingsMenu.NAME_SLOT, new InventorySlot(this.createItem(
                player,
                Material.NAME_TAG,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_NAME_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_NAME_LORE,
                placeholders
        ), event -> this.editProperty(player, WorldGroupProperty.NAME)));

        super.setSlot(DefaultWorldGroupSettingsMenu.DISPLAY_NAME_SLOT, new InventorySlot(this.createItem(
                player,
                Material.OAK_SIGN,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DISPLAY_NAME_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DISPLAY_NAME_LORE,
                placeholders
        ), event -> this.editProperty(player, WorldGroupProperty.DISPLAY_NAME)));

        super.setSlot(DefaultWorldGroupSettingsMenu.COLOR_SLOT, new InventorySlot(this.createItem(
                player,
                Material.CYAN_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_COLOR_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_COLOR_LORE,
                placeholders
        ), event -> this.editProperty(player, WorldGroupProperty.COLOR)));

        super.setSlot(DefaultWorldGroupSettingsMenu.ICON_SLOT, new InventorySlot(this.createItem(
                player,
                this.group.getIcon(),
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_ICON_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_ICON_LORE,
                placeholders
        ), event -> this.editProperty(player, WorldGroupProperty.ICON)));

        super.setSlot(DefaultWorldGroupSettingsMenu.PARENT_GROUP_SLOT, new InventorySlot(this.createItem(
                player,
                Material.CHAIN,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_PARENT_GROUP_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_PARENT_GROUP_LORE,
                placeholders
        ), event -> {
            if (this.groupRegistry.isDefaultGroup(this.group)) {
                return;
            }

            this.editProperty(player, WorldGroupProperty.PARENT_ID);
        }));

        super.setSlot(DefaultWorldGroupSettingsMenu.SUB_GROUPS_SLOT, new InventorySlot(this.createItem(
                player,
                Material.BOOKSHELF,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_SUB_GROUPS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_SUB_GROUPS_LORE,
                placeholders
        ), event -> player.getScheduler().run(this.plugin, task -> {
            final DefaultWorldGroupMainMenu subGroupsMenu = new DefaultWorldGroupMainMenu(
                    player,
                    this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_TITLE),
                    1,
                    this.group.getId()
            );

            player.openInventory(subGroupsMenu.getInventory());

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null)));

        super.setSlot(DefaultWorldGroupSettingsMenu.WORLDS_SLOT, this.createItem(
                player,
                Material.GRASS_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_WORLDS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_WORLDS_LORE,
                placeholders
        ));

        super.setSlot(DefaultWorldGroupSettingsMenu.INFORMATION_SLOT, this.createItem(
                player,
                Material.BOOK,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_INFORMATION_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_INFORMATION_LORE,
                placeholders
        ));

        super.setSlot(DefaultWorldGroupSettingsMenu.DELETE_GROUP_SLOT, new InventorySlot(this.createItem(
                player,
                Material.BARRIER,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DELETE_GROUP_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DELETE_GROUP_LORE,
                placeholders
        ), event -> {
            if (this.groupRegistry.isDefaultGroup(this.group)) {
                player.sendMessage(this.localizationManager.resolveComponent(player,
                        WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_DEFAULT_GROUP));
                return;
            }

            player.getScheduler().run(this.plugin, task -> {
                player.closeInventory();

                player.sendMessage(this.localizationManager.resolveComponent(player,
                                WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_USAGE)
                        .clickEvent(ClickEvent.suggestCommand("/world group delete " + this.group.getId())));

                player.playSound(Sound.sound()
                        .type(SoundEventKeys.UI_BUTTON_CLICK)
                        .build());
            }, null);
        }));
    }

    @Override
    public void populateNavigationBar(@NotNull final Player player) {
        final Map<String, String> placeholders = this.getPlaceholders(player);

        for (int slot = DefaultWorldGroupSettingsMenu.NAVIGATION_ROW_START; slot < DefaultWorldGroupSettingsMenu.ROWS * 9; slot++) {
            super.setSlot(slot, new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                    .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                    .build());
        }

        super.setSlot(DefaultWorldGroupSettingsMenu.CLOSE_MENU_SLOT, new InventorySlot(this.createItem(
                player,
                Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_LORE,
                placeholders
        ), event -> player.getScheduler().run(this.plugin,
                task -> player.closeInventory(), null)));

        super.setSlot(DefaultWorldGroupSettingsMenu.BACK_MENU_SLOT, new InventorySlot(this.createItem(
                player,
                Material.ARROW,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE,
                placeholders
        ), event -> player.getScheduler().run(this.plugin, task -> {
            player.openInventory(this.previousMenu.getInventory());

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null)));

        super.setSlot(DefaultWorldGroupSettingsMenu.OVERVIEW_SLOT, this.createItem(
                player,
                this.group.getIcon(),
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_LORE,
                placeholders
        ));
    }

    @Override
    @NotNull
    public WorldGroup getGroup() {
        return this.group;
    }

    @NotNull
    private Map<String, String> getPlaceholders(@NotNull final Player player) {
        final long worldCount = this.worldRegistry.getWorlds().stream()
                .filter(world -> Objects.equals(world.getGroupId(), this.group.getId()))
                .count();

        final long subGroupCount = this.groupRegistry.getGroups().stream()
                .filter(candidate -> Objects.equals(candidate.getParentId(), this.group.getId()))
                .count();

        final String parentDisplayName = this.group.getParentId() == null
                ? "-"
                : this.groupRegistry.find(this.group.getParentId())
                .map(WorldGroup::getDisplayName)
                .orElse("-");

        return Map.of(
                "%group_id%", String.valueOf(this.group.getId()),
                "%group_name%", this.group.getName(),
                "%group_display_name%", this.group.getDisplayName(),
                "%group_color%", this.group.getColor().asHexString(),
                "%group_icon%", this.group.getIcon().name(),
                "%parent_group_display_name%", parentDisplayName,
                "%group_world_count%", String.valueOf(worldCount),
                "%group_sub_group_count%", String.valueOf(subGroupCount),
                "%creator_name%", this.group.getCreatorName(),
                "%registration_timestamp%", this.localizationManager.resolveDateTimeFormatter(player)
                        .format(Instant.ofEpochMilli(this.group.getRegistrationTimestamp())
                                .atZone(ZoneId.systemDefault()))
        );
    }

    @NotNull
    private ItemStack createItem(@NotNull final Player player,
                                 @NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry name,
                                 @NotNull final WorldLocalizationEntry lore,
                                 @NotNull final Map<String, String> placeholders) {
        Component displayName = this.localizationManager.resolveComponent(player, name)
                .replaceText(builder -> builder.matchLiteral("%group_colored_display_name%")
                        .replacement(this.group.getColoredDisplayName()));

        for (final Map.Entry<String, String> placeholder : placeholders.entrySet()) {
            displayName = displayName.replaceText(builder -> builder.matchLiteral(placeholder.getKey())
                    .replacement(placeholder.getValue()));
        }
        final Component resolvedDisplayName = displayName;

        return new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(resolvedDisplayName);
                    itemMeta.lore(this.localizationManager.resolveItemLore(player, lore, placeholders));
                })
                .build();
    }

    private void editProperty(@NotNull final Player player,
                              @NotNull final WorldGroupProperty property) {
        final String command = "/world group edit " + this.group.getId() + " " + property.getKey() + " ";

        player.getScheduler().run(this.plugin, task -> {
            player.closeInventory();

            player.sendMessage(this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_GROUP_SETTINGS_EDIT_PROMPT)
                    .replaceText(builder -> builder.matchLiteral("%property%")
                            .replacement(property.getKey()))
                    .clickEvent(ClickEvent.suggestCommand(command)));

            player.playSound(Sound.sound()
                    .type(SoundEventKeys.UI_BUTTON_CLICK)
                    .build());
        }, null);
    }

}