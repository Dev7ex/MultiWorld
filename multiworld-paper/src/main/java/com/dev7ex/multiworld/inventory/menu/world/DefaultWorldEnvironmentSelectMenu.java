package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldEnvironmentSelectMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.util.BukkitUtil;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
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
 * @since 19.06.2025
 */
public class DefaultWorldEnvironmentSelectMenu extends WorldInventoryMenu implements WorldEnvironmentSelectMenu {

    private static final int ROWS = 3;

    private static final int OVERWORLD_SLOT = 11;
    private static final int NETHER_SLOT = 13;
    private static final int THE_END_SLOT = 15;
    private static final int BACK_SLOT = 22;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final DefaultWorldCreateMenu parent;

    @Getter(AccessLevel.PUBLIC)
    @Setter(AccessLevel.PUBLIC)
    private WorldEnvironment selectedEnvironment = WorldEnvironment.NORMAL;

    public DefaultWorldEnvironmentSelectMenu(@NotNull final Player player,
                                             @NotNull final Component title,
                                             @NotNull final DefaultWorldCreateMenu parent) {
        super(player, title, DefaultWorldEnvironmentSelectMenu.ROWS);
        this.parent = parent;
        this.selectedEnvironment = parent.getEnvironment();

        final ItemStack border = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                .build();

        for (int slot = 0; slot < DefaultWorldEnvironmentSelectMenu.ROWS * 9; slot++) {
            if (slot < 9 || slot >= (DefaultWorldEnvironmentSelectMenu.ROWS - 1) * 9 || slot % 9 == 0 || slot % 9 == 8) {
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
        super.setSlot(DefaultWorldEnvironmentSelectMenu.OVERWORLD_SLOT, this.createEnvironmentSlot(player, WorldEnvironment.NORMAL, Material.GRASS_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_OVERWORLD_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_OVERWORLD_LORE));

        super.setSlot(DefaultWorldEnvironmentSelectMenu.NETHER_SLOT, this.createEnvironmentSlot(player, WorldEnvironment.NETHER, Material.NETHERRACK,
                WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_NETHER_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_NETHER_LORE));

        super.setSlot(DefaultWorldEnvironmentSelectMenu.THE_END_SLOT, this.createEnvironmentSlot(player, WorldEnvironment.THE_END, Material.END_STONE,
                WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_THE_END_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_THE_END_LORE));

        super.setSlot(DefaultWorldEnvironmentSelectMenu.BACK_SLOT, new InventorySlot(new ItemStackBuilder(Material.ARROW)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(this.localizationManager.resolveComponent(player, WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME));
                    itemMeta.lore(this.localizationManager.resolveItemLore(player, WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE));
                }).build(), event -> {
            player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
            this.openParent();
        }));
    }

    @NotNull
    private InventorySlot createEnvironmentSlot(@NotNull final Player player,
                                                @NotNull final WorldEnvironment environment,
                                                @NotNull final Material material,
                                                @NotNull final WorldLocalizationEntry name,
                                                @NotNull final WorldLocalizationEntry lore) {
        return new InventorySlot(new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(this.localizationManager.resolveComponent(player, name));
                    itemMeta.lore(this.localizationManager.resolveItemLore(player, lore));
                    itemMeta.setEnchantmentGlintOverride(this.selectedEnvironment == environment);
                }).build(), event -> {
            this.selectedEnvironment = environment;
            this.parent.setEnvironment(environment);
            this.parent.onUpdate();

            player.playSound(Sound.sound().type(SoundEventKeys.UI_CARTOGRAPHY_TABLE_TAKE_RESULT).build());
            this.openParent();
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
