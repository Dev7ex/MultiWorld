package com.dev7ex.multiworld.api.localization;

import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

@Getter(AccessLevel.PUBLIC)
public enum WorldLocalizationEntry {

    // /world backup clear
    COMMAND_WORLD_BACKUP_CLEAR_USAGE,
    COMMAND_WORLD_BACKUP_CLEAR_STARTING,
    COMMAND_WORLD_BACKUP_CLEAR_CANCELLED,
    COMMAND_WORLD_BACKUP_CLEAR_FINISHING,

    // /world backup create
    COMMAND_WORLD_BACKUP_CREATE_USAGE,
    COMMAND_WORLD_BACKUP_CREATE_STARTING,
    COMMAND_WORLD_BACKUP_CREATE_CANCELLED,
    COMMAND_WORLD_BACKUP_CREATE_FINISHING,
    COMMAND_WORLD_BACKUP_CREATE_FAILED,

    // /world backup delete
    COMMAND_WORLD_BACKUP_DELETE_USAGE,
    COMMAND_WORLD_BACKUP_DELETE_STARTING,
    COMMAND_WORLD_BACKUP_DELETE_CANCELLED,
    COMMAND_WORLD_BACKUP_DELETE_FINISHING,

    // /world backup help
    COMMAND_WORLD_BACKUP_HELP,
    COMMAND_WORLD_BACKUP_HELP_USAGE,

    // /world backup list
    COMMAND_WORLD_BACKUP_LIST_USAGE,
    COMMAND_WORLD_BACKUP_LIST_MESSAGE,

    // /world backup restore
    COMMAND_WORLD_BACKUP_RESTORE_USAGE,
    COMMAND_WORLD_BACKUP_RESTORE_STARTING,
    COMMAND_WORLD_BACKUP_RESTORE_CANCELLED,
    COMMAND_WORLD_BACKUP_RESTORE_FINISHING,
    COMMAND_WORLD_BACKUP_RESTORE_FAILED,

    // /world clone
    COMMAND_WORLD_CLONE_USAGE,
    COMMAND_WORLD_CLONE_STARTING,
    COMMAND_WORLD_CLONE_CANCELLED,
    COMMAND_WORLD_CLONE_FINISHING,

    // /world config
    COMMAND_WORLD_CONFIG_HELP,
    COMMAND_WORLD_CONFIG_HELP_USAGE,

    // /world config reload
    COMMAND_WORLD_CONFIG_RELOAD_USAGE,
    COMMAND_WORLD_CONFIG_RELOAD_STARTING,
    COMMAND_WORLD_CONFIG_RELOAD_FINISHING,

    // /world create
    COMMAND_WORLD_CREATE_USAGE,
    COMMAND_WORLD_CREATE_STARTING,
    COMMAND_WORLD_CREATE_CANCELLED,
    COMMAND_WORLD_CREATE_FINISHING,
    COMMAND_WORLD_CREATE_FAILED,
    COMMAND_WORLD_CREATE_DUPLICATE_PARAMETER("command.world.create.duplicate-parameter"),
    COMMAND_WORLD_CREATE_UNKNOWN_PARAMETER("command.world.create.unknown-parameter"),
    COMMAND_WORLD_CREATE_INVALID_PARAMETER_VALUE("command.world.create.invalid-parameter-value"),
    COMMAND_WORLD_CREATE_INVALID_GENERATOR("command.world.create.invalid-generator"),

    // /world debug
    COMMAND_WORLD_DEBUG_USAGE,
    COMMAND_WORLD_DEBUG_ENABLED(),
    COMMAND_WORLD_DEBUG_DISABLED(),

    COMMAND_WORLD_CONFIRM_USAGE("command.world.confirm.usage"),
    COMMAND_WORLD_CONFIRM_REQUEST_NOT_FOUND("command.world.confirm.request-not-found"),
    COMMAND_WORLD_CONFIRM_REQUEST_AMBIGUOUS("command.world.confirm.request-ambiguous"),
    COMMAND_WORLD_CONFIRM_INVALID_TOKEN("command.world.confirm.invalid-token"),
    COMMAND_WORLD_CONFIRM_REQUEST_STARTING("command.world.confirm.request-starting"),
    COMMAND_WORLD_CONFIRM_REQUEST_EXPIRED("command.world.confirm.request-expired"),
    COMMAND_WORLD_CONFIRM_REQUEST_CANCELLED("command.world.confirm.request-cancelled"),
    COMMAND_WORLD_CONFIRM_SUCCESSFULLY_CONFIRMED("command.world.confirm.successfully-confirmed"),


    COMMAND_WORLD_DELETE_USAGE,
    COMMAND_WORLD_DELETE_STARTING,
    COMMAND_WORLD_DELETE_CANCELLED,
    COMMAND_WORLD_DELETE_FINISHING,
    COMMAND_WORLD_DELETE_FAILED,

    COMMAND_WORLD_DENY_USAGE("command.world.deny.usage"),
    COMMAND_WORLD_DENY_REQUEST_NOT_FOUND("command.world.deny.request-not-found"),
    COMMAND_WORLD_DENY_REQUEST_AMBIGUOUS("command.world.deny.request-ambiguous"),
    COMMAND_WORLD_DENY_INVALID_TOKEN("command.world.deny.invalid-token"),
    COMMAND_WORLD_DENY_SUCCESSFULLY_DENIED("command.world.deny.successfully-denied"),

    COMMAND_WORLD_FLAG_USAGE,

    COMMAND_WORLD_GAMERULE_USAGE,
    COMMAND_WORLD_GAMERULE_SUCCESSFULLY_SET("command.world.gamerule.successfully-set"),

    COMMAND_WORLD_GENERATOR_HELP,
    COMMAND_WORLD_GENERATOR_HELP_USAGE,

    COMMAND_WORLD_GENERATOR_INFO_USAGE,

    COMMAND_WORLD_GENERATOR_INFO_MESSAGE,

    COMMAND_WORLD_GENERATOR_LIST_MESSAGE("command.world.generator.list.message"),
    COMMAND_WORLD_GENERATOR_LIST_ENTRY,

    COMMAND_WORLD_GROUP_CREATE_USAGE,
    COMMAND_WORLD_GROUP_CREATE_SUCCESSFULLY_CREATED("command.world.group.create.successfully-created"),

    COMMAND_WORLD_GROUP_DELETE_USAGE,

    COMMAND_WORLD_GROUP_EDIT_USAGE,

    COMMAND_WORLD_GROUP_GUI_USAGE,

    COMMAND_WORLD_GROUP_HELP,
    COMMAND_WORLD_GROUP_HELP_USAGE,

    COMMAND_WORLD_GROUP_LIST_USAGE,
    COMMAND_WORLD_GROUP_LIST_MESSAGE,

    COMMAND_WORLD_GUI_USAGE,

    COMMAND_WORLD_HELP,
    COMMAND_WORLD_HELP_USAGE,

    COMMAND_WORLD_IMPORT_USAGE,

    COMMAND_WORLD_INFO_USAGE,

    COMMAND_WORLD_LANGUAGE_HELP,

    COMMAND_WORLD_LANGUAGE_INFO_USAGE,

    COMMAND_WORLD_LANGUAGE_LIST_USAGE,
    COMMAND_WORLD_LANGUAGE_LIST_MESSAGE,

    COMMAND_WORLD_LINK_USAGE,

    COMMAND_WORLD_LIST_USAGE("command.world.list.usage"),
    COMMAND_WORLD_LIST_MESSAGE("command.world.list.message"),
    COMMAND_WORLD_LIST_EMPTY("command.world.list.empty"),
    COMMAND_WORLD_LIST_SEPARATOR("command.world.list.separator"),
    COMMAND_WORLD_LIST_STATUS_LOADED("command.world.list.status-loaded"),
    COMMAND_WORLD_LIST_STATUS_UNLOADED("command.world.list.status-unloaded"),
    COMMAND_WORLD_LIST_HOVER("command.world.list.hover"),
    COMMAND_WORLD_LIST_HOVER_CURRENT_WORLD("command.world.list.hover-current-world"),
    COMMAND_WORLD_LIST_HOVER_TELEPORT("command.world.list.hover-teleport"),

    COMMAND_WORLD_LOAD_USAGE,
    COMMAND_WORLD_LOAD_STARTING,
    COMMAND_WORLD_LOAD_FINISHING,
    COMMAND_WORLD_LOAD_FAILED,

    COMMAND_WORLD_SETSPAWN_USAGE,
    COMMAND_WORLD_SETSPAWN_SUCCESSFULLY_SET("command.world.setspawn.successfully-set"),

    COMMAND_WORLD_TELEPORT_USAGE_ADMIN,
    COMMAND_WORLD_TELEPORT_USAGE_USER,

    COMMAND_WORLD_UNLOAD_USAGE,
    COMMAND_WORLD_UNLOAD_STARTING,
    COMMAND_WORLD_UNLOAD_FINISHING,
    COMMAND_WORLD_UNLOAD_FAILED,

    COMMAND_WORLD_USER_HELP,

    COMMAND_WORLD_USER_INFO_USAGE,

    COMMAND_WORLD_VERSION_CHECK_USAGE,

    COMMAND_WORLD_VERSION_HELP,
    COMMAND_WORLD_VERSION_HELP_USAGE,

    COMMAND_WORLD_VERSION_INFO_USAGE,
    COMMAND_WORLD_VERSION_INFO_MESSAGE,

    COMMAND_WORLD_VERSION_REPORT_USAGE,

    COMMAND_WORLD_WHITELIST_ADD_USAGE,

    COMMAND_WORLD_WHITELIST_DISABLE_USAGE,

    COMMAND_WORLD_WHITELIST_ENABLE_USAGE,

    COMMAND_WORLD_WHITELIST_HELP,

    COMMAND_WORLD_WHITELIST_LIST_USAGE,

    COMMAND_WORLD_WHITELIST_REMOVE_USAGE,

    COMMAND_WORLDS_USAGE,

    NO_PERMISSION,
    NO_CONSOLE_COMMAND,
    NO_PLAYER_COMMAND,
    NO_PLAYER_FOUND,

    TIME_FORMAT("time-format"),

    HEADER,
    FOOTER,

    // MESSAGE START
    MESSAGE_NO_PERMISSION("message.no-permission"),

    MESSAGE_NO_CONSOLE_COMMAND("message.no-console-command"),

    MESSAGE_NO_PLAYER_COMMAND("message.no-player-command"),

    MESSAGE_NO_PLAYER_FOUND("message.no-player-found"),

    MESSAGE_CHUNK_UNLOAD_STARTING,
    MESSAGE_CHUNK_UNLOAD_FINISHING,

    MESSAGE_LAYOUT_HEADER("message.layout.header"),

    MESSAGE_LAYOUT_FOOTER("message.layout.header"),

    MESSAGE_PAGINATION_INDICATOR("message.pagination.indicator"),

    MESSAGE_PAGINATION_PREVIOUS("message.pagination.previous"),

    MESSAGE_PAGINATION_NEXT("message.pagination.next"),

    MESSAGE_PAGINATION_GOTO("message.pagination.goto"),

    MESSAGE_PAGINATION_NOT_FOUND("message.pagination.not-found"),

    MESSAGE_PAGINATION_OUT_OF_RANGE("message.pagination.out-of-range"),

    MESSAGE_WORLD_BACKUP_CREATION_DELAY("message.world.backup.creation-delay"),
    MESSAGE_WORLD_BACKUP_NO_ENTRIES("message.world.backup.no-entries"),
    MESSAGE_WORLD_BACKUP_NOT_EXISTS("message.world.backup.not-exists"),
    MESSAGE_WORLD_BACKUP_IN_PROGRESS("message.world.backup.in-progress"),

    MESSAGE_WORLD_FLAG_SUCCESSFULLY_SET("message.world.flag.successfully-set"),

    MESSAGE_WORLD_GAMERULE_NOT_EXISTS("message.world.gamerule.not-exists"),
    MESSAGE_WORLD_GAMERULE_INVALID_VALUE("message.world.gamerule.invalid-value"),


    MESSAGE_WORLD_GROUP_ALREADY_EXISTS_NAME("message.world.group.already-exists.name"),
    MESSAGE_WORLD_GROUP_ALREADY_EXISTS_ID("message.world.group.already-exists.id"),

    MESSAGE_WORLD_GROUP_DELETE_PROTECTED("message.world.group.delete-protected"),

    MESSAGE_WORLD_GROUP_NOT_EXISTS_NAME("message.world.group.not-exists.name"),
    MESSAGE_WORLD_GROUP_NOT_EXISTS_ID("message.world.group.not-exists.id"),

    MESSAGE_WORLD_ALREADY_EXISTS("message.world.already-exists"),

    MESSAGE_WORLD_ALREADY_LOADED("message.world.already-loaded"),

    MESSAGE_WORLD_DELETE_PROTECTED("message.world.delete-protected"),

    MESSAGE_WORLD_DIRECTORY_NOT_FOUND("message.world.directory-not-found"),

    MESSAGE_WORLD_ENVIRONMENT_INVALID("message.world.environment-invalid"),

    MESSAGE_WORLD_GENERATOR_INVALID("message.world.generator-invalid"),

    MESSAGE_WORLD_NOT_EXISTS("message.world.not-exists"),

    MESSAGE_WORLD_NOT_LOADED("message.world.not-loaded"),

    MESSAGE_WORLD_INVALID_SEED("message.world.invalid-seed"),

    MESSAGE_WORLD_INVALID_TYPE("message.world.invalid-type"),

    MESSAGE_WORLD_UNLOAD_PROTECTED("message.world.unload-protected"),
    MESSAGE_WORLD_RUNTIME_UNSUPPORTED("message.world.runtime-unsupported"),
    MESSAGE_WORLD_RESTART_REQUIRED("message.world.restart-required"),
    MESSAGE_WORLD_NAME_INVALID("message.world.name-invalid"),
    MESSAGE_WORLD_DIRECTORY_EXISTS("message.world.directory-exists"),

    MESSAGE_WORLD_WHITELIST_BLOCKED("message.world.whitelist-blocked"),

    FORMAT_DATE("format.date"),

    FORMAT_DATE_TIME("format.date-time"),

    FORMAT_TIME("format.time"),

    MESSAGE_VALIDATION_INVALID_NUMBER("message.validation.invalid-number"),
    MESSAGE_VALIDATION_INVALID_BOOLEAN("message.validation.invalid-boolean"),
    MESSAGE_VALIDATION_INVALID_SELECTOR("message.validation.invalid-selector"),
    // MESSAGE STOP

    // INVENTORY WORLD MAIN ADMIN START
    INVENTORY_WORLD_MAIN_ADMIN_TITLE("inventory.world.main.admin.title"),

    INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_NAME("inventory.world.main.admin.item.world.name"),

    INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_LORE("inventory.world.main.admin.item.world.lore"),

    INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_NAME("inventory.world.main.admin.item.create-world.name"),

    INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_LORE("inventory.world.main.admin.item.create-world.lore"),

    INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_NAME("inventory.world.main.admin.item.import-world.name"),

    INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_LORE("inventory.world.main.admin.item.import-world.lore"),
    // INVENTORY WORLD MAIN ADMIN STOP

    // ITEM START
    ITEM_NAVIGATION_CLOSE_NAME("item.navigation-close.name"),

    ITEM_NAVIGATION_CLOSE_LORE("item.navigation-close.lore"),

    ITEM_NAVIGATION_PREVIOUS_NAME("item.navigation-previous.name"),

    ITEM_NAVIGATION_PREVIOUS_LORE("item.navigation-previous.lore"),

    ITEM_NAVIGATION_NEXT_NAME("item.navigation-next.name"),

    ITEM_NAVIGATION_NEXT_LORE("item.navigation-next.lore"),

    ITEM_NAVIGATION_OVERVIEW_NAME("item.navigation-overview.name"),

    ITEM_NAVIGATION_OVERVIEW_LORE("item.navigation-overview.lore");
    // ITEM STOP

    private final String key;

    WorldLocalizationEntry() {
        this.key = this.name().toLowerCase().replace("_", ".");
    }

    WorldLocalizationEntry(@NotNull final String key) {
        this.key = key;
    }

    public String getKeyForPage(final int page) {
        return this.key + "." + page;
    }

}