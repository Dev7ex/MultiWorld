package com.dev7ex.multiworld.inventory.menu.world.backup;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.user.WorldUser;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Objects;
import com.dev7ex.multiworld.api.inventory.menu.world.backup.WorldBackupDeleteMenu;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.backup.WorldBackup;
import com.dev7ex.multiworld.api.world.backup.WorldBackupRegistry;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldBackupDeleteMenu extends WorldInventoryMenu implements WorldBackupDeleteMenu {

    private static final int ROWS = 3;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldUser viewer;
    private final WorldInventoryMenu parent;
    private final WorldBackup backup;
    private boolean running;

    public DefaultWorldBackupDeleteMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                        @NotNull final WorldInventoryMenu parent,
                                        @NotNull final WorldBackup backup) {
        super(Objects.requireNonNull(viewer.getEntity(), "Viewer must be online"), title, ROWS);
        this.viewer = viewer;
        this.parent = parent;
        this.backup = backup;
        this.onUpdate();
    }

    @Override
    @NotNull
    public WorldBackup getBackup() {
        return this.backup;
    }

    @Override
    public void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onDrag(@NotNull final InventoryDragEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onOpen(@NotNull final InventoryOpenEvent event) {
        this.onUpdate();
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_OPEN).build());
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_CLOSE).build());
        if (event.getReason() != InventoryCloseEvent.Reason.PLAYER) {
            return;
        }
        final Player player = this.viewer.getEntity();
        if (player != null) {
            this.plugin.getScheduler().runOnEntity(player, () -> {
                final InventoryType type = player.getOpenInventory().getTopInventory().getType();
                if (type == InventoryType.CRAFTING || type == InventoryType.CREATIVE) {
                    this.parent.onUpdate();
                    player.openInventory(this.parent.getInventory());
                }
            });
        }
    }

    @Override
    public void onUpdate() {
        final ItemStack filler = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = 0; slot < ROWS * 9; slot++) {
            super.setSlot(slot, filler.clone());
        }
        final Map<String, Component> placeholders = Map.of(
                "%backup_name%", Component.text(this.backup.getName()),
                "%backup_date%", Component.text(this.backup.getFormattedName(this.localizationManager.resolveDateTimeFormatter(super.getPlayer()))),
                "%world_name%", Component.text(this.backup.getContext().getName())
        );

        super.setSlot(11, new InventorySlot(this.createItem(Material.GRAY_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_DELETE_ITEM_CANCEL_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_DELETE_ITEM_CANCEL_LORE, Map.of()), event -> this.openParent()));
        super.registerNavigationSlot(11);
        super.setSlot(13, this.createItem(Material.WRITABLE_BOOK,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_DELETE_ITEM_BACKUP_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_DELETE_ITEM_BACKUP_LORE, placeholders));
        super.setSlot(15, new InventorySlot(this.createItem(Material.RED_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_DELETE_ITEM_CONFIRM_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_DELETE_ITEM_CONFIRM_LORE, placeholders), event -> this.delete()));
    }

    private void delete() {
        this.runOnViewer(() -> {
            final WorldBackupRegistry registry = this.plugin.getBackupRegistry();
            final WorldContext context = this.backup.getContext();
            if (this.running || MultiWorldPermission.COMMAND_WORLD_BACKUP_DELETE.isDeniedTo(super.getPlayer())
                    || registry.isLocked(context)
                    || !registry.getBackups(context).contains(this.backup)
                    || this.plugin.getWorldRegistry().getWorlds().stream().noneMatch(world -> world == context)) {
                return;
            }
            this.running = true;
            final CompletableFuture<Boolean> future;
            try {
                future = this.plugin.getBackupFactory().delete(super.getPlayer(), this.backup);
            } catch (final RuntimeException exception) {
                this.running = false;
                this.plugin.getLogger().log(Level.WARNING, "Failed to delete backup", exception);
                return;
            }
            future.whenComplete((deleted, failure) -> {
                if (failure != null) {
                    this.plugin.getLogger().log(Level.WARNING, "Failed to delete backup", failure);
                }
                final Player player = this.viewer.getEntity();
                if (player != null) {
                    this.plugin.getScheduler().runOnEntity(player, () -> {
                        this.running = false;
                        if (Boolean.TRUE.equals(deleted) && failure == null
                                && player.getOpenInventory().getTopInventory() == this.getInventory()) {
                            this.parent.onUpdate();
                            player.openInventory(this.parent.getInventory());
                        }
                    });
                }
            });
        });
    }

    @NotNull
    private ItemStack createItem(@NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry name,
                                 @NotNull final WorldLocalizationEntry lore,
                                 @NotNull final Map<String, Component> placeholders) {
        final Player player = super.getPlayer();

        return new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, meta -> {
                    meta.displayName(this.replace(this.localizationManager.resolveComponent(player, name), placeholders));
                    meta.lore(this.localizationManager.resolveItemLore(player, lore).stream()
                            .map(line -> this.replace(line, placeholders)).toList());
                })
                .build();
    }

    @NotNull
    private Component replace(@NotNull final Component template,
                              @NotNull final Map<String, Component> placeholders) {
        Component component = template;

        for (final Map.Entry<String, Component> entry : placeholders.entrySet()) {
            component = component.replaceText(builder -> builder.matchLiteral(entry.getKey()).replacement(entry.getValue()));
        }
        return component.decoration(TextDecoration.ITALIC, false);
    }

    private void runOnViewer(@NotNull final Runnable action) {
        final Player player = this.viewer.getEntity();

        if (player == null) {
            return;
        }
        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (player.getOpenInventory().getTopInventory() == this.getInventory()) {
                action.run();
            }
        });
    }

    private void openParent() {
        this.runOnViewer(() -> {
            this.parent.onUpdate();
            super.getPlayer().openInventory(this.parent.getInventory());
        });
    }

    private void playClickSound() {
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }

}
