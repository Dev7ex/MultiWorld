package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldTypeSelectMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.util.BukkitUtil;
import com.dev7ex.multiworld.api.world.WorldType;
import io.papermc.paper.registry.keys.SoundEventKeys;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 08.07.2025
 */
public class DefaultWorldTypeSelectMenu extends WorldInventoryMenu implements WorldTypeSelectMenu {

    private static final int ROWS = 3;

    private static final int NORMAL_SLOT = 10;
    private static final int FLAT_SLOT = 12;
    private static final int LARGE_BIOMES_SLOT = 14;
    private static final int AMPLIFIED_SLOT = 16;
    private static final int BACK_SLOT = 22;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final DefaultWorldCreateMenu parent;

    @Getter(AccessLevel.PUBLIC)
    @Setter(AccessLevel.PUBLIC)
    private WorldType selectedType = WorldType.NORMAL;

    public DefaultWorldTypeSelectMenu(@NotNull final Player player,
                                      @NotNull final Component title,
                                      @NotNull final DefaultWorldCreateMenu parent) {
        super(player, title, DefaultWorldTypeSelectMenu.ROWS);
        this.parent = parent;
        this.selectedType = parent.getWorldType();

        final ItemStack border = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                .build();

        for (int slot = 0; slot < DefaultWorldTypeSelectMenu.ROWS * 9; slot++) {
            if (slot < 9 || slot >= (DefaultWorldTypeSelectMenu.ROWS - 1) * 9 || slot % 9 == 0 || slot % 9 == 8) {
                super.setSlot(slot, border.clone());
            }
        }

        this.populateClickableItems(player);
    }

    @Override
    public void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_CLOSE).build());

        if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            this.openParent();
        }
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
    public void onUpdate() {
        this.populateClickableItems(super.getPlayer());
    }

    @Override
    public void populateClickableItems(@NotNull final Player player) {
        super.setSlot(DefaultWorldTypeSelectMenu.NORMAL_SLOT, this.createTypeSlot(player, WorldType.NORMAL, Material.GRASS_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_NORMAL_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_NORMAL_LORE));

        super.setSlot(DefaultWorldTypeSelectMenu.FLAT_SLOT, this.createTypeSlot(player, WorldType.FLAT, Material.SLIME_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_FLAT_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_FLAT_LORE));

        super.setSlot(DefaultWorldTypeSelectMenu.LARGE_BIOMES_SLOT, this.createTypeSlot(player, WorldType.LARGE_BIOMES, Material.JUNGLE_SAPLING,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_LARGE_BIOMES_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_LARGE_BIOMES_LORE));

        super.setSlot(DefaultWorldTypeSelectMenu.AMPLIFIED_SLOT, this.createTypeSlot(player, WorldType.AMPLIFIED, Material.EMERALD_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_AMPLIFIED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_AMPLIFIED_LORE));

        super.setSlot(DefaultWorldTypeSelectMenu.BACK_SLOT, new InventorySlot(new ItemStackBuilder(Material.ARROW)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(this.localizationManager.resolveComponent(player, WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME));
                    itemMeta.lore(this.localizationManager.resolveItemLore(player, WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE));
                }).build(), event -> {
            player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
            this.openParent();
        }));
    }

    @NotNull
    private InventorySlot createTypeSlot(@NotNull final Player player,
                                         @NotNull final WorldType type,
                                         @NotNull final Material material,
                                         @NotNull final WorldLocalizationEntry name,
                                         @NotNull final WorldLocalizationEntry lore) {
        return new InventorySlot(new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(this.localizationManager.resolveComponent(player, name));
                    itemMeta.lore(this.localizationManager.resolveItemLore(player, lore));
                    itemMeta.setEnchantmentGlintOverride(this.selectedType == type);
                }).build(), event -> {
            this.selectedType = type;
            this.parent.setWorldType(type);
            this.parent.onUpdate();
            this.onUpdate();

            player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
        });
    }

    private void openParent() {
        final Player player = super.getPlayer();
        final Runnable action = () -> {
            if (!player.isOnline()) {
                return;
            }

            final InventoryType inventoryType = player.getOpenInventory().getTopInventory().getType();

            if (player.getOpenInventory().getTopInventory() != this.getInventory()
                    && inventoryType != InventoryType.CRAFTING
                    && inventoryType != InventoryType.CREATIVE) {
                return;
            }

            player.openInventory(this.parent.getInventory());
        };

        if (BukkitUtil.isFoliaPresent()) {
            player.getScheduler().run(this.plugin, task -> action.run(), null);
            return;
        }

        Bukkit.getScheduler().runTask(this.plugin, action);
    }

}
