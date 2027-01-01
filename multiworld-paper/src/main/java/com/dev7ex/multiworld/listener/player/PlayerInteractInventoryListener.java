package com.dev7ex.multiworld.listener.player;

import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.event.MultiWorldListener;
import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.inventory.menu.world.WorldTextInputMenu;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 12.06.2025
 */
public class PlayerInteractInventoryListener extends MultiWorldListener {

    public PlayerInteractInventoryListener(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void handleInventoryClick(final InventoryClickEvent event) {
        if (event.getWhoClicked().getType() != EntityType.PLAYER) {
            return;
        }
        final Player player = (Player) event.getWhoClicked();

        final WorldTextInputMenu input = WorldTextInputMenu.find(event.getView());
        if (input != null) {
            input.click(event);
            return;
        }
        if (!(event.getInventory().getHolder(false) instanceof final WorldInventoryHolder inventoryHolder)) {
            return;
        }
        event.setCancelled(true);
        if (inventoryHolder instanceof final WorldInventoryMenu menu && menu.isDismissalRequested()) return;
        inventoryHolder.onClick(event);
        event.setCancelled(true);
        if (event.getRawSlot() < 0 || event.getRawSlot() >= event.getView().getTopInventory().getSize()) {
            return;
        }
        if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT
                && event.getClick() != ClickType.SHIFT_LEFT && event.getClick() != ClickType.SHIFT_RIGHT) {
            return;
        }
        final InventorySlot inventorySlot = inventoryHolder.getSlot(event.getRawSlot());
        if (inventorySlot == null) {
            return;
        }

        if ((event.getClick() == ClickType.SHIFT_LEFT)
                && (inventoryHolder instanceof final WorldInventoryMenu menu)
                && menu.isNavigationSlot(event.getRawSlot())) {
            menu.requestDismissal();
            final Inventory inventory = event.getView().getTopInventory();

            this.multiWorldApi.getScheduler().runOnEntity(player, () -> {
                if (player.isOnline() && (player.getOpenInventory().getTopInventory() == inventory)) {
                    player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
                }
            });
            return;
        }

        if (inventorySlot.getClickConsumer() != null) {
            inventorySlot.getClickConsumer().accept(event);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void handleInventoryClose(final InventoryCloseEvent event) {
        if (event.getPlayer().getType() != EntityType.PLAYER) {
            return;
        }
        final WorldTextInputMenu input = WorldTextInputMenu.find(event.getView());
        if (input != null) {
            input.close(event);
            return;
        }
        if (!(event.getInventory().getHolder(false) instanceof final WorldInventoryHolder inventoryHolder)) {
            return;
        }
        super.getInventoryMenuRegistry().unregister(inventoryHolder);
        inventoryHolder.onClose(event);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void handleInventoryDrag(final InventoryDragEvent event) {
        if (WorldTextInputMenu.find(event.getView()) != null) {
            event.setCancelled(true);
            return;
        }
        if (!(event.getInventory().getHolder(false) instanceof final WorldInventoryHolder inventoryHolder)) {
            return;
        }
        inventoryHolder.onDrag(event);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void handleAnvilPrepare(final PrepareAnvilEvent event) {
        final WorldTextInputMenu input = WorldTextInputMenu.find(event.getView());
        if (input != null) {
            input.prepare(event);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void handleInventoryOpen(final InventoryOpenEvent event) {
        if (event.getPlayer().getType() != EntityType.PLAYER) {
            return;
        }
        if (!(event.getInventory().getHolder(false) instanceof final WorldInventoryHolder inventoryHolder)) {
            return;
        }
        if (inventoryHolder instanceof final WorldInventoryMenu menu) menu.resetDismissal();
        super.getInventoryMenuRegistry().register(inventoryHolder);
        inventoryHolder.onOpen(event);


    }

}
