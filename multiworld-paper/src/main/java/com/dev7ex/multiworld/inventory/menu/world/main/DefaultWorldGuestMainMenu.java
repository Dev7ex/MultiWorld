package com.dev7ex.multiworld.inventory.menu.world.main;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.main.WorldGuestMainMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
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
import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 22.11.2026
 */
public class DefaultWorldGuestMainMenu extends WorldInventoryMenu implements WorldGuestMainMenu {

    private static final int PAGE_SIZE = 36;
    private static final String CURRENT_PAGE = "%current_page%";

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final int page;

    public DefaultWorldGuestMainMenu(@NotNull final Player player, @NotNull final Component title, final int page) {
        super(player, title.replaceText(builder -> builder.matchLiteral(CURRENT_PAGE).replacement(String.valueOf(page))), 6);
        this.page = page;
        this.onUpdate();
    }

    @Override
    public void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        // The guest menu has no parent.
    }

    @Override
    public void onDrag(@NotNull final InventoryDragEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onOpen(@NotNull final InventoryOpenEvent event) {
        this.onUpdate();
    }

    @Override
    public void onUpdate() {
        this.populateWorlds(super.getPlayer());
        this.populateNavigationBar(super.getPlayer());
    }

    @Override
    public List<WorldContext> getWorlds() {
        final Player player = super.getPlayer();
        return this.plugin.getWorldRegistry().getWorlds().stream()
                .filter(world -> this.canVisit(player, world))
                .sorted()
                .toList();
    }

    private boolean canVisit(@NotNull final Player player, @NotNull final WorldContext world) {
        return world.isLoaded() && MultiWorldPermission.COMMAND_WORLD_TELEPORT.isGrantedTo(player)
                && player.hasPermission("multiworld.command.world.teleport." + world.getName())
                && (MultiWorldPermission.GUI_WORLD_ACCESS_BYPASS.isGrantedTo(player)
                    || world.getAccessPolicy().permits(player.getUniqueId()));
    }

    @Override
    public void populateWorlds(@NotNull final Player player) {
        final List<WorldContext> worlds = this.getWorlds().stream()
                .skip((long) (this.page - 1) * PAGE_SIZE).limit(PAGE_SIZE).toList();
        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            if (slot >= worlds.size()) {
                super.setSlot(slot, new ItemStack(Material.AIR));
                continue;
            }
            final WorldContext world = worlds.get(slot);
            final Map<String, Component> placeholders = Map.of(
                    "%world_colored_display_name%", world.getColoredDisplayName(),
                    "%creator_name%", Component.text(world.getCreatorName()),
                    "%registration_timestamp%", Component.text(this.localizationManager.resolveDateTimeFormatter(player)
                            .format(Instant.ofEpochMilli(world.getRegistrationTimestamp()).atZone(ZoneId.systemDefault()))),
                    "%whitelist_enabled%", Component.text(world.getAccessPolicy().whitelistEnabled()),
                    "%loaded%", this.localizationManager.resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_STATUS_LOADED));
            final Material icon = world.getIcon().isItem() && !world.getIcon().isAir() ? world.getIcon() : Material.GRASS_BLOCK;
            super.setSlot(slot, new InventorySlot(this.item(player, icon,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_GUEST_WORLD_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MAIN_GUEST_WORLD_LORE, placeholders), event -> {
                if (event.getClick() != ClickType.LEFT) return;
                this.schedule(player, () -> {
                    if (this.plugin.getWorldRegistry().find(world.getKey()).filter(current -> current == world).isPresent()
                            && this.canVisit(player, world)) {
                        player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
                        player.performCommand("world teleport " + world.getName());
                    } else {
                        this.onUpdate();
                    }
                });
            }));
        }
    }

    @Override
    public void populateNavigationBar(@NotNull final Player player) {
        final int pages = Math.max(1, (this.getWorlds().size() + PAGE_SIZE - 1) / PAGE_SIZE);
        final ItemStack filler = new ItemStackBuilder(Material.GRAY_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = 36; slot < 45; slot++) super.setSlot(slot, filler.clone());

        super.setSlot(45, new InventorySlot(this.item(player, Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_NAME, WorldLocalizationEntry.ITEM_NAVIGATION_CLOSE_LORE,
                Map.of()), event -> this.schedule(player, () -> player.closeInventory(InventoryCloseEvent.Reason.PLUGIN))));
        this.registerNavigationSlot(45);
        super.setSlot(49, this.item(player, Material.PAPER, WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_LORE, Map.of(
                        CURRENT_PAGE, Component.text(this.page), "%maximal_pages%", Component.text(pages))));
        this.pageButton(player, 48, this.page - 1, this.page > 1, true);
        this.pageButton(player, 50, this.page + 1, this.page < pages, false);
    }

    private void pageButton(@NotNull final Player player, final int slot, final int target,
                            final boolean enabled, final boolean previous) {
        final WorldLocalizationEntry name = previous
                ? (enabled ? WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME : WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME)
                : (enabled ? WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME : WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_NAME);
        final WorldLocalizationEntry lore = previous
                ? (enabled ? WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_LORE : WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE)
                : (enabled ? WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE : WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_LORE);
        final ItemStack item = this.item(player, Material.ARROW, name, lore, Map.of());
        if (!enabled) {
            super.setSlot(slot, item);
            return;
        }
        super.setSlot(slot, new InventorySlot(item, event -> this.schedule(player, () -> {
            player.openInventory(new DefaultWorldGuestMainMenu(player,
                    this.localizationManager.resolveComponent(player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_GUEST_TITLE),
                    target).getInventory());
            player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
        })));
    }

    private ItemStack item(@NotNull final Player player, @NotNull final Material material,
                           @NotNull final WorldLocalizationEntry name, @NotNull final WorldLocalizationEntry lore,
                           @NotNull final Map<String, Component> placeholders) {
        return new ItemStackBuilder(material).editMeta(ItemMeta.class, meta -> {
            meta.displayName(this.replace(this.localizationManager.resolveComponent(player, name), placeholders));
            meta.lore(this.localizationManager.resolveItemLore(player, lore).stream()
                    .map(line -> this.replace(line, placeholders)).toList());
        }).build();
    }

    private Component replace(@NotNull final Component template, @NotNull final Map<String, Component> placeholders) {
        Component result = template;
        for (final Map.Entry<String, Component> entry : placeholders.entrySet()) {
            result = result.replaceText(builder -> builder.matchLiteral(entry.getKey()).replacement(entry.getValue()));
        }
        return result.decoration(TextDecoration.ITALIC, false);
    }

    private void schedule(@NotNull final Player player, @NotNull final Runnable action) {
        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (!this.isDismissalRequested() && player.isOnline()
                    && player.getOpenInventory().getTopInventory() == this.getInventory()
                    && MultiWorldPermission.COMMAND_WORLD_GUI.isGrantedTo(player)) {
                action.run();
            }
        });
    }

}
