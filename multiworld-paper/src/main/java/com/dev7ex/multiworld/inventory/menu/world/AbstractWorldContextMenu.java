package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * Common event, scheduler and navigation handling for world context menus.
 * All world-wide reads and writes are scheduled on the global server thread.
 *
 * @author Dev7ex
 * @since 30.12.2026
 */
public abstract class AbstractWorldContextMenu extends WorldInventoryMenu {

    protected final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    protected final WorldUser viewer;
    protected final WorldContext context;
    private final WorldInventoryMenu parent;
    private final int rows;
    private long revision;
    private boolean changing;

    protected AbstractWorldContextMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                       @Nullable final WorldInventoryMenu parent, @NotNull final WorldContext context,
                                       final int rows) {
        super(Objects.requireNonNull(viewer.getEntity(), "Viewer must be online"), title, rows);
        this.viewer = viewer;
        this.parent = parent;
        this.context = context;
        this.rows = rows;
    }

    @NotNull
    public final WorldContext getWorldContext() {
        return this.context;
    }

    @Override
    public final void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public final void onDrag(@NotNull final InventoryDragEvent event) {
        event.setCancelled(true);
    }

    @Override
    public final void onOpen(@NotNull final InventoryOpenEvent event) {
        this.onUpdate();
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_OPEN).build());
    }

    @Override
    public final void onClose(@NotNull final InventoryCloseEvent event) {
        ++this.revision;
        if (this.parent == null || event.getReason() != InventoryCloseEvent.Reason.PLAYER) {
            return;
        }
        this.later(() -> {
            final InventoryType type = super.getPlayer().getOpenInventory().getTopInventory().getType();
            if (type == InventoryType.CRAFTING || type == InventoryType.CREATIVE) {
                super.getPlayer().openInventory(this.parent.getInventory());
            }
        });
    }

    protected final boolean registered() {
        return this.plugin.getWorldRegistry().find(this.context.getKey()).orElse(null) == this.context;
    }

    protected final boolean visible() {
        return !this.isDismissalRequested() && super.getPlayer().isOnline() && super.getPlayer().getOpenInventory().getTopInventory() == this.getInventory();
    }

    protected final boolean allowed(@NotNull final MultiWorldPermission permission) {
        return permission.isGrantedTo(super.getPlayer()) && this.registered();
    }

    protected final void later(@NotNull final Runnable action) {
        this.plugin.getScheduler().runOnEntity(super.getPlayer(), action);
    }

    protected final void back() {
        this.later(() -> {
            if (this.visible()) {
                if (this.parent == null) {
                    super.getPlayer().closeInventory(InventoryCloseEvent.Reason.PLUGIN);
                } else {
                    super.getPlayer().openInventory(this.parent.getInventory());
                }
            }
        });
    }

    protected final void open(@NotNull final Supplier<? extends WorldInventoryMenu> menu) {
        this.later(() -> {
            if (this.visible() && this.registered()) {
                super.getPlayer().openInventory(menu.get().getInventory());
            }
        });
    }

    @NotNull
    protected final Component text(@NotNull final WorldLocalizationEntry entry) {
        return this.plugin.getLocalizationManager().resolveComponent(super.getPlayer(), entry);
    }

    @NotNull
    protected final Component title(@NotNull final WorldLocalizationEntry entry) {
        return this.text(entry).replaceText(builder -> builder.matchLiteral("%world_name%").replacement(this.context.getName()));
    }

    @NotNull
    protected final Component state(final boolean value) {
        return this.text(value ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_ENABLED : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_DISABLED);
    }

    protected final void clear(final boolean border) {
        final ItemStack filler = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = 0; slot < this.rows * 9; slot++) {
            final boolean edge = slot >= (this.rows - 1) * 9 || (border && (slot < 9 || slot % 9 == 0 || slot % 9 == 8));
            if (edge) {
                super.setSlot(slot, filler.clone());
            } else {
                super.setSlot(slot, new EmptyInventorySlot());
            }
        }
        super.setSlot((this.rows - 1) * 9, new InventorySlot(this.item(Material.SLIME_BALL,
                this.parent == null ? WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_NAME : WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                this.parent == null ? WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_LORE : WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE,
                Map.of()), event -> this.back()));
        super.registerNavigationSlot((this.rows - 1) * 9);
    }

    /** Adds a decorative separator without changing the controls below it. */
    protected final void fillSeparator(final int row) {
        final ItemStack filler = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = row * 9; slot < (row + 1) * 9; slot++) {
            super.setSlot(slot, filler.clone());
        }
    }

    @NotNull
    protected final ItemStack item(@NotNull final Material material, @NotNull final WorldLocalizationEntry name,
                                   @NotNull final WorldLocalizationEntry lore, @NotNull final Map<String, Component> values) {
        return new ItemStackBuilder(material).editMeta(ItemMeta.class, meta -> {
            meta.displayName(this.replace(this.text(name), values));
            meta.lore(this.plugin.getLocalizationManager().resolveItemLore(super.getPlayer(), lore).stream()
                    .map(line -> this.replace(line, values)).toList());
        }).build();
    }

    private Component replace(final Component source, final Map<String, Component> values) {
        Component result = source;
        for (final Map.Entry<String, Component> entry : values.entrySet()) {
            result = result.replaceText(builder -> builder.matchLiteral(entry.getKey()).replacement(entry.getValue()));
        }
        return result.decoration(TextDecoration.ITALIC, false);
    }

    protected final void action(final int slot, final Material material, final WorldLocalizationEntry name,
                                final WorldLocalizationEntry lore, final MultiWorldPermission permission,
                                final Map<String, Component> values, final Runnable task) {
        if (!this.allowed(permission)) {
            return;
        }
        super.setSlot(slot, new InventorySlot(this.item(material, name, lore, values), event -> {
            if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) {
                return;
            }
            this.later(() -> {
                if (this.visible() && this.allowed(permission) && !this.changing) {
                    task.run();
                }
            });
        }));
    }

    protected final void info(final int slot, final Material material, final WorldLocalizationEntry name,
                              final WorldLocalizationEntry lore, final Map<String, Component> values) {
        super.setSlot(slot, this.item(material, name, lore, values));
    }

    protected final Map<String, Component> value(final Object value) {
        return Map.of("%value%", value instanceof Component component ? component : Component.text(String.valueOf(value)));
    }

    protected final void message(final WorldLocalizationEntry entry) {
        super.getPlayer().sendMessage(this.text(entry));
    }

    protected final void command(final MultiWorldPermission permission, final String command) {
        if (!this.visible() || !this.allowed(permission)) {
            return;
        }
        super.getPlayer().closeInventory(InventoryCloseEvent.Reason.PLUGIN);
        super.getPlayer().performCommand(command);
    }

    /** Read a world snapshot on the global thread, and render only the latest result. */
    protected final <T> void snapshot(final Function<World, T> reader, final Consumer<T> render) {
        final long request = ++this.revision;
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                final World world = this.registered() ? this.context.getWorld() : null;
                final T result = world == null ? null : reader.apply(world);
                this.later(() -> {
                    if (this.visible() && request == this.revision) {
                        if (result == null) {
                            this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_NOT_LOADED);
                        } else {
                            render.accept(result);
                        }
                    }
                });
            } catch (final RuntimeException exception) {
                this.failed(exception);
            }
        });
    }

    protected final void change(final MultiWorldPermission permission, final Consumer<World> mutation) {
        this.change(permission, true, () -> {
            final World world = this.context.getWorld();
            if (world == null) {
                throw new IllegalStateException("World is not loaded");
            }
            mutation.accept(world);
        });
    }

    protected final void change(final MultiWorldPermission permission, final boolean loaded, final Runnable mutation) {
        if (!this.allowed(permission) || this.changing) {
            return;
        }
        this.changing = true;
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                if (!this.registered() || (loaded && !this.context.isLoaded()) || this.plugin.getBackupRegistry().isLocked(this.context)) {
                    throw new IllegalStateException("World is not available");
                }
                mutation.run();
                this.later(() -> {
                    this.changing = false;
                    this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_SUCCESS);
                    if (this.visible()) {
                        this.onUpdate();
                    }
                });
            } catch (final RuntimeException exception) {
                this.failed(exception);
            }
        });
    }

    private void failed(final RuntimeException exception) {
        this.plugin.getLogger().log(Level.WARNING, "World menu operation failed", exception);
        this.later(() -> {
            this.changing = false;
            this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED);
        });
    }

    protected final <T> void persist(final MultiWorldPermission permission, final WorldProperty property,
                                    final T value, final Consumer<T> apply) {
        this.change(permission, false, () -> {
            this.plugin.getWorldRepository().update(this.context, property, value);
            apply.accept(value);
        });
    }

    protected final void input(final MultiWorldPermission permission, final String initial,
                               final Function<String, Boolean> validator, final Consumer<String> apply) {
        if (!this.allowed(permission) || !this.visible()) {
            return;
        }
        WorldTextInputMenu.open(this.viewer, this, this.text(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_INPUT), initial,
                value -> this.allowed(permission) && validator.apply(value), apply);
    }

    protected final void navigation(final int page, final int maximum, final Consumer<Integer> move) {
        final Map<String, Component> values = Map.of("%current_page%", Component.text(page),
                "%maximal_pages%", Component.text(maximum), "%maximum_pages%", Component.text(maximum));
        super.setSlot(49, this.item(Material.PAPER, WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_LORE, values));
        this.arrow(48, page > 1, WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_LORE, WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE, () -> move.accept(page - 1));
        this.arrow(50, page < maximum, WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE, WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_LORE, () -> move.accept(page + 1));
    }

    private void arrow(final int slot, final boolean enabled, final WorldLocalizationEntry name,
                       final WorldLocalizationEntry lore, final WorldLocalizationEntry disabledName,
                       final WorldLocalizationEntry disabledLore, final Runnable move) {
        final ItemStack item = this.item(enabled ? Material.ARROW : Material.GRAY_DYE,
                enabled ? name : disabledName, enabled ? lore : disabledLore, Map.of());
        super.setSlot(slot, new InventorySlot(item, event -> {
            if (enabled && event.getClick() == ClickType.LEFT) {
                move.run();
            }
        }));
    }
}
