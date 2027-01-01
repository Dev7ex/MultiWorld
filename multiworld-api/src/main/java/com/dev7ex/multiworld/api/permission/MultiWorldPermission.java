package com.dev7ex.multiworld.api.permission;

import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Defines the static permission nodes and their default values used by MultiWorld.
 *
 * <p>Each entry provides access to its Bukkit representation and supports
 * permission checks, registration lookups and navigation of the node hierarchy.</p>
 *
 * <p>The node hierarchy describes naming relationships only. It does not
 * establish Bukkit permission inheritance or register permissions.</p>
 *
 * @author Dev7ex
 * @since 16.07.2025
 */
@Getter(AccessLevel.PUBLIC)
public enum MultiWorldPermission {

    // World administration GUI (operations without a command equivalent)
    GUI_WORLD_ADMIN("multiworld.gui.world.admin", PermissionDefault.OP),
    GUI_WORLD_APPEARANCE("multiworld.gui.world.appearance", PermissionDefault.OP),
    GUI_WORLD_FLAGS("multiworld.gui.world.flags", PermissionDefault.OP),
    GUI_WORLD_FLAG_PROFILES("multiworld.gui.world.flags.profiles", PermissionDefault.OP),
    GUI_WORLD_RUNTIME("multiworld.gui.world.runtime", PermissionDefault.OP),
    GUI_WORLD_TIME("multiworld.gui.world.time", PermissionDefault.OP),
    GUI_WORLD_BORDER("multiworld.gui.world.border", PermissionDefault.OP),
    GUI_WORLD_GROUP_ASSIGN("multiworld.gui.world.group.assign", PermissionDefault.OP),
    GUI_WORLD_STATS("multiworld.gui.world.stats", PermissionDefault.OP),
    GUI_WORLD_INVENTORY_VIEW("multiworld.gui.world.inventory", PermissionDefault.OP),
    GUI_WORLD_USER_MOVE("multiworld.gui.world.user.move", PermissionDefault.OP),
    GUI_WORLD_ACCESS_BYPASS("multiworld.world.access.bypass", PermissionDefault.OP),

    // Root
    COMMAND_WORLD("multiworld.command.world", PermissionDefault.OP),

    // /world
    COMMAND_WORLD_BACKUP("multiworld.command.world.backup", PermissionDefault.OP),
    COMMAND_WORLD_BLACKLIST("multiworld.command.world.blacklist", PermissionDefault.OP),
    COMMAND_WORLD_CLONE("multiworld.command.world.clone", PermissionDefault.OP),
    COMMAND_WORLD_CONFIG("multiworld.command.world.config", PermissionDefault.OP),
    COMMAND_WORLD_CONFIRM("multiworld.command.world.confirm", PermissionDefault.OP),
    COMMAND_WORLD_CREATE("multiworld.command.world.create", PermissionDefault.OP),
    COMMAND_WORLD_DEBUG("multiworld.command.world.debug", PermissionDefault.OP),
    COMMAND_WORLD_DELETE("multiworld.command.world.delete", PermissionDefault.OP),
    COMMAND_WORLD_DENY("multiworld.command.world.deny", PermissionDefault.OP),
    COMMAND_WORLD_FLAG("multiworld.command.world.flag", PermissionDefault.OP),
    COMMAND_WORLD_GAMERULE("multiworld.command.world.gamerule", PermissionDefault.OP),
    COMMAND_WORLD_GENERATOR("multiworld.command.world.generator", PermissionDefault.OP),
    COMMAND_WORLD_GROUP("multiworld.command.world.group", PermissionDefault.OP),
    COMMAND_WORLD_GUI("multiworld.command.world.gui", PermissionDefault.OP),
    COMMAND_WORLD_HELP("multiworld.command.world.help", PermissionDefault.OP),
    COMMAND_WORLD_IMPORT("multiworld.command.world.import", PermissionDefault.OP),
    COMMAND_WORLD_INFO("multiworld.command.world.info", PermissionDefault.OP),
    COMMAND_WORLD_LANGUAGE("multiworld.command.world.language", PermissionDefault.OP),
    COMMAND_WORLD_LINK("multiworld.command.world.link", PermissionDefault.OP),
    COMMAND_WORLD_LIST("multiworld.command.world.list", PermissionDefault.OP),
    COMMAND_WORLD_LOAD("multiworld.command.world.load", PermissionDefault.OP),
    COMMAND_WORLD_RENAME("multiworld.command.world.rename", PermissionDefault.OP),
    COMMAND_WORLD_SETSPAWN("multiworld.command.world.setspawn", PermissionDefault.OP),
    COMMAND_WORLD_TELEPORT("multiworld.command.world.teleport", PermissionDefault.OP),
    COMMAND_WORLD_TELEPORT_ADMIN("multiworld.command.world.teleport.admin", PermissionDefault.OP),
    COMMAND_WORLD_UNLOAD("multiworld.command.world.unload", PermissionDefault.OP),
    COMMAND_WORLD_VERSION("multiworld.command.world.version", PermissionDefault.OP),
    COMMAND_WORLD_WHITELIST("multiworld.command.world.whitelist", PermissionDefault.OP),

    // /world backup
    COMMAND_WORLD_BACKUP_CLEAR("multiworld.command.world.backup.clear", PermissionDefault.OP),
    COMMAND_WORLD_BACKUP_CREATE("multiworld.command.world.backup.create", PermissionDefault.OP),
    COMMAND_WORLD_BACKUP_DELETE("multiworld.command.world.backup.delete", PermissionDefault.OP),
    COMMAND_WORLD_BACKUP_HELP("multiworld.command.world.backup.help", PermissionDefault.OP),
    COMMAND_WORLD_BACKUP_LIST("multiworld.command.world.backup.list", PermissionDefault.OP),
    COMMAND_WORLD_BACKUP_RESTORE("multiworld.command.world.backup.restore", PermissionDefault.OP),

    // /world blacklist
    COMMAND_WORLD_BLACKLIST_ADD("multiworld.command.world.blacklist.add", PermissionDefault.OP),
    COMMAND_WORLD_BLACKLIST_DISABLE("multiworld.command.world.blacklist.disable", PermissionDefault.OP),
    COMMAND_WORLD_BLACKLIST_ENABLE("multiworld.command.world.blacklist.enable", PermissionDefault.OP),
    COMMAND_WORLD_BLACKLIST_HELP("multiworld.command.world.blacklist.help", PermissionDefault.OP),
    COMMAND_WORLD_BLACKLIST_LIST("multiworld.command.world.blacklist.list", PermissionDefault.OP),
    COMMAND_WORLD_BLACKLIST_REMOVE("multiworld.command.world.blacklist.remove", PermissionDefault.OP),

    // /world config
    COMMAND_WORLD_CONFIG_HELP("multiworld.command.world.config.help", PermissionDefault.OP),
    COMMAND_WORLD_CONFIG_RELOAD("multiworld.command.world.config.reload", PermissionDefault.OP),

    // /world flag
    COMMAND_WORLD_FLAG_DEFAULT("multiworld.command.world.flag.default", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_GUI("multiworld.command.world.flag.gui", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_HELP("multiworld.command.world.flag.help", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_INFO("multiworld.command.world.flag.info", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_LIST("multiworld.command.world.flag.list", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_PROFILE("multiworld.command.world.flag.profile", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_RESET("multiworld.command.world.flag.reset", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_SET("multiworld.command.world.flag.set", PermissionDefault.OP),

    // /world flag profile
    COMMAND_WORLD_FLAG_PROFILE_APPLY("multiworld.command.world.flag.profile.apply", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_PROFILE_GUI("multiworld.command.world.flag.profile.gui", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_PROFILE_HELP("multiworld.command.world.flag.profile.help", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_PROFILE_INFO("multiworld.command.world.flag.profile.info", PermissionDefault.OP),
    COMMAND_WORLD_FLAG_PROFILE_LIST("multiworld.command.world.flag.profile.list", PermissionDefault.OP),

    // /world generator
    COMMAND_WORLD_GENERATOR_HELP("multiworld.command.world.generator.help", PermissionDefault.OP),
    COMMAND_WORLD_GENERATOR_INFO("multiworld.command.world.generator.info", PermissionDefault.OP),
    COMMAND_WORLD_GENERATOR_LIST("multiworld.command.world.generator.list", PermissionDefault.OP),

    // /world group
    COMMAND_WORLD_GROUP_CREATE("multiworld.command.world.group.create", PermissionDefault.OP),
    COMMAND_WORLD_GROUP_DELETE("multiworld.command.world.group.delete", PermissionDefault.OP),
    COMMAND_WORLD_GROUP_FLAG("multiworld.command.world.group.flag", PermissionDefault.OP),
    COMMAND_WORLD_GROUP_GUI("multiworld.command.world.group.gui", PermissionDefault.OP),
    COMMAND_WORLD_GROUP_HELP("multiworld.command.world.group.help", PermissionDefault.OP),
    COMMAND_WORLD_GROUP_INFO("multiworld.command.world.group.info", PermissionDefault.OP),
    COMMAND_WORLD_GROUP_LIST("multiworld.command.world.group.list", PermissionDefault.OP),
    COMMAND_WORLD_GROUP_MODIFY("multiworld.command.world.group.modify", PermissionDefault.OP),

    // /world language
    COMMAND_WORLD_LANGUAGE_HELP("multiworld.command.world.language.help", PermissionDefault.OP),
    COMMAND_WORLD_LANGUAGE_INFO("multiworld.command.world.language.info", PermissionDefault.OP),
    COMMAND_WORLD_LANGUAGE_LIST("multiworld.command.world.language.list", PermissionDefault.OP),

    // /world version
    COMMAND_WORLD_VERSION_CHECK("multiworld.command.world.version.check", PermissionDefault.OP),
    COMMAND_WORLD_VERSION_HELP("multiworld.command.world.version.help", PermissionDefault.OP),
    COMMAND_WORLD_VERSION_INFO("multiworld.command.world.version.info", PermissionDefault.OP),
    COMMAND_WORLD_VERSION_REPORT("multiworld.command.world.version.report", PermissionDefault.OP),

    // /world whitelist
    COMMAND_WORLD_WHITELIST_ADD("multiworld.command.world.whitelist.add", PermissionDefault.OP),
    COMMAND_WORLD_WHITELIST_DISABLE("multiworld.command.world.whitelist.disable", PermissionDefault.OP),
    COMMAND_WORLD_WHITELIST_ENABLE("multiworld.command.world.whitelist.enable", PermissionDefault.OP),
    COMMAND_WORLD_WHITELIST_HELP("multiworld.command.world.whitelist.help", PermissionDefault.OP),
    COMMAND_WORLD_WHITELIST_LIST("multiworld.command.world.whitelist.list", PermissionDefault.OP),
    COMMAND_WORLD_WHITELIST_REMOVE("multiworld.command.world.whitelist.remove", PermissionDefault.OP);

    private static final Map<String, MultiWorldPermission> BY_NODE = Arrays.stream(MultiWorldPermission.values())
            .collect(Collectors.toUnmodifiableMap(MultiWorldPermission::getNode, Function.identity()));

    private final String node;

    private final PermissionDefault defaultValue;

    MultiWorldPermission(@NotNull final String node, @NotNull final PermissionDefault defaultValue) {
        this.node = node;
        this.defaultValue = defaultValue;
    }

    /**
     * Creates a new Bukkit permission with the configured node and default value.
     *
     * <p>The resulting permission is not automatically registered.</p>
     *
     * @return a new Bukkit permission
     */
    @NotNull
    public Permission asBukkit() {
        return new Permission(this.node, this.defaultValue);
    }

    /**
     * Tests whether this permission is granted to the specified permissible.
     *
     * @param permissible the permissible whose permissions are checked
     * @return {@code true} if the permission is granted
     */
    public boolean isGrantedTo(@NotNull final Permissible permissible) {
        return permissible.hasPermission(this.node);
    }

    /**
     * Tests whether this permission is not granted to the specified permissible.
     *
     * <p>This includes both explicitly denied and otherwise ungranted
     * permissions.</p>
     *
     * @param permissible the permissible whose permissions are checked
     * @return {@code true} if the permission is not granted
     */
    public boolean isDeniedTo(@NotNull final Permissible permissible) {
        return !this.isGrantedTo(permissible);
    }

    /**
     * Tests whether the permission node is registered with Bukkit.
     *
     * <p>This method requires an initialized Bukkit server.</p>
     *
     * @return {@code true} if a permission with this node is registered
     */
    public boolean isRegistered() {
        return Bukkit.getPluginManager().getPermission(this.node) != null;
    }

    /**
     * Finds the immediately preceding node in the permission hierarchy.
     *
     * <p>The parent must be defined in this enum. This method does not
     * inspect Bukkit permission inheritance.</p>
     *
     * @return the parent permission, or an empty optional if none is defined
     */
    @NotNull
    public Optional<MultiWorldPermission> getParent() {
        final int separatorIndex = this.node.lastIndexOf('.');

        if (separatorIndex == -1) {
            return Optional.empty();
        }

        return MultiWorldPermission.find(this.node.substring(0, separatorIndex));
    }

    /**
     * Returns the direct children of this permission in the node hierarchy.
     *
     * <p>The returned list is unmodifiable and follows enum declaration order.
     * Indirect descendants and Bukkit inheritance relationships are not included.</p>
     *
     * @return the direct child permissions
     */
    @NotNull
    public List<MultiWorldPermission> getChildren() {
        return Arrays.stream(MultiWorldPermission.values())
                .filter(permission -> permission.getParent()
                        .filter(parent -> parent == this)
                        .isPresent())
                .toList();
    }

    /**
     * Finds the static permission associated with the specified node.
     *
     * <p>The lookup is case-insensitive.</p>
     *
     * @param node the permission node to find
     * @return the matching permission, or an empty optional if none is defined
     */
    @NotNull
    public static Optional<MultiWorldPermission> find(@NotNull final String node) {
        return Optional.ofNullable(MultiWorldPermission.BY_NODE.get(node.toLowerCase(Locale.ROOT)));
    }

    /**
     * Tests whether the specified node identifies a permission defined in this enum.
     *
     * <p>This does not validate arbitrary Bukkit permission nodes.</p>
     *
     * @param node the permission node to check
     * @return {@code true} if the node is defined in this enum
     */
    public static boolean isValidNode(@NotNull final String node) {
        return MultiWorldPermission.find(node).isPresent();
    }

}
