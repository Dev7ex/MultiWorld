package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.offline.WorldOfflineUser;
import com.dev7ex.multiworld.api.world.WorldAccessPolicy;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

/** Whitelist/blacklist admission settings; never edits player inventories or queries external profiles. */
public final class DefaultWorldAccessMenu extends AbstractWorldContextMenu {
    private static final int PAGE_SIZE = 45;
    private final boolean whitelist;
    private boolean candidates;
    private int page = 1;

    public DefaultWorldAccessMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                  @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context,
                                  final boolean whitelist) {
        super(viewer, title, parent, context, 6);
        this.whitelist = whitelist;
        this.onUpdate();
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        final WorldAccessPolicy policy = this.context.getAccessPolicy();
        final List<UUID> members = this.candidates ? this.plugin.getUserRegistry().getUsers().stream()
                .map(WorldOfflineUser::getUniqueId).filter(id -> !policy.members(this.whitelist).contains(id)).sorted().toList()
                : policy.members(this.whitelist).stream().sorted(Comparator.comparing(this::name).thenComparing(UUID::toString)).toList();
        final int maximum = Math.max(1, (members.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.min(this.page, maximum);
        final int start = (this.page - 1) * PAGE_SIZE;
        for (int index = start; index < Math.min(start + PAGE_SIZE, members.size()); index++) {
            final UUID id = members.get(index);
            final boolean add = this.candidates;
            final Map<String, Component> values = Map.of("%value%", Component.text(this.name(id)), "%uuid%", Component.text(id.toString()));
            if (!this.allowed(this.permission(add ? 0 : 1))) {
                this.info(index - start, Material.PLAYER_HEAD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_MEMBER_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_MEMBER_INFO_LORE, values);
                continue;
            }
            this.action(index - start, Material.PLAYER_HEAD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_MEMBER_NAME,
                    add ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_MEMBER_ADD_LORE : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_MEMBER_REMOVE_LORE,
                    this.permission(add ? 0 : 1), values,
                    () -> this.modify(this.permission(add ? 0 : 1), current -> current.withMember(this.whitelist, id, add)));
        }
        this.navigation(this.page, maximum, next -> { this.page = next; this.onUpdate(); });
        final boolean enabled = policy.enabled(this.whitelist);
        if (!this.allowed(this.permission(enabled ? 3 : 2))) {
            this.info(46, enabled ? Material.LIME_DYE : Material.RED_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_TOGGLE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_STATUS_LORE, this.value(this.state(enabled)));
        }
        this.action(46, enabled ? Material.LIME_DYE : Material.RED_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_TOGGLE_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_TOGGLE_LORE, this.permission(enabled ? 3 : 2), this.value(this.state(enabled)),
                () -> this.modify(this.permission(enabled ? 3 : 2), current -> current.withEnabled(this.whitelist, !enabled)));
        this.action(47, Material.PLAYER_HEAD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_CANDIDATES_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_CANDIDATES_LORE,
                this.permission(0), Map.of(), () -> { this.candidates = !this.candidates; this.page = 1; this.onUpdate(); });
        this.action(53, Material.NAME_TAG, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_UUID_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ACCESS_UUID_LORE,
                this.permission(0), Map.of(), () -> this.input(this.permission(0), "", DefaultWorldAccessMenu::validUuid,
                        input -> this.modify(this.permission(0), current -> current.withMember(this.whitelist, UUID.fromString(input), true))));
    }

    private String name(final UUID id) {
        return this.plugin.getUserRegistry().find(id).map(WorldOfflineUser::getName).orElse(id.toString());
    }

    private void modify(final MultiWorldPermission permission, final UnaryOperator<WorldAccessPolicy> update) {
        this.change(permission, false, () -> {
            // The default world remains a safe fallback; never enable a restricted admission policy there.
            final WorldAccessPolicy policy = update.apply(this.context.getAccessPolicy());
            if (this.plugin.getWorldRegistry().findDefaultWorld().map(world -> world.getKey().equals(this.context.getKey())).orElse(true)
                    && (policy.enabled(this.whitelist))) {
                throw new IllegalStateException("Default world admission cannot be restricted");
            }
            this.plugin.getWorldRepository().update(this.context, WorldProperty.ACCESS_POLICY, policy);
            this.context.setAccessPolicy(policy);
        });
    }

    private MultiWorldPermission permission(final int operation) {
        return switch (operation) {
            case 0 -> this.whitelist ? MultiWorldPermission.COMMAND_WORLD_WHITELIST_ADD : MultiWorldPermission.COMMAND_WORLD_BLACKLIST_ADD;
            case 1 -> this.whitelist ? MultiWorldPermission.COMMAND_WORLD_WHITELIST_REMOVE : MultiWorldPermission.COMMAND_WORLD_BLACKLIST_REMOVE;
            case 2 -> this.whitelist ? MultiWorldPermission.COMMAND_WORLD_WHITELIST_ENABLE : MultiWorldPermission.COMMAND_WORLD_BLACKLIST_ENABLE;
            case 3 -> this.whitelist ? MultiWorldPermission.COMMAND_WORLD_WHITELIST_DISABLE : MultiWorldPermission.COMMAND_WORLD_BLACKLIST_DISABLE;
            default -> throw new IllegalArgumentException("Unsupported access operation");
        };
    }

    private static boolean validUuid(final String input) {
        try { return UUID.fromString(input).toString().equalsIgnoreCase(input); }
        catch (final IllegalArgumentException exception) { return false; }
    }
}
