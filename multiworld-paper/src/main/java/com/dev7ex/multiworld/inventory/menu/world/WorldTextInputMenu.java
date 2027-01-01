package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.user.WorldUser;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.view.AnvilView;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Virtual, non-transferable anvil input using the Paper inventory API. */
public final class WorldTextInputMenu {

    private static final Map<UUID, WorldTextInputMenu> SESSIONS = new ConcurrentHashMap<>();

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldUser viewer;
    private final WorldInventoryMenu parent;
    private final AnvilView view;
    private final Inventory inventory;
    private final Predicate<String> validator;
    private final Consumer<String> action;
    private boolean submitted;

    private WorldTextInputMenu(final WorldUser viewer, final WorldInventoryMenu parent, final Component title,
                               final Predicate<String> validator, final Consumer<String> action) {
        this.viewer = viewer;
        this.parent = parent;
        this.validator = validator;
        this.action = action;
        this.view = MenuType.ANVIL.create(Objects.requireNonNull(viewer.getEntity()), title);
        this.inventory = this.view.getTopInventory();
    }

    public static void open(final WorldUser viewer, final WorldInventoryMenu parent, final Component title,
                            final String initial, final Predicate<String> validator, final Consumer<String> action) {
        final Player entity = viewer.getEntity();
        if (entity == null || entity.getOpenInventory().getTopInventory() != parent.getInventory()) {
            return;
        }
        final WorldTextInputMenu session = new WorldTextInputMenu(viewer, parent, title, validator, action);
        SESSIONS.put(viewer.getUniqueId(), session);
        entity.openInventory(session.view);
        if (entity.getOpenInventory().getTopInventory() != session.inventory) {
            SESSIONS.remove(viewer.getUniqueId(), session);
            return;
        }
        final ItemStack paper = new ItemStack(Material.PAPER);
        paper.editMeta(meta -> meta.displayName(Component.text(initial.isBlank() ? " " : initial)));
        session.inventory.setItem(0, paper);
    }

    public static WorldTextInputMenu find(@NotNull final InventoryView view) {
        final WorldTextInputMenu session = SESSIONS.get(view.getPlayer().getUniqueId());
        return session != null && session.inventory == view.getTopInventory() ? session : null;
    }

    public void prepare(final PrepareAnvilEvent event) {
        if (!(event.getView().getPlayer() instanceof final Player player) || !player.getUniqueId().equals(this.viewer.getUniqueId())) {
            return;
        }
        final AnvilView view = event.getView();
        view.setRepairCost(0);
        final ItemStack result = new ItemStack(Material.LIME_DYE);
        result.editMeta(meta -> meta.displayName(this.plugin.getLocalizationManager().resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_CONFIRM)));
        event.setResult(result);
    }

    public void click(final InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof final Player player) || !player.getUniqueId().equals(this.viewer.getUniqueId())
                || event.getRawSlot() != 2 || event.getClick() != ClickType.LEFT || this.submitted
                || !(event.getView() instanceof final AnvilView view)) {
            return;
        }
        final String value = Objects.toString(view.getRenameText(), "").trim();
        if (!this.validator.test(value)) {
            player.sendMessage(this.plugin.getLocalizationManager().resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_INVALID));
            return;
        }
        this.submitted = true;
        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (player.getOpenInventory().getTopInventory() != this.inventory) {
                return;
            }
            player.openInventory(this.parent.getInventory());
            this.action.accept(value);
        });
    }

    public void close(final InventoryCloseEvent event) {
        // Clear all synthetic items: no input/result is ever transferred to the user.
        SESSIONS.remove(this.viewer.getUniqueId(), this);
        this.inventory.clear();
        if (this.submitted || event.getReason() != InventoryCloseEvent.Reason.PLAYER
                || !(event.getPlayer() instanceof final Player player)) {
            return;
        }
        this.plugin.getScheduler().runOnEntity(player, () -> {
            final InventoryType type = player.getOpenInventory().getTopInventory().getType();
            if (type == InventoryType.CRAFTING || type == InventoryType.CREATIVE) {
                player.openInventory(this.parent.getInventory());
            }
        });
    }
}
