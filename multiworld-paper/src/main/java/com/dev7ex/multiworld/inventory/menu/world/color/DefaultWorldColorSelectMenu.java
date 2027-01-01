package com.dev7ex.multiworld.inventory.menu.world.color;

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
import com.dev7ex.multiworld.api.inventory.menu.world.color.WorldColorSelectMenu;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;

import java.util.function.Consumer;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
public class DefaultWorldColorSelectMenu extends WorldInventoryMenu implements WorldColorSelectMenu {

    private static final int ROWS = 4;
    private static final int[] COLOR_SLOTS = {1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 21, 23};

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldUser viewer;
    private final WorldInventoryMenu parent;
    private final Consumer<TextColor> selectionHandler;
    private TextColor selectedColor;

    public DefaultWorldColorSelectMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                       @NotNull final WorldInventoryMenu parent,
                                       @NotNull final TextColor selectedColor,
                                       @NotNull final Consumer<TextColor> selectionHandler) {
        super(Objects.requireNonNull(viewer.getEntity(), "Viewer must be online"), title, ROWS);
        this.viewer = viewer;
        this.parent = parent;
        this.selectedColor = selectedColor;
        this.selectionHandler = selectionHandler;
        this.onUpdate();
    }

    @Override
    @NotNull
    public TextColor getSelectedColor() {
        return this.selectedColor;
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
        final DyeColor[] colors = DyeColor.values();
        for (int index = 0; index < colors.length; index++) {
            final DyeColor dye = colors[index];
            final Material material = Material.valueOf(dye.name() + "_DYE");
            final TextColor color = TextColor.color(dye.getColor().asRGB());
            final Component name = this.localizationManager.resolveComponent(super.getPlayer(), this.getColorName(dye)).color(color);
            final Map<String, Component> placeholders = Map.of(
                    "%color_name%", name,
                    "%color_hex%", Component.text(color.asHexString(), color)
            );
            final ItemStack item = this.createItem(material,
                    WorldLocalizationEntry.INVENTORY_WORLD_COLOR_SELECT_ITEM_COLOR_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_COLOR_SELECT_ITEM_COLOR_LORE, placeholders);
            item.editMeta(meta -> meta.setEnchantmentGlintOverride(color.equals(this.selectedColor)));
            super.setSlot(COLOR_SLOTS[index], new InventorySlot(item, event -> this.runOnViewer(() -> {
                this.selectionHandler.accept(color);
                this.selectedColor = color;
                this.parent.onUpdate();
                this.onUpdate();
                this.playClickSound();
            })));
        }
        final ItemStack separator = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = 27; slot < 36; slot++) {
            super.setSlot(slot, separator.clone());
        }
        super.setSlot(27, new InventorySlot(this.createItem(Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE, Map.of()), event -> this.openParent()));
        super.registerNavigationSlot(27);
        super.setSlot(31, this.createItem(Material.PAPER,
                WorldLocalizationEntry.INVENTORY_WORLD_COLOR_SELECT_ITEM_SELECTED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_COLOR_SELECT_ITEM_SELECTED_LORE,
                Map.of("%color_hex%", Component.text(this.selectedColor.asHexString(), this.selectedColor))));
    }

    @NotNull
    private WorldLocalizationEntry getColorName(@NotNull final DyeColor dye) {
        return WorldLocalizationEntry.valueOf("INVENTORY_WORLD_COLOR_SELECT_COLOR_" + dye.name());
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
