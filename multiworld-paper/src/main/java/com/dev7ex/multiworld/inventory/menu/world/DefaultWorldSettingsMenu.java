package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldSettingsMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.inventory.menu.world.backup.DefaultWorldBackupMainMenu;
import com.dev7ex.multiworld.inventory.menu.world.user.DefaultWorldUserSelectMenu;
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
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Displays metadata and administrative actions for a registered world.
 *
 * <p>Mutating operations are delegated to the existing command layer to preserve
 * validation, permissions, persistence and confirmation handling.</p>
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldSettingsMenu extends WorldInventoryMenu implements WorldSettingsMenu {

    private static final int ROWS = 6;
    private static final int OVERVIEW_SLOT = 4;
    private static final int BACK_SLOT = 49;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldInventoryMenu parent;
    private final WorldContext worldContext;

    public DefaultWorldSettingsMenu(@NotNull final Player player, @NotNull final Component title,
                                    @NotNull final WorldInventoryMenu parent,
                                    @NotNull final WorldContext worldContext) {
        super(player, title, ROWS);
        this.parent = Objects.requireNonNull(parent, "parent");
        this.worldContext = Objects.requireNonNull(worldContext, "worldContext");
        this.onUpdate();
    }

    @Override
    @NotNull
    public WorldContext getWorldContext() {
        return this.worldContext;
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
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_OPEN).build());
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_CLOSE).build());
        if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            this.openParent();
        }
    }

    @Override
    public void onUpdate() {
        this.populateClickableItems(super.getPlayer());
    }

    @Override
    public void populateClickableItems(@NotNull final Player player) {
        final ItemStack border = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = 0; slot < ROWS * 9; slot++) {
            if (slot < 9 || slot >= 45 || slot % 9 == 0 || slot % 9 == 8) {
                super.setSlot(slot, border.clone());
            } else {
                super.setSlot(slot, new EmptyInventorySlot());
            }
        }

        super.setSlot(OVERVIEW_SLOT, this.createItem(this.worldContext.getIcon(),
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_OVERVIEW_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_OVERVIEW_LORE));

        final String name = this.worldContext.getName();

        this.addAction(10, Material.OAK_SIGN, MultiWorldPermission.COMMAND_WORLD_INFO,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_INFORMATION_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_INFORMATION_LORE,
                "world info " + name, false);
        this.addAction(12, Material.ENDER_PEARL, MultiWorldPermission.COMMAND_WORLD_TELEPORT,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_TELEPORT_WORLD_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_TELEPORT_WORLD_LORE,
                "world teleport " + name, false);
        this.addAction(14, Material.NAME_TAG, MultiWorldPermission.COMMAND_WORLD_RENAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_RENAME_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_RENAME_LORE,
                "world rename " + name + " ", true);
        this.addSubMenu(16, Material.CLOCK, MultiWorldPermission.COMMAND_WORLD_BACKUP_LIST,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_BACKUPS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_BACKUPS_LORE,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_TITLE,
                (viewer, title) -> new DefaultWorldBackupMainMenu(viewer, title, this, this.worldContext, 1));

        if (this.worldContext.isLoaded()) {
            this.addAction(19, Material.RED_DYE, MultiWorldPermission.COMMAND_WORLD_UNLOAD,
                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_UNLOAD_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_UNLOAD_WORLD_LORE,
                    "world unload " + name, true);
        } else {
            this.addAction(19, Material.LIME_DYE, MultiWorldPermission.COMMAND_WORLD_LOAD,
                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_LOAD_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_LOAD_WORLD_LORE,
                    "world load " + name, false);
        }

        this.addAction(21, Material.COMMAND_BLOCK, MultiWorldPermission.COMMAND_WORLD_FLAG,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_LORE,
                "world flag " + name + " ", true);
        this.addAction(23, Material.REPEATING_COMMAND_BLOCK, MultiWorldPermission.COMMAND_WORLD_GAMERULE,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_GAMERULES_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_GAMERULES_LORE,
                "world gamerule " + name + " ", true);
        this.addAction(25, Material.OAK_DOOR, MultiWorldPermission.COMMAND_WORLD_LINK,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_LINKING_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_LINKING_LORE,
                "world link " + name + " ", true);

        this.addAction(28, Material.PAPER, MultiWorldPermission.COMMAND_WORLD_WHITELIST_LIST,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_WHITELIST_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_WHITELIST_LORE,
                "world whitelist " + name + " list", false);
        this.addAction(30, Material.BOOK, MultiWorldPermission.COMMAND_WORLD_BLACKLIST_LIST,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_BLACKLIST_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_BLACKLIST_LORE,
                "world blacklist " + name + " list", false);
        if (player.getWorld().getName().equals(name)) {
            this.addAction(32, Material.COMPASS, MultiWorldPermission.COMMAND_WORLD_SETSPAWN,
                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_SET_SPAWN_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_SET_SPAWN_LORE,
                    "world setspawn", true);
        }
        this.addAction(34, Material.BARRIER, MultiWorldPermission.COMMAND_WORLD_DELETE,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_DELETE_WORLD_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_DELETE_WORLD_LORE,
                "world delete " + name, true);

        super.setSlot(37, this.createItem(Material.ITEM_FRAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_METADATA_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_METADATA_LORE));

        this.addSubMenu(39, Material.PLAYER_HEAD, MultiWorldPermission.COMMAND_WORLD_TELEPORT,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_USERS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_USERS_LORE,
                WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_TITLE,
                (viewer, title) -> new DefaultWorldUserSelectMenu(viewer, title, this, this.worldContext, 1));

        super.setSlot(43, this.createItem(Material.BOOKSHELF,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_GROUP_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_GROUP_LORE));

        super.setSlot(BACK_SLOT, new InventorySlot(this.createItem(Material.ARROW,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE), event -> this.openParent()));
    }

    private void addSubMenu(final int slot, @NotNull final Material material,
                            @NotNull final MultiWorldPermission permission,
                            @NotNull final WorldLocalizationEntry name,
                            @NotNull final WorldLocalizationEntry lore,
                            @NotNull final WorldLocalizationEntry title,
                            @NotNull final BiFunction<WorldUser, Component, WorldInventoryMenu> menuFactory) {
        final Player player = super.getPlayer();
        if (permission.isDeniedTo(player)) {
            return;
        }
        super.setSlot(slot, new InventorySlot(this.createItem(material, name, lore), event ->
                player.getScheduler().run(this.plugin, task -> {
                    if (player.getOpenInventory().getTopInventory() != this.getInventory()
                            || permission.isDeniedTo(player)
                            || this.plugin.getWorldRegistry().getWorlds().stream().noneMatch(world -> world == this.worldContext)) {
                        return;
                    }
                    this.plugin.getUserRegistry().find(player.getUniqueId())
                            .filter(WorldUser.class::isInstance)
                            .map(WorldUser.class::cast)
                            .ifPresent(viewer -> player.openInventory(menuFactory.apply(viewer,
                                    this.localizationManager.resolveComponent(player, title)).getInventory()));
                }, null)));
    }

    private void addAction(final int slot, @NotNull final Material material,
                           @NotNull final MultiWorldPermission permission,
                           @NotNull final WorldLocalizationEntry name,
                           @NotNull final WorldLocalizationEntry lore,
                           @NotNull final String command, final boolean suggest) {
        final Player player = super.getPlayer();
        if (permission.isDeniedTo(player)) {
            return;
        }

        super.setSlot(slot, new InventorySlot(this.createItem(material, name, lore), event ->
                player.getScheduler().run(this.plugin, task -> {
                    if (!player.isOnline() || player.getOpenInventory().getTopInventory() != this.getInventory()
                            || permission.isDeniedTo(player)) {
                        return;
                    }

                    // A deleted or replaced context must not act on a different world.
                    if (this.plugin.getWorldRegistry().getWorlds().stream().noneMatch(world -> world == this.worldContext)) {
                        this.openParent();
                        return;
                    }

                    player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
                    if (suggest) {
                        player.sendMessage(this.localizationManager.resolveComponent(player,
                                        WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_COMMAND_PROMPT)
                                .replaceText(builder -> builder.matchLiteral("%command%").replacement("/" + command))
                                .clickEvent(ClickEvent.suggestCommand("/" + command)));
                    } else {
                        player.performCommand(command);
                    }
                }, null)));
    }

    @NotNull
    private ItemStack createItem(@NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry name,
                                 @NotNull final WorldLocalizationEntry lore) {
        final Player player = super.getPlayer();
        final Map<String, Component> placeholders = Map.of(
                "%world_name%", Component.text(this.worldContext.getName()),
                "%world_colored_display_name%", this.worldContext.getColoredDisplayName(),
                "%world_display_name%", Component.text(this.worldContext.getDisplayName()),
                "%world_environment%", Component.text(this.worldContext.getEnvironment().toString()),
                "%world_type%", Component.text(this.worldContext.getType().toString()),
                "%world_color%", Component.text(this.worldContext.getColor().asHexString()),
                "%world_icon%", Component.text(this.worldContext.getIcon().name()),
                "%world_group%", Component.text(this.worldContext.getGroupId()),
                "%world_group_display_name%", this.worldContext.getGroup() == null
                        ? Component.text("-") : this.worldContext.getGroup().getColoredDisplayName()
        );

        return new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, meta -> {
                    meta.displayName(this.replace(this.localizationManager.resolveComponent(player, name), placeholders));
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

    private void openParent() {
        final Player player = super.getPlayer();
        player.getScheduler().run(this.plugin, task -> {
            if (!player.isOnline()) {
                return;
            }

            final InventoryType type = player.getOpenInventory().getTopInventory().getType();
            if (player.getOpenInventory().getTopInventory() == this.getInventory()
                    || type == InventoryType.CRAFTING || type == InventoryType.CREATIVE) {
                player.openInventory(this.parent.getInventory());
            }
        }, null);
    }

}
