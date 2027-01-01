package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.inventory.menu.world.WorldTextInputMenu;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import java.util.function.*;
import java.util.logging.Level;

/** Shared navigation, localized items and user-bound actions for group menus. */
public abstract class AbstractWorldGroupMenu extends WorldInventoryMenu {

    protected final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    protected final WorldUser viewer;
    protected final WorldInventoryMenu parent;
    private boolean busy;

    protected AbstractWorldGroupMenu(final WorldUser viewer, final Component title, final WorldInventoryMenu parent) {
        super(Objects.requireNonNull(viewer.getEntity()), title, 6);
        this.viewer = viewer;
        this.parent = parent;
    }

    public static WorldUser user(final Player player) {
        return MultiWorldPlugin.getInstance().getUserRegistry().find(player.getUniqueId())
                .filter(WorldUser.class::isInstance).map(WorldUser.class::cast)
                .orElseThrow(() -> new IllegalStateException("World user is not registered"));
    }

    @Override public final void onClick(@NotNull final InventoryClickEvent event) { event.setCancelled(true); }
    @Override public final void onDrag(@NotNull final InventoryDragEvent event) { event.setCancelled(true); }
    @Override public final void onClose(@NotNull final InventoryCloseEvent event) { }
    @Override public final void onOpen(@NotNull final InventoryOpenEvent event) { this.onUpdate(); super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_OPEN).build()); }

    protected final boolean visible() {
        return !this.isDismissalRequested() && super.getPlayer().isOnline() && super.getPlayer().getOpenInventory().getTopInventory() == this.getInventory();
    }

    protected final boolean allowed(final MultiWorldPermission permission) {
        return permission.isGrantedTo(super.getPlayer());
    }

    protected final void later(final Runnable action) {
        this.plugin.getScheduler().runOnEntity(super.getPlayer(), action);
    }

    protected final void open(final Supplier<? extends WorldInventoryMenu> supplier) {
        this.later(() -> {
            if (!this.visible() || this.busy) return;
            super.getPlayer().openInventory(supplier.get().getInventory());
        });
    }

    protected final void close() {
        this.later(() -> {
            if (!this.visible() || this.busy) return;
            if (this.parent == null) super.getPlayer().closeInventory();
            else super.getPlayer().openInventory(this.parent.getInventory());
        });
    }

    protected final void clear(final boolean border) {
        final ItemStack filler = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = 0; slot < 54; slot++) {
            if (slot >= 36 && slot < 45 || border && (slot < 9 || slot % 9 == 0 || slot % 9 == 8)) {
                super.setSlot(slot, filler.clone());
            } else super.setSlot(slot, new EmptyInventorySlot());
        }
        this.action(45, Material.SLIME_BALL,
                this.parent == null ? WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_NAME : WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                this.parent == null ? WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_LORE : WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE,
                Map.of(), event -> this.close());
        super.registerNavigationSlot(45);
    }

    public final Component text(final WorldLocalizationEntry entry) {
        return this.plugin.getLocalizationManager().resolveComponent(super.getPlayer(), entry);
    }

    protected final ItemStack item(final Material material, final WorldLocalizationEntry name,
                                   final WorldLocalizationEntry lore, final Map<String, Component> values) {
        return new ItemStackBuilder(material).editMeta(ItemMeta.class, meta -> {
            meta.displayName(this.replace(this.text(name), values));
            meta.lore(this.plugin.getLocalizationManager().resolveItemLore(super.getPlayer(), lore).stream()
                    .map(line -> this.replace(line, values)).toList());
        }).build();
    }

    private Component replace(final Component source, final Map<String, Component> values) {
        Component result = source;
        for (final var value : values.entrySet()) {
            result = result.replaceText(builder -> builder.matchLiteral(value.getKey()).replacement(value.getValue()));
        }
        return result.decoration(TextDecoration.ITALIC, false);
    }

    protected final void action(final int slot, final Material material, final WorldLocalizationEntry name,
                                final WorldLocalizationEntry lore, final Map<String, Component> values,
                                final Consumer<InventoryClickEvent> action) {
        super.setSlot(slot, new InventorySlot(this.item(material, name, lore, values), event -> {
            if (this.busy || !this.visible() || !(event.isLeftClick() || event.isRightClick())) return;
            action.accept(event);
        }));
    }

    protected final void navigation(final int page, final int maximum, final IntConsumer move) {
        final Map<String, Component> values = Map.of("%current_page%", Component.text(page), "%maximal_pages%", Component.text(maximum));
        super.setSlot(49, this.item(Material.PAPER, WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME, WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_LORE, values));
        this.arrow(48, page > 1, WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME, WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_LORE,
                WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME, WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE, () -> move.accept(page - 1));
        this.arrow(50, page < maximum, WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME, WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE,
                WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_NAME, WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_LORE, () -> move.accept(page + 1));
    }

    private void arrow(final int slot, final boolean enabled, final WorldLocalizationEntry name, final WorldLocalizationEntry lore,
                       final WorldLocalizationEntry disabledName, final WorldLocalizationEntry disabledLore, final Runnable move) {
        this.action(slot, enabled ? Material.ARROW : Material.GRAY_DYE, enabled ? name : disabledName, enabled ? lore : disabledLore,
                Map.of(), event -> {
                    if (enabled && event.getClick() == ClickType.LEFT) {
                        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
                        move.run();
                    }
                });
    }

    protected final Map<String, Component> values(final WorldGroup group) {
        final Map<String, Component> values = new LinkedHashMap<>();
        values.put("%group_id%", Component.text(group.getId()));
        values.put("%group_name%", Component.text(group.getName()));
        values.put("%group_display_name%", Component.text(group.getDisplayName()));
        values.put("%group_colored_display_name%", group.getColoredDisplayName());
        values.put("%group_color%", Component.text(group.getColor().asHexString()));
        values.put("%group_icon%", Component.text(group.getIcon().name()));
        values.put("%creator_name%", Component.text(group.getCreatorName()));
        values.put("%registration_timestamp%", Component.text(this.plugin.getLocalizationManager().resolveDateTimeFormatter(super.getPlayer())
                .format(Instant.ofEpochMilli(group.getRegistrationTimestamp()).atZone(ZoneId.systemDefault()))));
        values.put("%group_world_count%", Component.text(this.plugin.getWorldRegistry().getWorlds().stream().filter(world -> world.getGroupId() == group.getId()).count()));
        values.put("%group_sub_group_count%", Component.text(this.plugin.getGroupRegistry().getSubGroups(group).size()));
        values.put("%parent_group_display_name%", this.plugin.getGroupRegistry().findParent(group).map(WorldGroup::getColoredDisplayName)
                .orElseGet(() -> this.text(WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_NONE)));
        return values;
    }

    protected final void input(final MultiWorldPermission permission, final String initial, final Predicate<String> validator, final Consumer<String> action) {
        this.later(() -> {
            if (this.visible() && this.allowed(permission) && !this.busy) {
                WorldTextInputMenu.open(this.viewer, this, this.text(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_INPUT),
                        initial, value -> this.allowed(permission) && validator.test(value), action);
            }
        });
    }

    protected final void command(final MultiWorldPermission permission, final String command) {
        this.later(() -> {
            if (!this.visible() || !this.allowed(permission)) return;
            super.getPlayer().closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            super.getPlayer().performCommand(command);
        });
    }

    /** Serialize group mutations with global-thread operations and return to the viewer thread. */
    protected final void mutate(final MultiWorldPermission permission, final Supplier<WorldLocalizationEntry> action, final Runnable success) {
        this.mutate(permission, action, success, Map.of());
    }

    protected final void mutate(final MultiWorldPermission permission, final Supplier<WorldLocalizationEntry> action,
                                final Runnable success, final Map<String, Component> values) {
        if (this.busy || !this.visible() || !this.allowed(permission)) return;
        this.busy = true;
        this.plugin.getScheduler().runGlobal(() -> {
            WorldLocalizationEntry result;
            try {
                result = action.get();
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(Level.WARNING, "Group menu operation failed", exception);
                result = WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED;
            }
            final WorldLocalizationEntry outcome = result;
            this.later(() -> {
                this.busy = false;
                if (outcome != null) super.getPlayer().sendMessage(this.replace(this.text(outcome), values));
                if (!this.visible()) return;
                if (outcome == WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_SUCCESS) success.run();
                else this.onUpdate();
            });
        });
    }

}
