package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldSettingsMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.inventory.menu.world.backup.DefaultWorldBackupMainMenu;
import com.dev7ex.multiworld.inventory.menu.world.user.DefaultWorldUserSelectMenu;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldSettingsMenu extends AbstractWorldContextMenu implements WorldSettingsMenu {

    public DefaultWorldSettingsMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 6);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.info(4, this.context.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_OVERVIEW_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_OVERVIEW_LORE, Map.of(
                        "%world_name%", Component.text(this.context.getName()),
                        "%world_colored_display_name%", this.context.getColoredDisplayName(),
                        "%world_display_name%", Component.text(this.context.getDisplayName()),
                        "%world_environment%", Component.text(this.context.getEnvironment().name()),
                        "%world_type%", Component.text(this.context.getType().name()),
                        "%generator%", Component.text(this.context.getGeneratorName() == null || this.context.getGeneratorName().isBlank() ? "-" : this.context.getGeneratorName()),
                        "%world_color%", Component.text(this.context.getColor().asHexString()),
                        "%world_icon%", Component.text(this.context.getIcon().name()),
                        "%world_group%", Component.text(this.context.getGroupId()),
                        "%world_group_display_name%", this.context.getGroup() == null ? Component.text("-") : this.context.getGroup().getColoredDisplayName()));
        this.action(10, Material.NAME_TAG, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_APPEARANCE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_APPEARANCE_LORE,
                MultiWorldPermission.GUI_WORLD_APPEARANCE, Map.of(), () -> this.open(() -> new DefaultWorldAppearanceMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_APPEARANCE_TITLE), this, this.context)));
        this.action(12, Material.COMPARATOR, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_LORE, MultiWorldPermission.GUI_WORLD_FLAGS,
                Map.of(), () -> this.open(() -> new com.dev7ex.multiworld.inventory.menu.world.flag.DefaultWorldFlagSelectMenu(
                        this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_FLAG_TITLE), this, this.context)));
        if (this.context.isLoaded()) {
            // Preserve access to native runtime settings for administrators without flag-menu permission.
            if (!this.allowed(MultiWorldPermission.GUI_WORLD_FLAGS)) {
                this.action(12, Material.COMPARATOR, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_RUNTIME_NAME,
                        WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_RUNTIME_LORE, MultiWorldPermission.GUI_WORLD_RUNTIME,
                        Map.of(), () -> this.open(() -> new DefaultWorldRuntimeMenu(this.viewer,
                                this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_TITLE), this, this.context)));
            }
            this.action(14, Material.REPEATING_COMMAND_BLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_GAMERULES_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_GAMERULES_LORE,
                    MultiWorldPermission.COMMAND_WORLD_GAMERULE, Map.of(), () -> this.open(() -> new DefaultWorldGameRuleMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_TITLE), this, this.context)));
            this.action(16, Material.RECOVERY_COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_SPAWN_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_SPAWN_LORE,
                    MultiWorldPermission.COMMAND_WORLD_SETSPAWN, Map.of(), () -> this.open(() -> new DefaultWorldSpawnMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_TITLE), this, this.context)));
            this.action(19, Material.CLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_TIME_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_TIME_LORE,
                    MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.open(() -> new DefaultWorldTimeMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_TITLE), this, this.context)));
            this.action(21, Material.FILLED_MAP, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_BORDER_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_BORDER_LORE,
                    MultiWorldPermission.GUI_WORLD_BORDER, Map.of(), () -> this.open(() -> new DefaultWorldBorderMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_TITLE), this, this.context)));
            this.action(23, Material.PLAYER_HEAD, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_USERS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_USERS_LORE,
                    MultiWorldPermission.COMMAND_WORLD_TELEPORT, Map.of(), () -> this.open(() -> new DefaultWorldUserSelectMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_TITLE), this, this.context, 1)));
        }
        this.action(25, Material.BOOKSHELF, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_GROUP_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_GROUP_LORE,
                MultiWorldPermission.GUI_WORLD_GROUP_ASSIGN, Map.of(), () -> this.open(() -> new DefaultWorldGroupSelectMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GROUP_TITLE), this, this.context)));
        this.action(28, Material.CHEST, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_BACKUPS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_BACKUPS_LORE,
                MultiWorldPermission.COMMAND_WORLD_BACKUP_LIST, Map.of(), () -> this.open(() -> new DefaultWorldBackupMainMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_TITLE), this, this.context, 1)));
        this.action(30, Material.SPYGLASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_STATISTICS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_STATISTICS_LORE,
                MultiWorldPermission.GUI_WORLD_STATS, Map.of(), () -> this.open(() -> new DefaultWorldStatisticsMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATISTICS_TITLE), this, this.context)));
        this.action(32, Material.ENDER_PEARL, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_TELEPORT_WORLD_NAME, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_TELEPORT_WORLD_LORE,
                MultiWorldPermission.COMMAND_WORLD_TELEPORT, Map.of(), () -> this.command(MultiWorldPermission.COMMAND_WORLD_TELEPORT, "world teleport " + this.context.getName()));
        if (this.context.isLoaded()) {
            this.action(34, Material.RED_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_UNLOAD_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_UNLOAD_LORE,
                    MultiWorldPermission.COMMAND_WORLD_UNLOAD, Map.of(), () -> this.open(() -> new DefaultWorldDangerMenu(this.viewer,
                            this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_DANGER_TITLE), this, this.context, false)));
        } else {
            this.action(34, Material.LIME_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_LOAD_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_LOAD_LORE,
                    MultiWorldPermission.COMMAND_WORLD_LOAD, Map.of(), () -> this.command(MultiWorldPermission.COMMAND_WORLD_LOAD, "world load " + this.context.getName()));
        }
        this.action(37, Material.OAK_SIGN, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_INFORMATION_NAME, WorldLocalizationEntry.INVENTORY_WORLD_SETTINGS_ITEM_INFORMATION_LORE,
                MultiWorldPermission.COMMAND_WORLD_INFO, Map.of(), () -> this.command(MultiWorldPermission.COMMAND_WORLD_INFO, "world info " + this.context.getName()));
        this.action(39, Material.ENDER_CHEST, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_INVENTORY_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_INVENTORY_LORE,
                MultiWorldPermission.GUI_WORLD_INVENTORY_VIEW, Map.of(), () -> this.open(() -> new DefaultWorldInventoryStatusMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_INVENTORY_TITLE), this, this.context)));
        this.action(40, Material.PAPER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_WHITELIST_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_WHITELIST_LORE,
                MultiWorldPermission.COMMAND_WORLD_WHITELIST_LIST, Map.of(), () -> this.open(() -> new DefaultWorldAccessMenu(this.viewer,
                        this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_WHITELIST_TITLE), this, this.context, true)));
        this.action(41, Material.BOOK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_BLACKLIST_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_BLACKLIST_LORE,
                MultiWorldPermission.COMMAND_WORLD_BLACKLIST_LIST, Map.of(), () -> this.open(() -> new DefaultWorldAccessMenu(this.viewer,
                        this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_BLACKLIST_TITLE), this, this.context, false)));
        this.action(43, Material.BARRIER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_DELETE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_DELETE_LORE,
                MultiWorldPermission.COMMAND_WORLD_DELETE, Map.of(), () -> this.open(() -> new DefaultWorldDangerMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_DANGER_TITLE), this, this.context, true)));

    }

    @Override
    public void populateClickableItems(@NotNull final Player player) {
        this.onUpdate();
    }

    /** Compatibility entry point for existing menus; resolve the internal user. */
    public DefaultWorldSettingsMenu(@NotNull final Player player, @NotNull final Component title,
                                    @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        this(com.dev7ex.multiworld.MultiWorldPlugin.getInstance().getUserRegistry().find(player.getUniqueId())
                .filter(WorldUser.class::isInstance).map(WorldUser.class::cast)
                .orElseThrow(() -> new IllegalStateException("World user is not registered")), title, parent, context);
    }

}
