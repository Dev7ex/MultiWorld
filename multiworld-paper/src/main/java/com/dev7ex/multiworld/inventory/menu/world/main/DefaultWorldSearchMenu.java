package com.dev7ex.multiworld.inventory.menu.world.main;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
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

import java.util.Objects;
import java.util.function.Consumer;

/**
 * An inventory-based text input that avoids NMS and anvil dependencies.
 *
 * @author Dev7ex
 * @since 29.12.2026
 */
public final class DefaultWorldSearchMenu extends WorldInventoryMenu {

    private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyz0123456789_-.: ";
    private static final int MAX_LENGTH = 64;

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final Consumer<String> onApply;
    private final Runnable onCancel;
    private String query;
    private boolean completed;

    public DefaultWorldSearchMenu(@NotNull final Player player, @NotNull final Component title,
                                  @NotNull final String query, @NotNull final Consumer<String> onApply,
                                  @NotNull final Runnable onCancel) {
        super(player, title, 6);
        this.query = Objects.requireNonNull(query);
        this.onApply = Objects.requireNonNull(onApply);
        this.onCancel = Objects.requireNonNull(onCancel);
        this.onUpdate();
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
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            this.finish(false);
        }
    }

    @Override
    public void onUpdate() {
        this.populateClickableItems(super.getPlayer());
    }

    public void populateClickableItems(@NotNull final Player player) {
        for (int slot = 0; slot < DefaultWorldSearchMenu.CHARACTERS.length(); slot++) {
            final char character = DefaultWorldSearchMenu.CHARACTERS.charAt(slot);
            final Component display = character == ' '
                    ? this.localizationManager.resolveComponent(super.getPlayer(), WorldLocalizationEntry.INVENTORY_WORLD_SEARCH_SPACE)
                    : Component.text(String.valueOf(character).toUpperCase(java.util.Locale.ROOT));
            super.setSlot(slot, new InventorySlot(new ItemStackBuilder(Material.PAPER)
                    .editMeta(ItemMeta.class, meta -> meta.displayName(display.decoration(TextDecoration.ITALIC, false)))
                    .build(), event -> {
                if (this.query.length() < DefaultWorldSearchMenu.MAX_LENGTH) {
                    this.query += character;
                    this.onUpdate();
                    this.playClick();
                }
            }));
        }

        super.setSlot(45, new InventorySlot(this.item(Material.ARROW,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME), event -> this.finish(false)));
        super.setSlot(47, new InventorySlot(this.item(Material.SHEARS,
                WorldLocalizationEntry.INVENTORY_WORLD_SEARCH_BACKSPACE), event -> {
            if (!this.query.isEmpty()) {
                this.query = this.query.substring(0, this.query.offsetByCodePoints(this.query.length(), -1));
                this.onUpdate();
                this.playClick();
            }
        }));
        super.setSlot(49, new ItemStackBuilder(Material.BOOK)
                .editMeta(ItemMeta.class, meta -> {
                    meta.displayName(this.localizationManager.resolveComponent(super.getPlayer(),
                                    WorldLocalizationEntry.INVENTORY_WORLD_SEARCH_QUERY)
                            .replaceText(builder -> builder.matchLiteral("%search_query%")
                                    .replacement(this.query.isEmpty() ? "-" : this.query))
                            .decoration(TextDecoration.ITALIC, false));
                }).build());
        super.setSlot(51, new InventorySlot(this.item(Material.RED_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_SEARCH_CLEAR), event -> {
            this.query = "";
            this.onUpdate();
            this.playClick();
        }));
        super.setSlot(53, new InventorySlot(this.item(Material.LIME_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_SEARCH_APPLY), event -> this.finish(true)));
    }

    @NotNull
    private ItemStack item(@NotNull final Material material, @NotNull final WorldLocalizationEntry entry) {
        return new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, meta -> meta.displayName(this.localizationManager
                        .resolveComponent(super.getPlayer(), entry).decoration(TextDecoration.ITALIC, false)))
                .build();
    }

    private void playClick() {
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }

    private void finish(final boolean apply) {
        if (this.completed) {
            return;
        }

        this.completed = true;
        final Player player = super.getPlayer();
        player.getScheduler().run(this.plugin, task -> {
            final InventoryType type = player.getOpenInventory().getTopInventory().getType();
            if (!player.isOnline() || (player.getOpenInventory().getTopInventory() != this.getInventory()
                    && type != InventoryType.CRAFTING && type != InventoryType.CREATIVE)) {
                return;
            }

            if (apply) {
                this.onApply.accept(this.query);
            } else {
                this.onCancel.run();
            }
        }, null);
    }

}
