package com.dev7ex.multiworld.api.localization;

import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * Defines the localization keys used by MultiWorld.
 *
 * <p>Keys correspond to paths in the language files and remain independent
 * of the enum constant names. Paginated entries can be addressed using
 * {@link #getKeyForPage(int)}.</p>
 *
 * @author Dev7ex
 * @since 27.12.2026
 */
@Getter(AccessLevel.PUBLIC)
public enum WorldLocalizationEntry {

    // ========================================================================
    // COMMAND LOCALIZATION
    // ========================================================================

    // /world backup clear
    COMMAND_WORLD_BACKUP_CLEAR_USAGE("command.world.backup.clear.usage"),
    COMMAND_WORLD_BACKUP_CLEAR_STARTING("command.world.backup.clear.starting"),
    COMMAND_WORLD_BACKUP_CLEAR_CANCELLED("command.world.backup.clear.cancelled"),
    COMMAND_WORLD_BACKUP_CLEAR_FINISHING("command.world.backup.clear.finishing"),

    // /world backup create
    COMMAND_WORLD_BACKUP_CREATE_USAGE("command.world.backup.create.usage"),
    COMMAND_WORLD_BACKUP_CREATE_STARTING("command.world.backup.create.starting"),
    COMMAND_WORLD_BACKUP_CREATE_CANCELLED("command.world.backup.create.cancelled"),
    COMMAND_WORLD_BACKUP_CREATE_FINISHING("command.world.backup.create.finishing"),
    COMMAND_WORLD_BACKUP_CREATE_FAILED("command.world.backup.create.failed"),

    // /world backup delete
    COMMAND_WORLD_BACKUP_DELETE_USAGE("command.world.backup.delete.usage"),
    COMMAND_WORLD_BACKUP_DELETE_STARTING("command.world.backup.delete.starting"),
    COMMAND_WORLD_BACKUP_DELETE_CANCELLED("command.world.backup.delete.cancelled"),
    COMMAND_WORLD_BACKUP_DELETE_FINISHING("command.world.backup.delete.finishing"),

    // /world backup help
    COMMAND_WORLD_BACKUP_HELP_USAGE("command.world.backup.help.usage"),
    COMMAND_WORLD_BACKUP_HELP("command.world.backup.help"),

    // /world backup list
    COMMAND_WORLD_BACKUP_LIST_USAGE("command.world.backup.list.usage"),
    COMMAND_WORLD_BACKUP_LIST_MESSAGE("command.world.backup.list.message"),

    // /world backup restore
    COMMAND_WORLD_BACKUP_RESTORE_USAGE("command.world.backup.restore.usage"),
    COMMAND_WORLD_BACKUP_RESTORE_STARTING("command.world.backup.restore.starting"),
    COMMAND_WORLD_BACKUP_RESTORE_CANCELLED("command.world.backup.restore.cancelled"),
    COMMAND_WORLD_BACKUP_RESTORE_FINISHING("command.world.backup.restore.finishing"),
    COMMAND_WORLD_BACKUP_RESTORE_FAILED("command.world.backup.restore.failed"),

    // /world blacklist add
    COMMAND_WORLD_BLACKLIST_ADD_USAGE("command.world.blacklist.add.usage"),
    COMMAND_WORLD_BLACKLIST_ADD_ALREADY_ADDED("command.world.blacklist.add.already-added"),
    COMMAND_WORLD_BLACKLIST_ADD_CANCELLED("command.world.blacklist.add.cancelled"),
    COMMAND_WORLD_BLACKLIST_ADD_SUCCESSFULLY_ADDED("command.world.blacklist.add.successfully-added"),

    // /world blacklist disable
    COMMAND_WORLD_BLACKLIST_DISABLE_USAGE("command.world.blacklist.disable.usage"),
    COMMAND_WORLD_BLACKLIST_DISABLE_ALREADY_DISABLED("command.world.blacklist.disable.already-disabled"),
    COMMAND_WORLD_BLACKLIST_DISABLE_CANCELLED("command.world.blacklist.disable.cancelled"),
    COMMAND_WORLD_BLACKLIST_DISABLE_SUCCESSFULLY_DISABLED("command.world.blacklist.disable.successfully-disabled"),

    // /world blacklist enable
    COMMAND_WORLD_BLACKLIST_ENABLE_USAGE("command.world.blacklist.enable.usage"),
    COMMAND_WORLD_BLACKLIST_ENABLE_ALREADY_ENABLED("command.world.blacklist.enable.already-enabled"),
    COMMAND_WORLD_BLACKLIST_ENABLE_CANCELLED("command.world.blacklist.enable.cancelled"),
    COMMAND_WORLD_BLACKLIST_ENABLE_SUCCESSFULLY_ENABLED("command.world.blacklist.enable.successfully-enabled"),

    // /world blacklist help
    COMMAND_WORLD_BLACKLIST_HELP("command.world.blacklist.help"),

    // /world blacklist list
    COMMAND_WORLD_BLACKLIST_LIST_USAGE("command.world.blacklist.list.usage"),
    COMMAND_WORLD_BLACKLIST_LIST_MESSAGE("command.world.blacklist.list.message"),

    // /world blacklist remove
    COMMAND_WORLD_BLACKLIST_REMOVE_USAGE("command.world.blacklist.remove.usage"),
    COMMAND_WORLD_BLACKLIST_REMOVE_ALREADY_REMOVED("command.world.blacklist.remove.already-removed"),
    COMMAND_WORLD_BLACKLIST_REMOVE_CANCELLED("command.world.blacklist.remove.cancelled"),
    COMMAND_WORLD_BLACKLIST_REMOVE_SUCCESSFULLY_REMOVED("command.world.blacklist.remove.successfully-removed"),

    // /world clone
    COMMAND_WORLD_CLONE_USAGE("command.world.clone.usage"),
    COMMAND_WORLD_CLONE_STARTING("command.world.clone.starting"),
    COMMAND_WORLD_CLONE_CANCELLED("command.world.clone.cancelled"),
    COMMAND_WORLD_CLONE_FINISHING("command.world.clone.finishing"),

    // /world config help
    COMMAND_WORLD_CONFIG_HELP_USAGE("command.world.config.help.usage"),
    COMMAND_WORLD_CONFIG_HELP("command.world.config.help"),

    // /world config reload
    COMMAND_WORLD_CONFIG_RELOAD_USAGE("command.world.config.reload.usage"),
    COMMAND_WORLD_CONFIG_RELOAD_STARTING("command.world.config.reload.starting"),
    COMMAND_WORLD_CONFIG_RELOAD_FINISHING("command.world.config.reload.finishing"),

    // /world confirm
    COMMAND_WORLD_CONFIRM_USAGE("command.world.confirm.usage"),
    COMMAND_WORLD_CONFIRM_INVALID_TOKEN("command.world.confirm.invalid-token"),
    COMMAND_WORLD_CONFIRM_REQUEST_AMBIGUOUS("command.world.confirm.request-ambiguous"),
    COMMAND_WORLD_CONFIRM_REQUEST_CANCELLED("command.world.confirm.request-cancelled"),
    COMMAND_WORLD_CONFIRM_REQUEST_EXPIRED("command.world.confirm.request-expired"),
    COMMAND_WORLD_CONFIRM_REQUEST_NOT_FOUND("command.world.confirm.request-not-found"),
    COMMAND_WORLD_CONFIRM_REQUEST_STARTING("command.world.confirm.request-starting"),
    COMMAND_WORLD_CONFIRM_SUCCESSFULLY_CONFIRMED("command.world.confirm.successfully-confirmed"),

    // /world create
    COMMAND_WORLD_CREATE_USAGE("command.world.create.usage"),
    COMMAND_WORLD_CREATE_STARTING("command.world.create.starting"),
    COMMAND_WORLD_CREATE_CANCELLED("command.world.create.cancelled"),
    COMMAND_WORLD_CREATE_FINISHING("command.world.create.finishing"),
    COMMAND_WORLD_CREATE_FAILED("command.world.create.failed"),
    COMMAND_WORLD_CREATE_DUPLICATE_PARAMETER("command.world.create.duplicate-parameter"),
    COMMAND_WORLD_CREATE_INVALID_GENERATOR("command.world.create.invalid-generator"),
    COMMAND_WORLD_CREATE_INVALID_PARAMETER_VALUE("command.world.create.invalid-parameter-value"),
    COMMAND_WORLD_CREATE_UNKNOWN_PARAMETER("command.world.create.unknown-parameter"),

    // /world debug
    COMMAND_WORLD_DEBUG_USAGE("command.world.debug.usage"),
    COMMAND_WORLD_DEBUG_DISABLED("command.world.debug.disabled"),
    COMMAND_WORLD_DEBUG_ENABLED("command.world.debug.enabled"),

    // /world delete
    COMMAND_WORLD_DELETE_USAGE("command.world.delete.usage"),
    COMMAND_WORLD_DELETE_STARTING("command.world.delete.starting"),
    COMMAND_WORLD_DELETE_CANCELLED("command.world.delete.cancelled"),
    COMMAND_WORLD_DELETE_FINISHING("command.world.delete.finishing"),
    COMMAND_WORLD_DELETE_FAILED("command.world.delete.failed"),

    // /world deny
    COMMAND_WORLD_DENY_USAGE("command.world.deny.usage"),
    COMMAND_WORLD_DENY_INVALID_TOKEN("command.world.deny.invalid-token"),
    COMMAND_WORLD_DENY_REQUEST_AMBIGUOUS("command.world.deny.request-ambiguous"),
    COMMAND_WORLD_DENY_REQUEST_NOT_FOUND("command.world.deny.request-not-found"),
    COMMAND_WORLD_DENY_SUCCESSFULLY_DENIED("command.world.deny.successfully-denied"),

    // /world flag
    COMMAND_WORLD_FLAG_USAGE("command.world.flag.usage"),

    // /world gamerule
    COMMAND_WORLD_GAMERULE_USAGE("command.world.gamerule.usage"),
    COMMAND_WORLD_GAMERULE_SUCCESSFULLY_SET("command.world.gamerule.successfully-set"),

    // /world generator help
    COMMAND_WORLD_GENERATOR_HELP_USAGE("command.world.generator.help.usage"),
    COMMAND_WORLD_GENERATOR_HELP("command.world.generator.help"),

    // /world generator info
    COMMAND_WORLD_GENERATOR_INFO_USAGE("command.world.generator.info.usage"),
    COMMAND_WORLD_GENERATOR_INFO_MESSAGE("command.world.generator.info.message"),

    // /world generator list
    COMMAND_WORLD_GENERATOR_LIST_USAGE("command.world.generator.list.usage"),
    COMMAND_WORLD_GENERATOR_LIST_MESSAGE("command.world.generator.list.message"),
    COMMAND_WORLD_GENERATOR_LIST_ENTRY("command.world.generator.list.entry"),
    COMMAND_WORLD_GENERATOR_LIST_PAGINATION("command.world.generator.list.pagination"),

    // /world group create
    COMMAND_WORLD_GROUP_CREATE_USAGE("command.world.group.create.usage"),
    COMMAND_WORLD_GROUP_CREATE_CANCELLED("command.world.group.create.cancelled"),
    COMMAND_WORLD_GROUP_CREATE_FAILED("command.world.group.create.failed"),
    COMMAND_WORLD_GROUP_CREATE_INVALID_CREATOR_NAME("command.world.group.create.invalid-creator-name"),
    COMMAND_WORLD_GROUP_CREATE_INVALID_PROPERTY("command.world.group.create.invalid-property"),
    COMMAND_WORLD_GROUP_CREATE_INVALID_PROPERTY_VALUE("command.world.group.create.invalid-property-value"),
    COMMAND_WORLD_GROUP_CREATE_PARENT_NOT_FOUND("command.world.group.create.parent-not-found"),
    COMMAND_WORLD_GROUP_CREATE_SUCCESSFULLY_CREATED("command.world.group.create.successfully-created"),

    // /world group delete
    COMMAND_WORLD_GROUP_DELETE_USAGE("command.world.group.delete.usage"),
    COMMAND_WORLD_GROUP_DELETE_CANCELLED("command.world.group.delete.cancelled"),
    COMMAND_WORLD_GROUP_DELETE_DEFAULT_GROUP("command.world.group.delete.default-group"),
    COMMAND_WORLD_GROUP_DELETE_FAILED("command.world.group.delete.failed"),
    COMMAND_WORLD_GROUP_DELETE_HAS_SUB_GROUPS("command.world.group.delete.has-sub-groups"),
    COMMAND_WORLD_GROUP_DELETE_NOT_EMPTY("command.world.group.delete.not-empty"),
    COMMAND_WORLD_GROUP_DELETE_NOT_FOUND("command.world.group.delete.not-found"),
    COMMAND_WORLD_GROUP_DELETE_SUCCESSFULLY_DELETED("command.world.group.delete.successfully-deleted"),

    // /world group edit
    COMMAND_WORLD_GROUP_EDIT_USAGE("command.world.group.edit.usage"),

    // /world group gui
    COMMAND_WORLD_GROUP_GUI_USAGE("command.world.group.gui.usage"),

    // /world group help
    COMMAND_WORLD_GROUP_HELP_USAGE("command.world.group.help.usage"),
    COMMAND_WORLD_GROUP_HELP("command.world.group.help"),

    // /world group info
    COMMAND_WORLD_GROUP_INFO_USAGE("command.world.group.info.usage"),
    COMMAND_WORLD_GROUP_INFO_MESSAGE("command.world.group.info.message"),
    COMMAND_WORLD_GROUP_INFO_NONE("command.world.group.info.none"),
    COMMAND_WORLD_GROUP_INFO_NOT_FOUND("command.world.group.info.not-found"),
    COMMAND_WORLD_GROUP_INFO_SEPARATOR("command.world.group.info.separator"),

    // /world group list
    COMMAND_WORLD_GROUP_LIST_USAGE("command.world.group.list.usage"),
    COMMAND_WORLD_GROUP_LIST_MESSAGE("command.world.group.list.message"),
    COMMAND_WORLD_GROUP_LIST_ENTRY("command.world.group.list.entry"),
    COMMAND_WORLD_GROUP_LIST_PAGINATION("command.world.group.list.pagination"),

    // /world group modify
    COMMAND_WORLD_GROUP_MODIFY_USAGE("command.world.group.modify.usage"),
    COMMAND_WORLD_GROUP_MODIFY_INVALID_PROPERTY("command.world.group.modify.invalid-property"),
    COMMAND_WORLD_GROUP_MODIFY_DUPLICATE_PROPERTY("command.world.group.modify.duplicate-property"),
    COMMAND_WORLD_GROUP_MODIFY_INVALID_PROPERTY_VALUE("command.world.group.modify.invalid-property-value"),
    COMMAND_WORLD_GROUP_MODIFY_NOT_FOUND("command.world.group.modify.not-found"),
    COMMAND_WORLD_GROUP_MODIFY_NAME_ALREADY_EXISTS("command.world.group.modify.name-already-exists"),
    COMMAND_WORLD_GROUP_MODIFY_DEFAULT_GROUP("command.world.group.modify.default-group"),
    COMMAND_WORLD_GROUP_MODIFY_PARENT_NOT_FOUND("command.world.group.modify.parent-not-found"),
    COMMAND_WORLD_GROUP_MODIFY_CIRCULAR_HIERARCHY("command.world.group.modify.circular-hierarchy"),
    COMMAND_WORLD_GROUP_MODIFY_FAILED("command.world.group.modify.failed"),
    COMMAND_WORLD_GROUP_MODIFY_CANCELLED("command.world.group.modify.cancelled"),
    COMMAND_WORLD_GROUP_MODIFY_SUCCESSFULLY_MODIFIED("command.world.group.modify.successfully-modified"),

    // /world gui
    COMMAND_WORLD_GUI_USAGE("command.world.gui.usage"),

    // /world help
    COMMAND_WORLD_HELP_USAGE("command.world.help.usage"),
    COMMAND_WORLD_HELP("command.world.help"),

    // /world import
    COMMAND_WORLD_IMPORT_USAGE("command.world.import.usage"),

    // /world info
    COMMAND_WORLD_INFO_USAGE("command.world.info.usage"),

    // /world language help
    COMMAND_WORLD_LANGUAGE_HELP_USAGE("command.world.language.help.usage"),
    COMMAND_WORLD_LANGUAGE_HELP("command.world.language.help"),

    // /world language info
    COMMAND_WORLD_LANGUAGE_INFO_USAGE("command.world.language.info.usage"),
    COMMAND_WORLD_LANGUAGE_INFO_MESSAGE("command.world.language.info.message"),

    // /world language list
    COMMAND_WORLD_LANGUAGE_LIST_USAGE("command.world.language.list.usage"),
    COMMAND_WORLD_LANGUAGE_LIST_MESSAGE("command.world.language.list.message"),

    // /world link
    COMMAND_WORLD_LINK_USAGE("command.world.link.usage"),

    // /world list
    COMMAND_WORLD_LIST_USAGE("command.world.list.usage"),
    COMMAND_WORLD_LIST_MESSAGE("command.world.list.message"),
    COMMAND_WORLD_LIST_EMPTY("command.world.list.empty"),
    COMMAND_WORLD_LIST_HOVER("command.world.list.hover"),
    COMMAND_WORLD_LIST_HOVER_CURRENT_WORLD("command.world.list.hover-current-world"),
    COMMAND_WORLD_LIST_HOVER_TELEPORT("command.world.list.hover-teleport"),
    COMMAND_WORLD_LIST_SEPARATOR("command.world.list.separator"),
    COMMAND_WORLD_LIST_STATUS_LOADED("command.world.list.status-loaded"),
    COMMAND_WORLD_LIST_STATUS_UNLOADED("command.world.list.status-unloaded"),

    // /world load
    COMMAND_WORLD_LOAD_USAGE("command.world.load.usage"),
    COMMAND_WORLD_LOAD_STARTING("command.world.load.starting"),
    COMMAND_WORLD_LOAD_FINISHING("command.world.load.finishing"),
    COMMAND_WORLD_LOAD_FAILED("command.world.load.failed"),

    // /world rename
    COMMAND_WORLD_RENAME_USAGE("command.world.rename.usage"),

    // /world setspawn
    COMMAND_WORLD_SETSPAWN_USAGE("command.world.setspawn.usage"),
    COMMAND_WORLD_SETSPAWN_SUCCESSFULLY_SET("command.world.setspawn.successfully-set"),

    // /world teleport
    COMMAND_WORLD_TELEPORT_FAILURE_SENDER_MISSING_PERMISSION("command.world.teleport.failure.sender.missing-permission"),
    COMMAND_WORLD_TELEPORT_FAILURE_TARGET_ALREADY_THERE("command.world.teleport.failure.target.already-there"),
    COMMAND_WORLD_TELEPORT_SUCCESS_SENDER_MULTIPLE("command.world.teleport.success.sender.multiple"),
    COMMAND_WORLD_TELEPORT_SUCCESS_SENDER_SELF("command.world.teleport.success.sender.self"),
    COMMAND_WORLD_TELEPORT_SUCCESS_SENDER_SINGLE("command.world.teleport.success.sender.single"),
    COMMAND_WORLD_TELEPORT_SUCCESS_TARGET_MULTIPLE("command.world.teleport.success.target.multiple"),
    COMMAND_WORLD_TELEPORT_SUCCESS_TARGET_SINGLE("command.world.teleport.success.target.single"),
    COMMAND_WORLD_TELEPORT_USAGE_ADMIN("command.world.teleport.usage.admin"),
    COMMAND_WORLD_TELEPORT_USAGE_USER("command.world.teleport.usage.user"),

    // /world unload
    COMMAND_WORLD_UNLOAD_USAGE("command.world.unload.usage"),
    COMMAND_WORLD_UNLOAD_STARTING("command.world.unload.starting"),
    COMMAND_WORLD_UNLOAD_FINISHING("command.world.unload.finishing"),
    COMMAND_WORLD_UNLOAD_FAILED("command.world.unload.failed"),

    // /world user help
    COMMAND_WORLD_USER_HELP("command.world.user.help"),

    // /world user info
    COMMAND_WORLD_USER_INFO_USAGE("command.world.user.info.usage"),

    // /world version check
    COMMAND_WORLD_VERSION_CHECK_USAGE("command.world.version.check.usage"),
    COMMAND_WORLD_VERSION_CHECK_MESSAGE("command.world.version.check.message"),

    // /world version help
    COMMAND_WORLD_VERSION_HELP_USAGE("command.world.version.help.usage"),
    COMMAND_WORLD_VERSION_HELP("command.world.version.help"),

    // /world version info
    COMMAND_WORLD_VERSION_INFO_USAGE("command.world.version.info.usage"),
    COMMAND_WORLD_VERSION_INFO_MESSAGE("command.world.version.info.message"),

    // /world version report
    COMMAND_WORLD_VERSION_REPORT_USAGE("command.world.version.report.usage"),

    // /world whitelist add
    COMMAND_WORLD_WHITELIST_ADD_USAGE("command.world.whitelist.add.usage"),

    // /world whitelist disable
    COMMAND_WORLD_WHITELIST_DISABLE_USAGE("command.world.whitelist.disable.usage"),

    // /world whitelist enable
    COMMAND_WORLD_WHITELIST_ENABLE_USAGE("command.world.whitelist.enable.usage"),

    // /world whitelist help
    COMMAND_WORLD_WHITELIST_HELP_USAGE("command.world.whitelist.help.usage"),
    COMMAND_WORLD_WHITELIST_HELP("command.world.whitelist.help"),

    // /world whitelist list
    COMMAND_WORLD_WHITELIST_LIST_USAGE("command.world.whitelist.list.usage"),

    // /world whitelist remove
    COMMAND_WORLD_WHITELIST_REMOVE_USAGE("command.world.whitelist.remove.usage"),

    // /worlds
    COMMAND_WORLDS_USAGE("command.worlds.usage"),

    // ========================================================================
    // GENERAL MESSAGE LOCALIZATION
    // ========================================================================

    // Permissions and command sender validation
    MESSAGE_NO_CONSOLE_COMMAND("message.no-console-command"),
    MESSAGE_NO_PERMISSION("message.no-permission"),
    MESSAGE_NO_PLAYER_COMMAND("message.no-player-command"),
    MESSAGE_NO_PLAYER_FOUND("message.no-player-found"),

    // Message layout
    MESSAGE_LAYOUT_HEADER("message.layout.header"),
    MESSAGE_LAYOUT_FOOTER("message.layout.footer"),

    // Pagination controls and errors
    MESSAGE_PAGINATION_INDICATOR("message.pagination.indicator"),
    MESSAGE_PAGINATION_PREVIOUS("message.pagination.previous"),
    MESSAGE_PAGINATION_NEXT("message.pagination.next"),
    MESSAGE_PAGINATION_GOTO("message.pagination.goto"),
    MESSAGE_PAGINATION_NOT_FOUND("message.pagination.not-found"),
    MESSAGE_PAGINATION_OUT_OF_RANGE("message.pagination.out-of-range"),

    // Input validation
    MESSAGE_VALIDATION_INVALID_BOOLEAN("message.validation.invalid-boolean"),
    MESSAGE_VALIDATION_INVALID_NUMBER("message.validation.invalid-number"),
    MESSAGE_VALIDATION_INVALID_SELECTOR("message.validation.invalid-selector"),

    // Chunk operations
    MESSAGE_CHUNK_UNLOAD_STARTING("message.chunk.unload.starting"),
    MESSAGE_CHUNK_UNLOAD_FINISHING("message.chunk.unload.finishing"),

    // ========================================================================
    // WORLD MESSAGE LOCALIZATION
    // ========================================================================

    // World lifecycle and validation
    MESSAGE_WORLD_ALREADY_EXISTS("message.world.already-exists"),
    MESSAGE_WORLD_ALREADY_LOADED("message.world.already-loaded"),
    MESSAGE_WORLD_DELETE_PROTECTED("message.world.delete-protected"),
    MESSAGE_WORLD_DIRECTORY_EXISTS("message.world.directory-exists"),
    MESSAGE_WORLD_DIRECTORY_NOT_FOUND("message.world.directory-not-found"),
    MESSAGE_WORLD_ENVIRONMENT_INVALID("message.world.environment-invalid"),
    MESSAGE_WORLD_GENERATOR_INVALID("message.world.generator-invalid"),
    MESSAGE_WORLD_INVALID_SEED("message.world.invalid-seed"),
    MESSAGE_WORLD_INVALID_TYPE("message.world.invalid-type"),
    MESSAGE_WORLD_NAME_INVALID("message.world.name-invalid"),
    MESSAGE_WORLD_NOT_EXISTS("message.world.not-exists"),
    MESSAGE_WORLD_NOT_LOADED("message.world.not-loaded"),
    MESSAGE_WORLD_RESTART_REQUIRED("message.world.restart-required"),
    MESSAGE_WORLD_RUNTIME_UNSUPPORTED("message.world.runtime-unsupported"),
    MESSAGE_WORLD_UNLOAD_PROTECTED("message.world.unload-protected"),
    MESSAGE_WORLD_WHITELIST_BLOCKED("message.world.whitelist-blocked"),

    // World backups
    MESSAGE_WORLD_BACKUP_CREATION_DELAY("message.world.backup.creation-delay"),
    MESSAGE_WORLD_BACKUP_IN_PROGRESS("message.world.backup.in-progress"),
    MESSAGE_WORLD_BACKUP_NO_ENTRIES("message.world.backup.no-entries"),
    MESSAGE_WORLD_BACKUP_NOT_EXISTS("message.world.backup.not-exists"),

    // World flags
    MESSAGE_WORLD_FLAG_SUCCESSFULLY_SET("message.world.flag.successfully-set"),

    // World game rules
    MESSAGE_WORLD_GAMERULE_INVALID_VALUE("message.world.gamerule.invalid-value"),
    MESSAGE_WORLD_GAMERULE_NOT_EXISTS("message.world.gamerule.not-exists"),

    // World groups
    MESSAGE_WORLD_GROUP_ALREADY_EXISTS_ID("message.world.group.already-exists.id"),
    MESSAGE_WORLD_GROUP_ALREADY_EXISTS_NAME("message.world.group.already-exists.name"),
    MESSAGE_WORLD_GROUP_DELETE_PROTECTED("message.world.group.delete.protected"),
    MESSAGE_WORLD_GROUP_DELETE_SUCCESSFULLY_DELETED("message.world.group.delete.successfully-deleted"),
    MESSAGE_WORLD_GROUP_NOT_EXISTS_ID("message.world.group.not-exists.id"),
    MESSAGE_WORLD_GROUP_NOT_EXISTS_NAME("message.world.group.not-exists.name"),

    // ========================================================================
    // DATE AND TIME FORMATS
    // ========================================================================

    FORMAT_DATE("format.date"),
    FORMAT_DATE_TIME("format.date-time"),
    FORMAT_TIME("format.time"),

    // ========================================================================
    // WORLD INVENTORY LOCALIZATION
    // ========================================================================

    // World main menu - administrator
    INVENTORY_WORLD_MAIN_ADMIN_TITLE("inventory.world.main.admin.title"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_NAME("inventory.world.main.admin.item.create-world.name"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_CREATE_WORLD_LORE("inventory.world.main.admin.item.create-world.lore"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_GROUPS_NAME("inventory.world.main.admin.item.groups.name"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_GROUPS_LORE("inventory.world.main.admin.item.groups.lore"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_NAME("inventory.world.main.admin.item.import-world.name"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_IMPORT_WORLD_LORE("inventory.world.main.admin.item.import-world.lore"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_NAME("inventory.world.main.admin.item.world.name"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_WORLD_LORE("inventory.world.main.admin.item.world.lore"),

    // World main menu - search, filter and sorting
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_SEARCH_NAME("inventory.world.main.admin.item.search.name"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_SEARCH_LORE("inventory.world.main.admin.item.search.lore"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_FILTER_NAME("inventory.world.main.admin.item.filter.name"),
    INVENTORY_WORLD_MAIN_ADMIN_ITEM_FILTER_LORE("inventory.world.main.admin.item.filter.lore"),
    INVENTORY_WORLD_MAIN_ADMIN_SEARCH_ALL("inventory.world.main.admin.search.all"),
    INVENTORY_WORLD_MAIN_ADMIN_FILTER_ALL("inventory.world.main.admin.filter.all"),
    INVENTORY_WORLD_MAIN_ADMIN_FILTER_LOADED("inventory.world.main.admin.filter.loaded"),
    INVENTORY_WORLD_MAIN_ADMIN_FILTER_UNLOADED("inventory.world.main.admin.filter.unloaded"),
    INVENTORY_WORLD_MAIN_ADMIN_FILTER_OVERWORLD("inventory.world.main.admin.filter.overworld"),
    INVENTORY_WORLD_MAIN_ADMIN_FILTER_NETHER("inventory.world.main.admin.filter.nether"),
    INVENTORY_WORLD_MAIN_ADMIN_FILTER_THE_END("inventory.world.main.admin.filter.the-end"),
    INVENTORY_WORLD_MAIN_ADMIN_SORT_NAME("inventory.world.main.admin.sort.name"),
    INVENTORY_WORLD_MAIN_ADMIN_SORT_OLDEST("inventory.world.main.admin.sort.oldest"),
    INVENTORY_WORLD_MAIN_ADMIN_SORT_NEWEST("inventory.world.main.admin.sort.newest"),
    INVENTORY_WORLD_MAIN_ADMIN_SORT_LOADED_FIRST("inventory.world.main.admin.sort.loaded-first"),
    INVENTORY_WORLD_MAIN_ADMIN_SORT_GROUP("inventory.world.main.admin.sort.group"),
    INVENTORY_WORLD_MAIN_ADMIN_SORT_PLAYERS("inventory.world.main.admin.sort.players"),

    // World main menu - guest
    INVENTORY_WORLD_MAIN_GUEST_TITLE("inventory.world.main.guest.title"),
    INVENTORY_WORLD_MAIN_GUEST_WORLD_NAME("inventory.world.main.guest.world.name"),
    INVENTORY_WORLD_MAIN_GUEST_WORLD_LORE("inventory.world.main.guest.world.lore"),

    // World search menu
    INVENTORY_WORLD_SEARCH_TITLE("inventory.world.search.title"),
    INVENTORY_WORLD_SEARCH_SPACE("inventory.world.search.space"),
    INVENTORY_WORLD_SEARCH_BACKSPACE("inventory.world.search.backspace"),
    INVENTORY_WORLD_SEARCH_QUERY("inventory.world.search.query"),
    INVENTORY_WORLD_SEARCH_CLEAR("inventory.world.search.clear"),
    INVENTORY_WORLD_SEARCH_APPLY("inventory.world.search.apply"),

    // World creation menu - title
    INVENTORY_WORLD_CREATE_TITLE("inventory.world.create.title"),

    // World creation input - world-name
    INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_TITLE("inventory.world.create.input.world-name.title"),
    INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_INVALID("inventory.world.create.input.world-name.invalid"),
    INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_ALREADY_EXISTS("inventory.world.create.input.world-name.already-exists"),

    // World creation input - seed
    INVENTORY_WORLD_CREATE_INPUT_SEED_TITLE("inventory.world.create.input.seed.title"),
    INVENTORY_WORLD_CREATE_INPUT_SEED_INVALID("inventory.world.create.input.seed.invalid"),

    // World creation menu - items
    INVENTORY_WORLD_CREATE_ITEM_ENVIRONMENT_SELECT_NAME("inventory.world.create.item.environment-select.name"),
    INVENTORY_WORLD_CREATE_ITEM_ENVIRONMENT_SELECT_LORE("inventory.world.create.item.environment-select.lore"),
    INVENTORY_WORLD_CREATE_ITEM_FINALIZE_NAME("inventory.world.create.item.finalize.name"),
    INVENTORY_WORLD_CREATE_ITEM_FINALIZE_LORE("inventory.world.create.item.finalize.lore"),
    INVENTORY_WORLD_CREATE_ITEM_GENERATOR_SELECT_NAME("inventory.world.create.item.generator-select.name"),
    INVENTORY_WORLD_CREATE_ITEM_GENERATOR_SELECT_LORE("inventory.world.create.item.generator-select.lore"),
    INVENTORY_WORLD_CREATE_ITEM_HARDCORE_DISABLED_NAME("inventory.world.create.item.hardcore-disabled.name"),
    INVENTORY_WORLD_CREATE_ITEM_HARDCORE_DISABLED_LORE("inventory.world.create.item.hardcore-disabled.lore"),
    INVENTORY_WORLD_CREATE_ITEM_HARDCORE_ENABLED_NAME("inventory.world.create.item.hardcore-enabled.name"),
    INVENTORY_WORLD_CREATE_ITEM_HARDCORE_ENABLED_LORE("inventory.world.create.item.hardcore-enabled.lore"),
    INVENTORY_WORLD_CREATE_ITEM_SEED_INPUT_NAME("inventory.world.create.item.seed-input.name"),
    INVENTORY_WORLD_CREATE_ITEM_SEED_INPUT_LORE("inventory.world.create.item.seed-input.lore"),
    INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_DISABLED_NAME("inventory.world.create.item.structures-disabled.name"),
    INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_DISABLED_LORE("inventory.world.create.item.structures-disabled.lore"),
    INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_ENABLED_NAME("inventory.world.create.item.structures-enabled.name"),
    INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_ENABLED_LORE("inventory.world.create.item.structures-enabled.lore"),
    INVENTORY_WORLD_CREATE_ITEM_WORLD_NAME_NAME("inventory.world.create.item.world-name.name"),
    INVENTORY_WORLD_CREATE_ITEM_WORLD_NAME_LORE("inventory.world.create.item.world-name.lore"),
    INVENTORY_WORLD_CREATE_ITEM_WORLD_TYPE_NAME("inventory.world.create.item.world-type.name"),
    INVENTORY_WORLD_CREATE_ITEM_WORLD_TYPE_LORE("inventory.world.create.item.world-type.lore"),

    // Environment selection menu
    INVENTORY_WORLD_ENVIRONMENT_SELECT_TITLE("inventory.world.environment-select.title"),
    INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_OVERWORLD_NAME("inventory.world.environment-select.item.overworld.name"),
    INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_OVERWORLD_LORE("inventory.world.environment-select.item.overworld.lore"),
    INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_NETHER_NAME("inventory.world.environment-select.item.nether.name"),
    INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_NETHER_LORE("inventory.world.environment-select.item.nether.lore"),
    INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_THE_END_NAME("inventory.world.environment-select.item.the-end.name"),
    INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_THE_END_LORE("inventory.world.environment-select.item.the-end.lore"),

    // World type selection menu
    INVENTORY_WORLD_TYPE_SELECT_TITLE("inventory.world.type-select.title"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_NORMAL_NAME("inventory.world.type-select.item.normal.name"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_NORMAL_LORE("inventory.world.type-select.item.normal.lore"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_FLAT_NAME("inventory.world.type-select.item.flat.name"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_FLAT_LORE("inventory.world.type-select.item.flat.lore"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_LARGE_BIOMES_NAME("inventory.world.type-select.item.large-biomes.name"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_LARGE_BIOMES_LORE("inventory.world.type-select.item.large-biomes.lore"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_AMPLIFIED_NAME("inventory.world.type-select.item.amplified.name"),
    INVENTORY_WORLD_TYPE_SELECT_ITEM_AMPLIFIED_LORE("inventory.world.type-select.item.amplified.lore"),

    // Generator selection menu
    INVENTORY_WORLD_GENERATOR_SELECT_TITLE("inventory.world.generator-select.title"),
    INVENTORY_WORLD_GENERATOR_SELECT_ITEM_DEFAULT_GENERATOR_NAME("inventory.world.generator-select.item.default-generator.name"),
    INVENTORY_WORLD_GENERATOR_SELECT_ITEM_DEFAULT_GENERATOR_LORE("inventory.world.generator-select.item.default-generator.lore"),
    INVENTORY_WORLD_GENERATOR_SELECT_ITEM_GENERATOR_NAME("inventory.world.generator-select.item.generator.name"),
    INVENTORY_WORLD_GENERATOR_SELECT_ITEM_GENERATOR_LORE("inventory.world.generator-select.item.generator.lore"),

    // World settings menu
    INVENTORY_WORLD_SETTINGS_TITLE("inventory.world.settings.title"),
    INVENTORY_WORLD_SETTINGS_COMMAND_PROMPT("inventory.world.settings.command-prompt"),
    INVENTORY_WORLD_SETTINGS_ITEM_OVERVIEW_NAME("inventory.world.settings.item.overview.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_OVERVIEW_LORE("inventory.world.settings.item.overview.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_INFORMATION_NAME("inventory.world.settings.item.information.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_INFORMATION_LORE("inventory.world.settings.item.information.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_TELEPORT_WORLD_NAME("inventory.world.settings.item.teleport-world.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_TELEPORT_WORLD_LORE("inventory.world.settings.item.teleport-world.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_RENAME_NAME("inventory.world.settings.item.rename.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_RENAME_LORE("inventory.world.settings.item.rename.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_BACKUPS_NAME("inventory.world.settings.item.backups.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_BACKUPS_LORE("inventory.world.settings.item.backups.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_LOAD_WORLD_NAME("inventory.world.settings.item.load-world.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_LOAD_WORLD_LORE("inventory.world.settings.item.load-world.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_UNLOAD_WORLD_NAME("inventory.world.settings.item.unload-world.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_UNLOAD_WORLD_LORE("inventory.world.settings.item.unload-world.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_NAME("inventory.world.settings.item.flags.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_FLAGS_LORE("inventory.world.settings.item.flags.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_GAMERULES_NAME("inventory.world.settings.item.gamerules.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_GAMERULES_LORE("inventory.world.settings.item.gamerules.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_LINKING_NAME("inventory.world.settings.item.linking.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_LINKING_LORE("inventory.world.settings.item.linking.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_WHITELIST_NAME("inventory.world.settings.item.whitelist.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_WHITELIST_LORE("inventory.world.settings.item.whitelist.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_BLACKLIST_NAME("inventory.world.settings.item.blacklist.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_BLACKLIST_LORE("inventory.world.settings.item.blacklist.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_SET_SPAWN_NAME("inventory.world.settings.item.set-spawn.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_SET_SPAWN_LORE("inventory.world.settings.item.set-spawn.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_DELETE_WORLD_NAME("inventory.world.settings.item.delete-world.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_DELETE_WORLD_LORE("inventory.world.settings.item.delete-world.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_METADATA_NAME("inventory.world.settings.item.metadata.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_METADATA_LORE("inventory.world.settings.item.metadata.lore"),
    INVENTORY_WORLD_SETTINGS_ITEM_GROUP_NAME("inventory.world.settings.item.group.name"),
    INVENTORY_WORLD_SETTINGS_ITEM_GROUP_LORE("inventory.world.settings.item.group.lore"),

    // ========================================================================
    // WORLD GROUP INVENTORY LOCALIZATION
    // ========================================================================

    // World group main menu
    INVENTORY_WORLD_GROUP_MAIN_TITLE("inventory.world.group.main.title"),
    INVENTORY_WORLD_GROUP_MAIN_ITEM_CREATE_GROUP_NAME("inventory.world.group.main.item.create-group.name"),
    INVENTORY_WORLD_GROUP_MAIN_ITEM_CREATE_GROUP_LORE("inventory.world.group.main.item.create-group.lore"),
    INVENTORY_WORLD_GROUP_MAIN_ITEM_DELETE_GROUP_NAME("inventory.world.group.main.item.delete-group.name"),
    INVENTORY_WORLD_GROUP_MAIN_ITEM_DELETE_GROUP_LORE("inventory.world.group.main.item.delete-group.lore"),
    INVENTORY_WORLD_GROUP_MAIN_ITEM_GROUP_NAME("inventory.world.group.main.item.group.name"),
    INVENTORY_WORLD_GROUP_MAIN_ITEM_GROUP_LORE("inventory.world.group.main.item.group.lore"),

    // World group creation menu
    INVENTORY_WORLD_GROUP_CREATE_TITLE("inventory.world.group.create.title"),
    INVENTORY_WORLD_GROUP_CREATE_COMMAND_PROMPT("inventory.world.group.create.command-prompt"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_CANCEL_NAME("inventory.world.group.create.item.cancel.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_CANCEL_LORE("inventory.world.group.create.item.cancel.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_COLOR_NAME("inventory.world.group.create.item.color.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_COLOR_LORE("inventory.world.group.create.item.color.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_CONFIRM_NAME("inventory.world.group.create.item.confirm.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_CONFIRM_LORE("inventory.world.group.create.item.confirm.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_DISPLAY_NAME_NAME("inventory.world.group.create.item.display-name.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_DISPLAY_NAME_LORE("inventory.world.group.create.item.display-name.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_ICON_NAME("inventory.world.group.create.item.icon.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_ICON_LORE("inventory.world.group.create.item.icon.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_ID_NAME("inventory.world.group.create.item.id.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_ID_LORE("inventory.world.group.create.item.id.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_NAME_NAME("inventory.world.group.create.item.name.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_NAME_LORE("inventory.world.group.create.item.name.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_OVERVIEW_NAME("inventory.world.group.create.item.overview.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_OVERVIEW_LORE("inventory.world.group.create.item.overview.lore"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_PARENT_GROUP_NAME("inventory.world.group.create.item.parent-group.name"),
    INVENTORY_WORLD_GROUP_CREATE_ITEM_PARENT_GROUP_LORE("inventory.world.group.create.item.parent-group.lore"),

    // World group settings menu
    INVENTORY_WORLD_GROUP_SETTINGS_TITLE("inventory.world.group.settings.title"),
    INVENTORY_WORLD_GROUP_SETTINGS_EDIT_PROMPT("inventory.world.group.settings.edit-prompt"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_COLOR_NAME("inventory.world.group.settings.item.color.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_COLOR_LORE("inventory.world.group.settings.item.color.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DELETE_GROUP_NAME("inventory.world.group.settings.item.delete-group.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DELETE_GROUP_LORE("inventory.world.group.settings.item.delete-group.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DISPLAY_NAME_NAME("inventory.world.group.settings.item.display-name.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_DISPLAY_NAME_LORE("inventory.world.group.settings.item.display-name.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_ICON_NAME("inventory.world.group.settings.item.icon.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_ICON_LORE("inventory.world.group.settings.item.icon.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_INFORMATION_NAME("inventory.world.group.settings.item.information.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_INFORMATION_LORE("inventory.world.group.settings.item.information.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_NAME_NAME("inventory.world.group.settings.item.name.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_NAME_LORE("inventory.world.group.settings.item.name.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_NAME("inventory.world.group.settings.item.overview.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_OVERVIEW_LORE("inventory.world.group.settings.item.overview.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_PARENT_GROUP_NAME("inventory.world.group.settings.item.parent-group.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_PARENT_GROUP_LORE("inventory.world.group.settings.item.parent-group.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_SUB_GROUPS_NAME("inventory.world.group.settings.item.sub-groups.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_SUB_GROUPS_LORE("inventory.world.group.settings.item.sub-groups.lore"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_WORLDS_NAME("inventory.world.group.settings.item.worlds.name"),
    INVENTORY_WORLD_GROUP_SETTINGS_ITEM_WORLDS_LORE("inventory.world.group.settings.item.worlds.lore"),

    // ========================================================================
    // SHARED INVENTORY ITEMS
    // ========================================================================

    // Navigation - back
    ITEM_NAVIGATION_BACK_NAME("item.navigation-back.name"),
    ITEM_NAVIGATION_BACK_LORE("item.navigation-back.lore"),

    // Navigation - close
    ITEM_NAVIGATION_CLOSE_NAME("item.navigation-close.name"),
    ITEM_NAVIGATION_CLOSE_LORE("item.navigation-close.lore"),

    // Navigation - previous
    ITEM_NAVIGATION_PREVIOUS_NAME("item.navigation-previous.name"),
    ITEM_NAVIGATION_PREVIOUS_LORE("item.navigation-previous.lore"),
    ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME("item.navigation-previous-disabled.name"),
    ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE("item.navigation-previous-disabled.lore"),

    // Navigation - next
    ITEM_NAVIGATION_NEXT_NAME("item.navigation-next.name"),
    ITEM_NAVIGATION_NEXT_LORE("item.navigation-next.lore"),
    ITEM_NAVIGATION_NEXT_DISABLED_NAME("item.navigation-next-disabled.name"),
    ITEM_NAVIGATION_NEXT_DISABLED_LORE("item.navigation-next-disabled.lore"),

    // Navigation - overview
    ITEM_NAVIGATION_OVERVIEW_NAME("item.navigation-overview.name"),
    ITEM_NAVIGATION_OVERVIEW_LORE("item.navigation-overview.lore"),

    // ========================================================================
    // LEGACY LOCALIZATION ALIASES
    // ========================================================================

    // Legacy aliases retained for API compatibility.
    /**
     * @deprecated Use {@link #MESSAGE_NO_PERMISSION} instead.
     */
    @Deprecated
    NO_PERMISSION(WorldLocalizationEntry.MESSAGE_NO_PERMISSION.key),
    /**
     * @deprecated Use {@link #MESSAGE_NO_CONSOLE_COMMAND} instead.
     */
    @Deprecated
    NO_CONSOLE_COMMAND(WorldLocalizationEntry.MESSAGE_NO_CONSOLE_COMMAND.key),
    /**
     * @deprecated Use {@link #MESSAGE_NO_PLAYER_COMMAND} instead.
     */
    @Deprecated
    NO_PLAYER_COMMAND(WorldLocalizationEntry.MESSAGE_NO_PLAYER_COMMAND.key),
    /**
     * @deprecated Use {@link #MESSAGE_NO_PLAYER_FOUND} instead.
     */
    @Deprecated
    NO_PLAYER_FOUND(WorldLocalizationEntry.MESSAGE_NO_PLAYER_FOUND.key),
    /**
     * @deprecated Use {@link #MESSAGE_LAYOUT_HEADER} instead.
     */
    @Deprecated
    HEADER(WorldLocalizationEntry.MESSAGE_LAYOUT_HEADER.key),
    /**
     * @deprecated Use {@link #MESSAGE_LAYOUT_FOOTER} instead.
     */
    @Deprecated
    FOOTER(WorldLocalizationEntry.MESSAGE_LAYOUT_FOOTER.key),
    /**
     * @deprecated Use {@link #FORMAT_TIME} instead.
     */
    @Deprecated
    TIME_FORMAT(WorldLocalizationEntry.FORMAT_TIME.key);

    private final String key;

    WorldLocalizationEntry(@NotNull final String key) {
        this.key = key;
    }

    /**
     * Returns the localization key for the specified page.
     *
     * @param page the page number
     * @return the corresponding page-specific localization key
     */
    @NotNull
    public String getKeyForPage(final int page) {
        return this.key + "." + page;
    }

}
