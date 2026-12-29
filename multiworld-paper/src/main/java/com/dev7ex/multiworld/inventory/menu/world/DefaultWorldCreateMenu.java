package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.anvil.AnvilGUI;
import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldCreateMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.WorldType;
import io.papermc.paper.registry.keys.SoundEventKeys;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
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
import java.util.function.Consumer;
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
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_OPEN).build());
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_BARREL_CLOSE).build());
        }
    }

    @Override
    public void onUpdate() {
        this.populateClickableItems(super.getPlayer());
    }

    @Override
    public void populateClickableItems(@NotNull final Player player) {
        final Map<String, Component> placeholders = this.getPlaceholders(player);

        this.setAction(DefaultWorldCreateMenu.SELECT_ENVIRONMENT_SLOT, Material.REPEATER,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_ENVIRONMENT_SELECT_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_ENVIRONMENT_SELECT_LORE, placeholders,
                event -> this.openMenu(player, () -> new DefaultWorldEnvironmentSelectMenu(player,
                        this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_TITLE), this).getInventory()));

        this.setAction(DefaultWorldCreateMenu.WORLD_NAME_SLOT, Material.NAME_TAG,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_NAME_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_NAME_LORE, placeholders,
                event -> this.openInput(player, WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_TITLE,
                        this.worldName, this::handleWorldName));

        super.setSlot(DefaultWorldCreateMenu.GENERATE_STRUCTURES_SLOT, this.createToggleSlot(this.generateStructures,
                Material.STRUCTURE_VOID, Material.BARRIER,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_ENABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_ENABLED_LORE,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_DISABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_STRUCTURES_DISABLED_LORE,
                placeholders, () -> this.generateStructures = !this.generateStructures));

        this.setAction(DefaultWorldCreateMenu.WORLD_TYPE_SLOT, Material.GRASS_BLOCK,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_TYPE_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_WORLD_TYPE_LORE, placeholders,
                event -> this.openMenu(player, () -> new DefaultWorldTypeSelectMenu(player,
                        this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_TITLE), this).getInventory()));

        super.setSlot(DefaultWorldCreateMenu.HARDCORE_MODE_SLOT, this.createToggleSlot(this.hardcoreMode,
                Material.WITHER_SKELETON_SKULL, Material.SKELETON_SKULL,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_ENABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_ENABLED_LORE,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_DISABLED_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_HARDCORE_DISABLED_LORE,
                placeholders, () -> this.hardcoreMode = !this.hardcoreMode));

        this.setAction(DefaultWorldCreateMenu.FINALIZE_SLOT, Material.LIME_DYE,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_FINALIZE_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_FINALIZE_LORE, placeholders,
                event -> {
                    if (event.isLeftClick() && !event.isShiftClick()) {
                        this.createWorld(player);
                    }
                });

        this.setAction(DefaultWorldCreateMenu.GENERATOR_SLOT, Material.BEACON,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_GENERATOR_SELECT_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_GENERATOR_SELECT_LORE, placeholders,
                event -> {
                    if (event.isRightClick()) {
                        this.generatorName = "";
                        this.onUpdate();
                        this.playClickSound(player);
                        return;
                    }

                    this.openMenu(player, () -> new DefaultWorldGeneratorSelectMenu(player,
                            this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_GENERATOR_SELECT_TITLE),
                            this, 1).getInventory());
                });

        this.setAction(DefaultWorldCreateMenu.SEED_SLOT, Material.WHEAT_SEEDS,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_SEED_INPUT_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_CREATE_ITEM_SEED_INPUT_LORE, placeholders,
                event -> {
                    if (event.isRightClick()) {
                        this.seed = ThreadLocalRandom.current().nextLong();
                        this.onUpdate();
                        this.playClickSound(player);
                        return;
                    }

                    this.openInput(player, WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_SEED_TITLE,
                            String.valueOf(this.seed), this::handleSeed);
                });

        this.setAction(DefaultWorldCreateMenu.BACK_MENU_SLOT, Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE, Map.of(),
                event -> {
                    if (this.previousMenu == null) {
                        this.schedule(player, () -> player.closeInventory());
                        return;
                    }
                    this.openMenu(player, this.previousMenu::getInventory);
                });
    }

    private void populateBorder() {
        final ItemStack filler = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();

        for (int slot = 0; slot < DefaultWorldCreateMenu.ROWS * 9; slot++) {
            final int row = slot / 9;
            final int column = slot % 9;
            if (row == 0 || row == DefaultWorldCreateMenu.ROWS - 1 || column == 0 || column == 8) {
                super.setSlot(slot, filler.clone());
            }
        }
    }

    @NotNull
    private Map<String, Component> getPlaceholders(@NotNull final Player player) {
        return Map.of(
                "%world_name%", this.worldName.isBlank()
                        ? this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_CREATE_VALUE_NOT_SET)
                        : Component.text(this.worldName),
                "%world_environment%", this.environmentName(player),
                "%world_type%", this.typeName(player),
                "%structures%", this.state(player, this.generateStructures),
                "%hardcore%", this.state(player, this.hardcoreMode),
                "%seed%", Component.text(this.seed),
                "%generator%", this.generatorName == null || this.generatorName.isBlank()
                        ? this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_CREATE_VALUE_DEFAULT_GENERATOR)
                        : Component.text(this.generatorName)
        );
    }

    @NotNull
    private Component environmentName(@NotNull final Player player) {
        final WorldLocalizationEntry entry = switch (this.environment) {
            case NORMAL -> WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_OVERWORLD_NAME;
            case NETHER -> WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_NETHER_NAME;
            case THE_END -> WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_THE_END_NAME;
            default -> null;
        };
        return entry == null ? Component.text(this.environment.name()) : this.plain(player, entry);
    }

    @NotNull
    private Component typeName(@NotNull final Player player) {
        final WorldLocalizationEntry entry = switch (this.worldType) {
            case NORMAL -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_NORMAL_NAME;
            case FLAT -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_FLAT_NAME;
            case LARGE_BIOMES -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_LARGE_BIOMES_NAME;
            case AMPLIFIED -> WorldLocalizationEntry.INVENTORY_WORLD_TYPE_SELECT_ITEM_AMPLIFIED_NAME;
            default -> null;
        };
        return entry == null ? Component.text(this.worldType.name()) : this.plain(player, entry);
    }

    @NotNull
    private Component plain(@NotNull final Player player, @NotNull final WorldLocalizationEntry entry) {
        return Component.text(PlainTextComponentSerializer.plainText().serialize(this.text(player, entry)));
    }

    @NotNull
    private Component state(@NotNull final Player player, final boolean enabled) {
        return this.text(player, enabled ? WorldLocalizationEntry.INVENTORY_WORLD_CREATE_VALUE_ENABLED
                : WorldLocalizationEntry.INVENTORY_WORLD_CREATE_VALUE_DISABLED);
    }

    @Nullable
    private WorldLocalizationEntry handleWorldName(@NotNull final String input) {
        if (!DefaultWorldCreateMenu.WORLD_NAME_PATTERN.matcher(input).matches()) {
            return WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_INVALID;
        }
        if (this.worldRegistry.find(input).isPresent()) {
            return WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_ALREADY_EXISTS;
        }
        this.worldName = input;
        return null;
    }

    @Nullable
    private WorldLocalizationEntry handleSeed(@NotNull final String input) {
        try {
            this.seed = Long.parseLong(input);
            return null;
        } catch (final NumberFormatException exception) {
            return WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_SEED_INVALID;
        }
    }

    private void setAction(final int slot, @NotNull final Material material,
                           @NotNull final WorldLocalizationEntry name,
                           @NotNull final WorldLocalizationEntry lore,
                           @NotNull final Map<String, Component> placeholders,
                           @NotNull final Consumer<InventoryClickEvent> action) {
        super.setSlot(slot, new InventorySlot(this.createItem(material, name, lore, placeholders), event -> {
            if (event.isLeftClick() || event.isRightClick()) {
                action.accept(event);
            }
        }));
    }

    @NotNull
    private InventorySlot createToggleSlot(final boolean enabled,
                                           @NotNull final Material enabledMaterial,
                                           @NotNull final Material disabledMaterial,
                                           @NotNull final WorldLocalizationEntry enabledName,
                                           @NotNull final WorldLocalizationEntry enabledLore,
                                           @NotNull final WorldLocalizationEntry disabledName,
                                           @NotNull final WorldLocalizationEntry disabledLore,
                                           @NotNull final Map<String, Component> placeholders,
                                           @NotNull final Runnable action) {
        return new InventorySlot(this.createItem(enabled ? enabledMaterial : disabledMaterial,
                enabled ? enabledName : disabledName, enabled ? enabledLore : disabledLore, placeholders), event -> {
            if (!event.isLeftClick() && !event.isRightClick()) {
                return;
            }
            action.run();
            this.onUpdate();
            this.playClickSound(super.getPlayer());
        });
    }

    @NotNull
    private ItemStack createItem(@NotNull final Material material,
                                 @NotNull final WorldLocalizationEntry name,
                                 @NotNull final WorldLocalizationEntry lore,
                                 @NotNull final Map<String, Component> placeholders) {
        final Player player = super.getPlayer();
        return new ItemStackBuilder(material).editMeta(ItemMeta.class, meta -> {
            meta.displayName(this.replacePlaceholders(this.text(player, name), placeholders));
            meta.lore(this.localizationManager.resolveItemLore(player, lore).stream()
                    .map(line -> this.replacePlaceholders(line, placeholders)).toList());
        }).build();
    }

    @NotNull
    private Component replacePlaceholders(@NotNull final Component component,
                                          @NotNull final Map<String, Component> placeholders) {
        Component result = component;
        for (final var entry : placeholders.entrySet()) {
            result = result.replaceText(builder -> builder.matchLiteral(entry.getKey()).replacement(entry.getValue()));
        }
        return result.decoration(TextDecoration.ITALIC, false);
    }

    @NotNull
    private Component text(@NotNull final Player player, @NotNull final WorldLocalizationEntry entry) {
        return this.localizationManager.resolveComponent(player, entry);
    }

    private void openInput(@NotNull final Player player,
                           @NotNull final WorldLocalizationEntry titleEntry,
                           @NotNull final String initialValue,
                           @NotNull final Function<String, WorldLocalizationEntry> inputHandler) {
        this.schedule(player, () -> new AnvilGUI.Builder()
                .plugin(this.plugin)
                .title(PlainTextComponentSerializer.plainText().serialize(this.text(player, titleEntry)))
                .text(initialValue)
                .onClick((slot, stateSnapshot) -> {
                    if (slot != AnvilGUI.Slot.OUTPUT) {
                        return List.of();
                    }

                    final WorldLocalizationEntry failure = inputHandler.apply(stateSnapshot.getText());
                    if (failure != null) {
                        stateSnapshot.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_NOTE_BLOCK_BASS).build());
                        return List.of(AnvilGUI.ResponseAction.replaceInputText(
                                PlainTextComponentSerializer.plainText().serialize(this.text(player, failure))));
                    }
                    return AnvilGUI.Response.close();
                })
                .onClose(stateSnapshot -> player.getScheduler().run(this.plugin, task -> {
                    final InventoryType type = player.getOpenInventory().getTopInventory().getType();
                    if (player.isOnline() && (type == InventoryType.CRAFTING || type == InventoryType.CREATIVE)) {
                        player.openInventory(this.getInventory());
                    }
                }, null))
                .open(player));
    }

    private void createWorld(@NotNull final Player player) {
        this.schedule(player, () -> {
            if (MultiWorldPermission.COMMAND_WORLD_CREATE.isDeniedTo(player)) {
                player.sendMessage(this.text(player, WorldLocalizationEntry.MESSAGE_NO_PERMISSION));
                return;
            }
            if (!DefaultWorldCreateMenu.WORLD_NAME_PATTERN.matcher(this.worldName).matches()) {
                player.sendMessage(this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_INVALID));
                return;
            }
            if (this.worldRegistry.find(this.worldName).isPresent()) {
                player.sendMessage(this.text(player, WorldLocalizationEntry.INVENTORY_WORLD_CREATE_INPUT_WORLD_NAME_ALREADY_EXISTS));
                return;
            }

            final StringBuilder command = new StringBuilder("world create ")
                    .append(this.worldName)
                    .append(" ").append(this.environment.name())
                    .append(" --world-type ").append(this.worldType.name())
                    .append(" --seed ").append(this.seed)
                    .append(" --structures ").append(this.generateStructures)
                    .append(" --hardcore ").append(this.hardcoreMode);

            if (this.generatorName != null && !this.generatorName.isBlank()) {
                command.append(" --generator ").append(this.generatorName);
            }

            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            player.performCommand(command.toString());
        });
    }

    private void openMenu(@NotNull final Player player, @NotNull final Supplier<Inventory> inventorySupplier) {
        this.schedule(player, () -> {
            player.openInventory(inventorySupplier.get());
            this.playClickSound(player);
        });
    }

    private void schedule(@NotNull final Player player, @NotNull final Runnable action) {
        player.getScheduler().run(this.plugin, task -> {
            if (player.isOnline() && player.getOpenInventory().getTopInventory() == this.getInventory()) {
                action.run();
            }
        }, null);
    }

    private void playClickSound(@NotNull final Player player) {
        player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }

}
