package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.world.generator.BuiltinWorldGenerator;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldGeneratorSelectMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.util.BukkitUtil;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import io.papermc.paper.registry.keys.SoundEventKeys;
import lombok.AccessLevel;
import lombok.Getter;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Dev7ex
 * @since 28.12.2026
 */
public class DefaultWorldGeneratorSelectMenu extends WorldInventoryMenu implements WorldGeneratorSelectMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;
    private static final int NAVIGATION_ROW_START = AMOUNT_PER_PAGE + 9;

    private static final int BACK_SLOT = NAVIGATION_ROW_START;
    private static final int PREVIOUS_PAGE_SLOT = NAVIGATION_ROW_START + 1;
    private static final int DEFAULT_GENERATOR_SLOT = NAVIGATION_ROW_START + 3;
    private static final int OVERVIEW_SLOT = NAVIGATION_ROW_START + 4;
    private static final int NEXT_PAGE_SLOT = NAVIGATION_ROW_START + 7;

    private static final String DEFAULT_GENERATOR = "";
    private static final String GENERATOR_KEY_PLACEHOLDER = "%generator_key%";

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldGeneratorRegistry generatorRegistry = this.plugin.getGeneratorRegistry();
    private final DefaultWorldCreateMenu parent;

    @Getter(AccessLevel.PUBLIC)
    private int page;

    public DefaultWorldGeneratorSelectMenu(@NotNull final Player player,
                                           @NotNull final Component title,
                                           @NotNull final DefaultWorldCreateMenu parent,
                                           final int page) {
        super(player, title, ROWS);
        this.parent = parent;
        this.page = Math.max(1, page);

        final ItemStack separator = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                .build();

        for (int slot = AMOUNT_PER_PAGE; slot < NAVIGATION_ROW_START; slot++) {
            super.setSlot(slot, separator.clone());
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
    public void populateNavigationBar(@NotNull Player player) {

    }

    @Override
    public void populateGenerators(@NotNull Player player) {

    }

    @NotNull
    public List<String> getGenerators() {
        return this.generatorRegistry.getProviders().stream()
                .map(provider -> provider.key().toString())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    @NotNull
    public String getSelectedGenerator() {
        return Objects.toString(this.parent.getGeneratorName(), DEFAULT_GENERATOR);
    }

    public void populateClickableItems(@NotNull final Player player) {
        final List<String> generators = this.getGenerators();
        final int maximumPages = Math.max(1, (generators.size() + AMOUNT_PER_PAGE - 1) / AMOUNT_PER_PAGE);

        this.page = Math.min(this.page, maximumPages);

        for (int slot = 0; slot < AMOUNT_PER_PAGE; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        final int start = (this.page - 1) * AMOUNT_PER_PAGE;
        final int end = Math.min(start + AMOUNT_PER_PAGE, generators.size());

        for (int index = start; index < end; index++) {
            final String generator = generators.get(index);

            super.setSlot(index - start, this.createGeneratorSlot(player, generator, this.resolveGeneratorIcon(generator),
                    WorldLocalizationEntry.INVENTORY_WORLD_GENERATOR_SELECT_ITEM_GENERATOR_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_GENERATOR_SELECT_ITEM_GENERATOR_LORE));
        }

        super.setSlot(BACK_SLOT, this.createNavigationSlot(player, Material.ARROW,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE,
                Map.of(), this::openParent));

        super.setSlot(DEFAULT_GENERATOR_SLOT, this.createGeneratorSlot(player, DEFAULT_GENERATOR, Material.GRASS_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_GENERATOR_SELECT_ITEM_DEFAULT_GENERATOR_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_GENERATOR_SELECT_ITEM_DEFAULT_GENERATOR_LORE));

        super.setSlot(OVERVIEW_SLOT, this.createNavigationSlot(player, Material.PAPER,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_LORE,
                Map.of(
                        "%current_page%", String.valueOf(this.page),
                        "%maximal_pages%", String.valueOf(maximumPages)
                ), () -> {
                }));

        super.setSlot(PREVIOUS_PAGE_SLOT, new EmptyInventorySlot());

        if (this.page > 1) {
            super.setSlot(PREVIOUS_PAGE_SLOT, this.createNavigationSlot(player, Material.ARROW,
                    WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_LORE,
                    Map.of(), () -> {
                        this.page--;
                        this.onUpdate();
                    }));
        }

        super.setSlot(NEXT_PAGE_SLOT, new EmptyInventorySlot());

        if (this.page < maximumPages) {
            super.setSlot(NEXT_PAGE_SLOT, this.createNavigationSlot(player, Material.ARROW,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_LORE,
                    Map.of(), () -> {
                        this.page++;
                        this.onUpdate();
                    }));
        }
    }

    @NotNull
    private Material resolveGeneratorIcon(@NotNull final String generator) {
        for (final BuiltinWorldGenerator builtin : BuiltinWorldGenerator.values()) {
            if (builtin.getKey().toString().equals(generator)) {
                return builtin.getIcon();
            }
        }
        return Material.BEACON;
    }

    @NotNull
    private InventorySlot createGeneratorSlot(@NotNull final Player player,
                                              @NotNull final String generator,
                                              @NotNull final Material material,
                                              @NotNull final WorldLocalizationEntry name,
                                              @NotNull final WorldLocalizationEntry lore) {
        return new InventorySlot(new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(this.localizationManager.resolveComponent(player, name)
                            .replaceText(builder -> builder.matchLiteral(GENERATOR_KEY_PLACEHOLDER).replacement(generator)));

                    itemMeta.lore(this.localizationManager.resolveItemLore(player, lore,
                            Map.of(GENERATOR_KEY_PLACEHOLDER, generator)));

                    itemMeta.setEnchantmentGlintOverride(this.getSelectedGenerator().equals(generator));
                }).build(), event -> {
            this.parent.setGeneratorName(generator);
            this.parent.onUpdate();

            player.playSound(Sound.sound().type(SoundEventKeys.UI_CARTOGRAPHY_TABLE_TAKE_RESULT).build());
            this.openParent();
        });
    }

    @NotNull
    private InventorySlot createNavigationSlot(@NotNull final Player player,
                                               @NotNull final Material material,
                                               @NotNull final WorldLocalizationEntry name,
                                               @NotNull final WorldLocalizationEntry lore,
                                               @NotNull final Map<String, String> placeholders,
                                               @NotNull final Runnable action) {
        return new InventorySlot(new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(this.localizationManager.resolveComponent(player, name));
                    itemMeta.lore(this.localizationManager.resolveItemLore(player, lore, placeholders));
                }).build(), event -> {
            player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
            action.run();
        });
    }

    private void openParent() {
        final Player player = super.getPlayer();
        final Runnable action = () -> {
            if (!player.isOnline()) {
                return;
            }

            final Inventory currentInventory = player.getOpenInventory().getTopInventory();
            final InventoryType inventoryType = currentInventory.getType();

            if (currentInventory != this.getInventory()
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
