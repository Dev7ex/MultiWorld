package com.dev7ex.multiworld.inventory.menu.world.user;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.user.WorldUserSelectMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.WorldUserSkin;
import com.dev7ex.multiworld.api.world.WorldContext;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldUserSelectMenu extends WorldInventoryMenu implements WorldUserSelectMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldUser viewer;
    private final WorldInventoryMenu parent;
    private final WorldContext worldContext;

    private List<UserEntry> entries = List.of();
    private int page;
    private long refreshId;
    private boolean loading;

    public DefaultWorldUserSelectMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                      @NotNull final WorldInventoryMenu parent,
                                      @NotNull final WorldContext worldContext, final int page) {
        super(Objects.requireNonNull(viewer.getEntity(), "Viewer must be online"), title, ROWS);
        this.viewer = viewer;
        this.parent = parent;
        this.worldContext = worldContext;
        this.page = Math.max(1, page);
        this.loading = true;
        this.render();
    }

    @Override
    @NotNull
    public List<WorldUser> getUsers() {
        return this.entries.stream().map(UserEntry::user).toList();
    }

    @Override
    @NotNull
    public WorldContext getWorldContext() {
        return this.worldContext;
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
        // Read live Bukkit data only on the owning entity's scheduler.
        final long request = ++this.refreshId;
        final World world = this.worldContext.getWorld();
        if (world == null) {
            this.entries = List.of();
            this.loading = false;
            this.render();
            return;
        }

        this.loading = true;
        this.render();
        final List<CompletableFuture<UserEntry>> snapshots = this.plugin.getUserRegistry().getOnlineUsers().stream()
                .map(user -> this.snapshot(user, world))
                .toList();

        CompletableFuture.allOf(snapshots.toArray(CompletableFuture[]::new)).thenRun(() -> {
            final List<UserEntry> result = snapshots.stream().map(CompletableFuture::join)
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing((UserEntry entry) -> entry.user().getName(), String.CASE_INSENSITIVE_ORDER)
                            .thenComparing(entry -> entry.user().getUniqueId()))
                    .toList();

            this.runOnViewer(() -> {
                if (request == this.refreshId) {
                    this.entries = result;
                    this.loading = false;
                    this.render();
                }
            });
        });
    }

    @NotNull
    private CompletableFuture<UserEntry> snapshot(@NotNull final WorldUser user, @NotNull final World world) {
        final CompletableFuture<UserEntry> future = new CompletableFuture<>();
        final Player entity = user.getEntity();
        if (entity == null) {
            future.complete(null);
            return future;
        }
        final var scheduledTask = this.plugin.getScheduler().runOnEntity(entity, () -> {
            try {
                if (!entity.isOnline() || !entity.getWorld().equals(world)) {
                    future.complete(null);
                    return;
                }
                final Location location = entity.getLocation();
                future.complete(new UserEntry(user, entity.getGameMode().name(), Math.round(entity.getHealth()),
                        entity.getLevel(), entity.getPing(), location.getBlockX(), location.getBlockY(), location.getBlockZ()));
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to read user snapshot", exception);
                future.complete(null);
            }
        }, () -> future.complete(null));

        scheduledTask.completion().whenComplete((ignored, failure) -> {
            if (failure != null) {
                future.complete(null);
            }
        });
        return future;
    }

    private void render() {
        final int maximumPages = Math.max(1, (this.entries.size() + AMOUNT_PER_PAGE - 1) / AMOUNT_PER_PAGE);
        this.page = Math.min(this.page, maximumPages);

        for (int slot = 0; slot < AMOUNT_PER_PAGE; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }
        final int start = (this.page - 1) * AMOUNT_PER_PAGE;
        final int end = Math.min(start + AMOUNT_PER_PAGE, this.entries.size());

        for (int index = start; index < end; index++) {
            final UserEntry entry = this.entries.get(index);
            super.setSlot(index - start, new InventorySlot(this.createUserHead(entry), event -> {
                if (event.getClick() == org.bukkit.event.inventory.ClickType.LEFT) {
                    this.teleport(entry.user());
                } else if (event.getClick() == org.bukkit.event.inventory.ClickType.RIGHT) {
                    this.pull(entry.user());
                }
            }));
        }
        this.populateNavigation(maximumPages);
        super.setSlot(53, new InventorySlot(this.createItem(Material.SPYGLASS,
                WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_REFRESH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_REFRESH_LORE, Map.of()), event -> this.onUpdate()));

        if (this.entries.isEmpty()) {
            super.setSlot(13, this.createItem(Material.PAPER,
                    this.loading ? WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_LOADING_NAME
                            : WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_EMPTY_NAME,
                    this.loading ? WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_LOADING_LORE
                            : WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_EMPTY_LORE, Map.of()));
        }
    }

    @NotNull
    private ItemStack createUserHead(@NotNull final UserEntry entry) {
        final WorldUser user = entry.user();
        final Map<String, Component> placeholders = Map.of(
                "%user_name%", Component.text(user.getName()),
                "%user_game_mode%", Component.text(entry.gameMode()),
                "%user_health%", Component.text(entry.health()),
                "%user_level%", Component.text(entry.level()),
                "%user_ping%", Component.text(entry.ping()),
                "%user_location%", Component.text(entry.x() + ", " + entry.y() + ", " + entry.z())
        );
        final ItemStack item = this.createItem(Material.PLAYER_HEAD,
                WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_USER_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_USER_SELECT_ITEM_USER_LORE, placeholders);
        final SkullMeta meta = (SkullMeta) item.getItemMeta();
        final WorldUserSkin skin = user.getSkin();

        // The stored skin is sufficient; do not make a network profile lookup.
        if (skin != null) {
            final PlayerProfile profile = Bukkit.createProfile(user.getUniqueId(), user.getName());
            profile.setProperty(new ProfileProperty("textures", skin.getValue(), skin.getSignature()));
            meta.setPlayerProfile(profile);
        }
        item.setItemMeta(meta);
        return item;
    }

    private void pull(@NotNull final WorldUser target) {
        final Player player = super.getPlayer();
        final WorldContext destinationContext = this.plugin.getWorldRegistry().find(player.getWorld()).orElse(null);
        if (destinationContext == null || target.getUniqueId().equals(this.viewer.getUniqueId())
                || MultiWorldPermission.GUI_WORLD_USER_MOVE.isDeniedTo(player)
                || !player.hasPermission("multiworld.command.world.teleport.admin")
                || MultiWorldPermission.COMMAND_WORLD_TELEPORT.isDeniedTo(player)
                || !player.hasPermission("multiworld.command.world.teleport." + destinationContext.getName())) {
            return;
        }
        final Location destination = player.getLocation();
        final Player entity = target.getEntity();
        if (entity == null) return;
        this.plugin.getScheduler().runOnEntity(entity, () -> {
            if (entity.isOnline() && entity.getWorld() == this.worldContext.getWorld()
                    && this.plugin.getWorldRegistry().find(destinationContext.getKey()).orElse(null) == destinationContext
                    && destination.getWorld() == destinationContext.getWorld()) {
                entity.teleportAsync(destination, PlayerTeleportEvent.TeleportCause.PLUGIN);
            }
        });
    }

    private void teleport(@NotNull final WorldUser target) {
        final Player player = super.getPlayer();
        if (target.getUniqueId().equals(this.viewer.getUniqueId())
                || (MultiWorldPermission.COMMAND_WORLD_TELEPORT.isDeniedTo(player) || !player.hasPermission("multiworld.command.world.teleport." + this.worldContext.getName()))) {
            return;
        }
        final Player entity = target.getEntity();
        if (entity == null) {
            this.onUpdate();
            return;
        }
        this.plugin.getScheduler().runOnEntity(entity, () -> {
            if (!entity.isOnline() || !entity.getWorld().equals(this.worldContext.getWorld())) {
                this.runOnViewer(this::onUpdate);
                return;
            }
            final Location destination = entity.getLocation();
            this.runOnViewer(() -> {
                if ((MultiWorldPermission.COMMAND_WORLD_TELEPORT.isDeniedTo(player) || !player.hasPermission("multiworld.command.world.teleport." + this.worldContext.getName()))) {
                    return;
                }
                player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
                player.teleportAsync(destination, PlayerTeleportEvent.TeleportCause.PLUGIN);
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

    private record UserEntry(WorldUser user, String gameMode, long health, int level,
                             int ping, int x, int y, int z) {
    }

}
