package com.dev7ex.multiworld.inventory.menu.world.backup;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.backup.WorldBackupMainMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.backup.WorldBackup;
import com.dev7ex.multiworld.api.world.backup.WorldBackupRegistry;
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

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldBackupMainMenu extends WorldInventoryMenu implements WorldBackupMainMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldUser viewer;
    private final WorldInventoryMenu parent;
    private final WorldBackupRegistry backupRegistry = this.plugin.getBackupRegistry();
    private final WorldContext worldContext;

    private int page;
    private WorldBackup selectedBackup;
    private boolean running;
    private long sizeRequest;
    private Map<WorldBackup, String> sizes = Map.of();

    public DefaultWorldBackupMainMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                      @NotNull final WorldInventoryMenu parent,
                                      @NotNull final WorldContext worldContext, final int page) {
        super(Objects.requireNonNull(viewer.getEntity(), "Viewer must be online"), title, ROWS);
        this.viewer = viewer;
        this.parent = parent;
        this.worldContext = worldContext;
        this.page = Math.max(1, page);
        this.render();
    }

    @Override
    @NotNull
    public WorldContext getWorldContext() {
        return this.worldContext;
    }

    @Override
    @NotNull
    public List<WorldBackup> getBackups() {
        return List.copyOf(this.backupRegistry.getBackups(this.worldContext).descendingSet());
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
        this.render();
        final long request = ++this.sizeRequest;
        final List<WorldBackup> backups = this.getBackups();
        this.plugin.getScheduler().runAsync(() -> {
            final Map<WorldBackup, String> result = new java.util.HashMap<>();
            for (final WorldBackup backup : backups) {
                try {
                    final long bytes = java.nio.file.Files.size(backup.getPath());
                    result.put(backup, String.format(java.util.Locale.ROOT, "%.2f MiB", bytes / 1048576.0));
                } catch (final java.io.IOException | RuntimeException exception) {
                    result.put(backup, "-");
                }
            }
            this.runOnViewer(() -> {
                if (request == this.sizeRequest) {
                    this.sizes = Map.copyOf(result);
                    this.render();
                }
            });
        });
    }

    private void render() {
        final List<WorldBackup> backups = this.getBackups();
        final int maximumPages = Math.max(1, (backups.size() + AMOUNT_PER_PAGE - 1) / AMOUNT_PER_PAGE);
        this.page = Math.min(this.page, maximumPages);

        for (int slot = 0; slot < AMOUNT_PER_PAGE; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }
        if (this.selectedBackup != null && !backups.contains(this.selectedBackup)) {
            this.selectedBackup = null;
        }
        final int start = (this.page - 1) * AMOUNT_PER_PAGE;
        final int end = Math.min(start + AMOUNT_PER_PAGE, backups.size());

        for (int index = start; index < end; index++) {
            final WorldBackup backup = backups.get(index);
            final ItemStack item = this.createItem(Material.WRITABLE_BOOK,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_BACKUP_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_BACKUP_LORE,
                    this.getPlaceholders(backup));
            item.editMeta(meta -> meta.setEnchantmentGlintOverride(backup.equals(this.selectedBackup)));
            super.setSlot(index - start, new InventorySlot(item, event -> {
                if (event.isRightClick()) {
                    this.openDeleteMenu(backup);
                } else if (event.isLeftClick() && MultiWorldPermission.COMMAND_WORLD_BACKUP_RESTORE.isGrantedTo(super.getPlayer())) {
                    this.selectedBackup = backup;
                    this.render();
                    this.playClickSound();
                }
            }));
        }

        this.populateNavigation(maximumPages);
        super.setSlot(52, new EmptyInventorySlot());
        if (!backups.isEmpty() && MultiWorldPermission.COMMAND_WORLD_BACKUP_CLEAR.isGrantedTo(super.getPlayer())) {
            super.setSlot(52, new InventorySlot(this.createItem(Material.TNT, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BACKUP_CLEAR_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BACKUP_CLEAR_LORE, Map.of("%value%", Component.text(backups.size()))), event -> {
                if (event.getClick() != org.bukkit.event.inventory.ClickType.LEFT || this.running) return;
                this.runOnViewer(() -> {
                    if (MultiWorldPermission.COMMAND_WORLD_BACKUP_CLEAR.isDeniedTo(super.getPlayer())
                            || this.plugin.getWorldRegistry().find(this.worldContext.getKey()).orElse(null) != this.worldContext) return;
                    final Component title = this.localizationManager.resolveComponent(super.getPlayer(), WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BACKUP_CLEAR_TITLE);
                    super.getPlayer().openInventory(new DefaultWorldBackupClearMenu(this.viewer, title, this, this.worldContext).getInventory());
                });
            }));
        }
        super.setSlot(47, new EmptyInventorySlot());
        if (MultiWorldPermission.COMMAND_WORLD_BACKUP_CREATE.isGrantedTo(super.getPlayer())) {
            super.setSlot(47, new InventorySlot(this.createItem(Material.CHEST,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_CREATE_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_CREATE_LORE, Map.of()), event ->
                    this.runOperation(MultiWorldPermission.COMMAND_WORLD_BACKUP_CREATE,
                            () -> this.plugin.getBackupFactory().create(super.getPlayer(), this.worldContext))));
        }

        super.setSlot(51, new EmptyInventorySlot());
        if (this.selectedBackup != null && MultiWorldPermission.COMMAND_WORLD_BACKUP_RESTORE.isGrantedTo(super.getPlayer())) {
            final WorldBackup backup = this.selectedBackup;
            super.setSlot(51, new InventorySlot(this.createItem(Material.LIME_DYE,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_RESTORE_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_RESTORE_LORE,
                    this.getPlaceholders(backup)), event -> this.runOperation(MultiWorldPermission.COMMAND_WORLD_BACKUP_RESTORE, () -> {
                if (!this.getBackups().contains(backup)) {
                    return CompletableFuture.completedFuture(null);
                }
                this.selectedBackup = null;
                return this.plugin.getBackupManager().restore(super.getPlayer(), this.worldContext, backup);
            })));
        }
        super.setSlot(53, new InventorySlot(this.createItem(Material.SPYGLASS,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_REFRESH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_REFRESH_LORE, Map.of()), event -> this.onUpdate()));

        if (backups.isEmpty()) {
            super.setSlot(13, this.createItem(Material.PAPER,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_EMPTY_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_MAIN_ITEM_EMPTY_LORE, Map.of()));
        }
    }

    @NotNull
    private Map<String, Component> getPlaceholders(@NotNull final WorldBackup backup) {
        return Map.of(
                "%backup_name%", Component.text(backup.getName()),
                "%backup_size%", Component.text(this.sizes.getOrDefault(backup, "-")),
                "%backup_date%", Component.text(backup.getFormattedName(this.localizationManager.resolveDateTimeFormatter(super.getPlayer()))),
                "%world_name%", Component.text(this.worldContext.getName())
        );
    }

    private void openDeleteMenu(@NotNull final WorldBackup backup) {
        if (this.running || MultiWorldPermission.COMMAND_WORLD_BACKUP_DELETE.isDeniedTo(super.getPlayer())) {
            return;
        }
        this.runOnViewer(() -> {
            if (!this.getBackups().contains(backup)
                    || MultiWorldPermission.COMMAND_WORLD_BACKUP_DELETE.isDeniedTo(super.getPlayer())) {
                this.render();
                return;
            }
            final Component title = this.localizationManager.resolveComponent(super.getPlayer(),
                    WorldLocalizationEntry.INVENTORY_WORLD_BACKUP_DELETE_TITLE);
            super.getPlayer().openInventory(new DefaultWorldBackupDeleteMenu(this.viewer, title, this, backup).getInventory());
        });
    }

    private void runOperation(@NotNull final MultiWorldPermission permission,
                              @NotNull final Supplier<CompletableFuture<?>> operation) {
        this.runOnViewer(() -> {
            if (this.running || permission.isDeniedTo(super.getPlayer())
                    || this.backupRegistry.isLocked(this.worldContext)
                    || this.plugin.getWorldRegistry().getWorlds().stream().noneMatch(world -> world == this.worldContext)) {
                return;
            }
            this.running = true;
            final CompletableFuture<?> future;
            try {
                future = operation.get();
            } catch (final RuntimeException exception) {
                this.running = false;
                this.plugin.getLogger().log(Level.WARNING, "Failed to execute backup operation", exception);
                return;
            }
            future.whenComplete((result, failure) -> {
                if (failure != null) {
                    this.plugin.getLogger().log(Level.WARNING, "Backup operation failed", failure);
                }
                final Player player = this.viewer.getEntity();
                if (player != null) {
                    this.plugin.getScheduler().runOnEntity(player, () -> {
                        this.running = false;
                        if (player.getOpenInventory().getTopInventory() == this.getInventory()) {
                            this.render();
                        }
                    });
                }
            });
        });
    }

    private void populateNavigation(final int maximumPages) {
        final Map<String, Component> placeholders = Map.of(
                "%current_page%", Component.text(this.page),
                "%maximal_pages%", Component.text(maximumPages),
                "%maximum_pages%", Component.text(maximumPages)
        );
        final ItemStack separator = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();

        for (int slot = 36; slot < 45; slot++) {
            super.setSlot(slot, separator.clone());
        }

        super.setSlot(45, new InventorySlot(this.createItem(Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE, Map.of()), event -> this.openParent()));
        super.registerNavigationSlot(45);

        this.setPageSlot(48, this.page > 1, -1,
                WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_LORE,
                WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE);

        super.setSlot(49, this.createItem(Material.PAPER,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_LORE, placeholders));

        this.setPageSlot(50, this.page < maximumPages, 1,
                WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE,
                WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_LORE);
    }

    private void setPageSlot(final int slot, final boolean enabled, final int offset,
                             @NotNull final WorldLocalizationEntry name,
                             @NotNull final WorldLocalizationEntry lore,
                             @NotNull final WorldLocalizationEntry disabledName,
                             @NotNull final WorldLocalizationEntry disabledLore) {
        final ItemStack item = this.createItem(enabled ? Material.ARROW : Material.GRAY_DYE,
                enabled ? name : disabledName, enabled ? lore : disabledLore, Map.of());

        super.setSlot(slot, new InventorySlot(item, event -> {
            if (enabled) {
                this.page += offset;
                this.render();
                this.playClickSound();
            }
        }));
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
