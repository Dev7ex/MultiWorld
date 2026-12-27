package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.anvil.AnvilGUI;
import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldCreateMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldEnvironmentSelectMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldGeneratorSelectMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldTypeSelectMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.WorldType;
import io.papermc.paper.registry.keys.SoundEventKeys;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
@Getter(AccessLevel.PUBLIC)
@Setter(AccessLevel.PUBLIC)
public class DefaultWorldCreateMenu extends WorldInventoryMenu implements WorldCreateMenu {

    private static final int ROWS = 6;

    private static final int SELECT_ENVIRONMENT_SLOT = 10;
    private static final int WORLD_NAME_SLOT = 13;
    private static final int GENERATE_STRUCTURES_SLOT = 16;

    private static final int WORLD_TYPE_SLOT = 20;
    private static final int HARDCORE_MODE_SLOT = 24;

    private static final int FINALIZE_SLOT = 31;

    private static final int GENERATOR_SLOT = 38;
    private static final int SEED_SLOT = 42;

    private static final int BACK_MENU_SLOT = 45;

    private static final Pattern WORLD_NAME_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();

    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final WorldRegistry worldRegistry = this.plugin.getWorldRegistry();

    private final WorldInventoryMenu previousMenu;

    private String worldName = "";
    private WorldEnvironment environment = WorldEnvironment.NORMAL;
    private WorldType worldType = WorldType.NORMAL;

    private boolean generateStructures = true;
    private boolean hardcoreMode;

    private long seed = ThreadLocalRandom.current().nextLong();
    private String generatorName = "";

    public DefaultWorldCreateMenu(@NotNull final Player player,
                                  @NotNull final Component title,
                                  @Nullable final WorldInventoryMenu previousMenu) {
        super(player, title, DefaultWorldCreateMenu.ROWS);

        this.previousMenu = previousMenu;

        this.populateBorder();
        this.populateClickableItems(player);
    }

    @Override
    public void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        super.getPlayer().playSound(Sound.sound()
                .type(SoundEventKeys.BLOCK_BARREL_CLOSE)
                .build());
    }

    @Override
    public void onDrag(@NotNull final InventoryDragEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onOpen(@NotNull final InventoryOpenEvent event) {
        this.onUpdate();

        super.getPlayer().playSound(Sound.sound()
                .type(SoundEventKeys.BLOCK_BARREL_OPEN)
                .build());
    }

    @Override
    public void onUpdate() {
        this.populateClickableItems(super.getPlayer());
    }

    @Override
    public void populateClickableItems(@NotNull final Player player) {
        final Map<String, Component> placeholders = this.getPlaceholders();

        super.setSlot(DefaultWorldCreateMenu.SELECT_ENVIRONMENT_SLOT, new InventorySlot(this.createItem(
                player,
                Material.REPEATER,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_ENVIRONMENT_SELECT_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_ENVIRONMENT_SELECT_LORE,
                placeholders
        ), event -> this.openMenu(player, () -> {
            final WorldEnvironmentSelectMenu environmentSelectMenu = new DefaultWorldEnvironmentSelectMenu(
                    player,
                    this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_TITLE),
                    this
            );

            environmentSelectMenu.setSelectedEnvironment(this.environment);

            return environmentSelectMenu.getInventory();
        })));

        super.setSlot(DefaultWorldCreateMenu.WORLD_NAME_SLOT, new InventorySlot(this.createItem(
                player,
                Material.NAME_TAG,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_NAME_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_NAME_LORE,
                placeholders
        ), event -> this.openInput(
                player,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_TITLE,
                this.worldName,
                input -> {
                    if (!DefaultWorldCreateMenu.WORLD_NAME_PATTERN.matcher(input).matches()) {
                        return WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_INVALID;
                    }

                    if (this.worldRegistry.find(input).isPresent()) {
                        return WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_ALREADY_EXISTS;
                    }

                    this.worldName = input;
                    return null;
                }
        )));

        super.setSlot(DefaultWorldCreateMenu.GENERATE_STRUCTURES_SLOT, this.createToggleSlot(
                player,
                this.generateStructures,
                Material.STRUCTURE_VOID,
                Material.BARRIER,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_ENABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_ENABLED_LORE,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_DISABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_DISABLED_LORE,
                () -> this.generateStructures = !this.generateStructures
        ));

        super.setSlot(DefaultWorldCreateMenu.WORLD_TYPE_SLOT, new InventorySlot(this.createItem(
                player,
                Material.GRASS_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_TYPE_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_TYPE_LORE,
                placeholders
        ), event -> this.openMenu(player, () -> {
            final WorldTypeSelectMenu typeSelectMenu = new DefaultWorldTypeSelectMenu(
                    player,
                    this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_TITLE),
                    this
            );

            typeSelectMenu.setSelectedType(this.worldType);

            return typeSelectMenu.getInventory();
        })));

        super.setSlot(DefaultWorldCreateMenu.HARDCORE_MODE_SLOT, this.createToggleSlot(
                player,
                this.hardcoreMode,
                Material.WITHER_SKELETON_SKULL,
                Material.SKELETON_SKULL,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_ENABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_ENABLED_LORE,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_DISABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_DISABLED_LORE,
                () -> this.hardcoreMode = !this.hardcoreMode
        ));

        super.setSlot(DefaultWorldCreateMenu.FINALIZE_SLOT, new InventorySlot(this.createItem(
                player,
                Material.LIME_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_FINALIZE_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_FINALIZE_LORE,
                placeholders
        ), event -> this.createWorld(player)));

        super.setSlot(DefaultWorldCreateMenu.GENERATOR_SLOT, new InventorySlot(this.createItem(
                player,
                Material.BEACON,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_GENERATOR_SELECT_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_GENERATOR_SELECT_LORE,
                placeholders
        ), event -> {
            if (event.isRightClick()) {
                this.generatorName = "";
                this.onUpdate();
                this.playClickSound(player);
                return;
            }

            this.openMenu(player, () -> {
                final WorldGeneratorSelectMenu generatorSelectMenu = new DefaultWorldGeneratorSelectMenu(
                        player,
                        this.localizationManager.resolveComponent(player,
                                WorldLocalizationEntry.INVENTORY_WORLD_GENERATOR_SELECT_TITLE),
                        this,
                        1
                );

                return generatorSelectMenu.getInventory();
            });
        }));

        super.setSlot(DefaultWorldCreateMenu.SEED_SLOT, new InventorySlot(this.createItem(
                player,
                Material.WHEAT_SEEDS,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_SEED_INPUT_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_SEED_INPUT_LORE,
                placeholders
        ), event -> {
            if (event.isRightClick()) {
                this.seed = ThreadLocalRandom.current().nextLong();
                this.onUpdate();
                this.playClickSound(player);
                return;
            }

            this.openInput(
                    player,
                    WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_SEED_TITLE,
                    String.valueOf(this.seed),
                    input -> {
                        try {
                            this.seed = Long.parseLong(input);
                            return null;

                        } catch (final NumberFormatException exception) {
                            return WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_SEED_INVALID;
                        }
                    }
            );
        }));

        super.setSlot(DefaultWorldCreateMenu.BACK_MENU_SLOT, new InventorySlot(this.createItem(
                player,
                Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE,
                Map.of()
        ), event -> {
            if (this.previousMenu == null) {
                player.getScheduler().run(this.plugin,
                        task -> player.closeInventory(), null);
                return;
            }

            this.openMenu(player, this.previousMenu::getInventory);
        }));
    }

    private void populateBorder() {
        final ItemStack filler = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, itemMeta -> itemMeta.setHideTooltip(true))
                .build();

        for (int slot = 0; slot < DefaultWorldCreateMenu.ROWS * 9; slot++) {
            final int row = slot / 9;
            final int column = slot % 9;

            if ((row == 0) || (row == DefaultWorldCreateMenu.ROWS - 1) || (column == 0) || (column == 8)) {
                super.setSlot(slot, filler.clone());
            }
        }
    }

    @NotNull
    private Map<String, Component> getPlaceholders() {
        return Map.of(
                "%world_name%", Component.text(this.worldName.isBlank() ? "-" : this.worldName),
                "%world_environment%", Component.text(this.environment.name()),
                "%world_type%", Component.text(this.worldType.name()),
                "%structures%", Component.text(this.generateStructures,
                        this.generateStructures ? NamedTextColor.GREEN : NamedTextColor.RED),
                "%hardcore%", Component.text(this.hardcoreMode,
                        this.hardcoreMode ? NamedTextColor.GREEN : NamedTextColor.RED),
                "%seed%", Component.text(this.seed),
                "%generator%", Component.text(
                        (this.generatorName == null || this.generatorName.isBlank())
                                ? "-"
                                : this.generatorName)
        );
    }

    @NotNull
    private InventorySlot createToggleSlot(@NotNull final Player player,
                                           final boolean enabled,
                                           @NotNull final Material enabledMaterial,
                                           @NotNull final Material disabledMaterial,
                                           @NotNull final WorldLocalizationEntry enabledName,
                                           @NotNull final WorldLocalizationEntry enabledLore,
                                           @NotNull final WorldLocalizationEntry disabledName,
                                           @NotNull final WorldLocalizationEntry disabledLore,
                                           @NotNull final Runnable action) {
        return new InventorySlot(this.createItem(
                player,
                enabled ? enabledMaterial : disabledMaterial,
                enabled ? enabledName : disabledName,
                enabled ? enabledLore : disabledLore,
                this.getPlaceholders()
        ), event -> {
            action.run();
            this.onUpdate();
            this.playClickSound(player);
        });
    }

    @NotNull
    private ItemStack createItem(@NotNull final Player player,
                                 @NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry nameEntry,
                                 @NotNull final WorldLocalizationEntry loreEntry,
                                 @NotNull final Map<String, Component> placeholders) {
        final Component displayName = this.replacePlaceholders(
                this.localizationManager.resolveComponent(player, nameEntry),
                placeholders
        );

        final List<Component> lore = this.localizationManager.resolveItemLore(player, loreEntry)
                .stream()
                .map(component -> this.replacePlaceholders(component, placeholders))
                .toList();

        return new ItemStackBuilder(material)
                .editMeta(ItemMeta.class, itemMeta -> {
                    itemMeta.displayName(displayName);
                    itemMeta.lore(lore);
                })
                .build();
    }

    @NotNull
    private Component replacePlaceholders(@NotNull final Component component,
                                          @NotNull final Map<String, Component> placeholders) {
        Component resolvedComponent = component;

        for (final Map.Entry<String, Component> placeholder : placeholders.entrySet()) {
            resolvedComponent = resolvedComponent.replaceText(builder -> builder
                    .matchLiteral(placeholder.getKey())
                    .replacement(placeholder.getValue()));
        }

        return resolvedComponent.decoration(TextDecoration.ITALIC, false);
    }

    private void openInput(@NotNull final Player player,
                           @NotNull final WorldLocalizationEntry titleEntry,
                           @NotNull final String initialValue,
                           @NotNull final Function<String, WorldLocalizationEntry> inputHandler) {
        player.getScheduler().run(this.plugin, task -> new AnvilGUI.Builder()
                .plugin(this.plugin)
                .title(PlainTextComponentSerializer.plainText().serialize(
                        this.localizationManager.resolveComponent(player, titleEntry)))
                .text(initialValue)
                .onClick((slot, stateSnapshot) -> {
                    if (slot != AnvilGUI.Slot.OUTPUT) {
                        return List.of();
                    }
                    final String input = stateSnapshot.getText();
                    final WorldLocalizationEntry failure = inputHandler.apply(input);

                    if (failure != null) {
                        stateSnapshot.getPlayer().playSound(Sound.sound()
                                .type(SoundEventKeys.BLOCK_NOTE_BLOCK_BASS)
                                .build());

                        return List.of(AnvilGUI.ResponseAction.replaceInputText(
                                PlainTextComponentSerializer.plainText().serialize(
                                        this.localizationManager.resolveComponent(player, failure))
                        ));
                    }

                    return AnvilGUI.Response.close();
                })
                .onClose(stateSnapshot -> player.getScheduler().run(this.plugin, scheduledTask -> {
                    final InventoryType inventoryType = player.getOpenInventory()
                            .getTopInventory()
                            .getType();

                    if ((inventoryType != InventoryType.CRAFTING)
                            && (inventoryType != InventoryType.CREATIVE)) {
                        return;
                    }

                    player.openInventory(this.getInventory());
                }, null))
                .open(player), null);
    }

    private void createWorld(@NotNull final Player player) {
        if (!DefaultWorldCreateMenu.WORLD_NAME_PATTERN.matcher(this.worldName).matches()) {
            player.sendMessage(this.localizationManager.resolveComponent(player,
                    WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_INVALID));
            return;
        }

        if (this.worldRegistry.find(this.worldName).isPresent()) {
            player.sendMessage(this.localizationManager.resolveComponent(player,
                    WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_ALREADY_EXISTS));
            return;
        }

        final StringBuilder command = new StringBuilder("world create ")
                .append(this.worldName)
                .append(" ").append(this.environment.name())
                .append(" --world-type ").append(this.worldType.name())
                .append(" --seed ").append(this.seed)
                .append(" --structures ").append(this.generateStructures)
                .append(" --hardcore ").append(this.hardcoreMode);

        if ((this.generatorName != null) && !this.generatorName.isBlank()) {
            command.append(" --generator ").append(this.generatorName);
        }

        player.getScheduler().run(this.plugin, task -> {
            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            player.performCommand(command.toString());
        }, null);
    }

    private void openMenu(@NotNull final Player player,
                          @NotNull final Supplier<Inventory> inventorySupplier) {
        player.getScheduler().run(this.plugin, task -> {
            player.openInventory(inventorySupplier.get());
            this.playClickSound(player);
        }, null);
    }

    private void playClickSound(@NotNull final Player player) {
        player.playSound(Sound.sound()
                .type(SoundEventKeys.UI_BUTTON_CLICK)
                .build());
    }

}