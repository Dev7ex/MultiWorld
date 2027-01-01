package com.dev7ex.multiworld.api.inventory.menu;

import com.dev7ex.multicommon.api.inventory.InventoryMenu;
import com.dev7ex.multicommon.api.inventory.InventoryMenuContext;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.api.inventory.WorldInventoryHolder;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 19.11.2026
 */
public abstract class WorldInventoryMenu extends InventoryMenu implements WorldInventoryHolder {

    private final Map<Integer, InventorySlot> navigationSlots = new HashMap<>();
    private volatile boolean dismissalRequested;

    protected WorldInventoryMenu(@NotNull final Player player, @NotNull final Component title, final int rows) {
        super(player, title, rows);
    }

    protected WorldInventoryMenu(@NotNull final Player player, @NotNull final Component title, final int rows, @Nullable final InventoryMenuContext parent) {
        super(player, title, rows, parent);
    }

    public final boolean isDismissalRequested() {
        return this.dismissalRequested;
    }

    public final void requestDismissal() {
        this.dismissalRequested = true;
    }

    public final void resetDismissal() {
        this.dismissalRequested = false;
    }

    /**
     * Registers an existing back or close button for complete menu dismissal.
     * Register the slot again whenever its navigation item is rebuilt.
     *
     * @param slot the raw slot in the top inventory
     */
    protected final void registerNavigationSlot(final int slot) {
        final InventorySlot inventorySlot = this.getSlot(slot);

        if ((inventorySlot != null) && (inventorySlot.getClickConsumer() != null)) {
            this.navigationSlots.put(slot, inventorySlot);
        } else {
            this.navigationSlots.remove(slot);
        }
    }

    /**
     * Tests whether the current slot still contains a registered navigation button.
     *
     * @param slot the raw slot in the top inventory
     * @return whether the button supports complete menu dismissal
     */
    public final boolean isNavigationSlot(final int slot) {
        final InventorySlot navigationSlot = this.navigationSlots.get(slot);
        return (navigationSlot != null) && (navigationSlot == this.getSlot(slot));
    }

}
