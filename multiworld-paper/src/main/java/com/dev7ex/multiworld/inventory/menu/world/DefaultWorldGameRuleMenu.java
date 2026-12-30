package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.GameRule;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldGameRuleMenu extends AbstractWorldContextMenu {

    private static final int ROWS = 6;
    private static final int PAGE_SIZE = 45;
    private static final int SEARCH_SLOT = 53;

    private static final MultiWorldPermission PERMISSION =
            MultiWorldPermission.COMMAND_WORLD_GAMERULE;

    private static final Sound PAGE_SOUND = Sound.sound(
            Key.key("minecraft:item.book.page_turn"),
            Sound.Source.MASTER,
            1.0F,
            1.0F
    );

    private static final Sound CLICK_SOUND = Sound.sound(
            Key.key("minecraft:ui.button.click"),
            Sound.Source.MASTER,
            0.6F,
            1.2F
    );

    private List<Entry> entries = List.of();

    private String query = "";
    private int page = 1;

    public DefaultWorldGameRuleMenu(@NotNull final WorldUser viewer,
                                    @NotNull final Component title,
                                    @NotNull final WorldInventoryMenu parent,
                                    @NotNull final WorldContext context) {
        super(viewer, title, parent, context, DefaultWorldGameRuleMenu.ROWS);

        this.clear(false);
    }

    @Override
    public void onUpdate() {
        this.clear(false);

        this.snapshot(this::collectGameRules, result -> {
            this.entries = result;
            this.render();
        });
    }

    @NotNull
    private List<Entry> collectGameRules(@NotNull final World world) {
        final List<Entry> availableEntries = new ArrayList<>();

        for (final GameRule<?> gameRule : GameRule.values()) {
            if ((gameRule.getType() != Boolean.class)
                    && (gameRule.getType() != Integer.class)) {
                continue;
            }

            try {
                final Object value = world.getGameRuleValue(gameRule);
                final Object defaultValue = world.getGameRuleDefault(gameRule);

                if ((value != null) && (defaultValue != null)) {
                    availableEntries.add(new Entry(
                            gameRule,
                            value,
                            defaultValue
                    ));
                }

            } catch (final IllegalArgumentException exception) {
                // This game rule is not available in the current world.
            }
        }

        availableEntries.sort(Comparator.comparing(
                entry -> entry.rule().getName(),
                String.CASE_INSENSITIVE_ORDER
        ));

        return List.copyOf(availableEntries);
    }

    private void render() {
        this.clear(false);

        if (!this.allowed(DefaultWorldGameRuleMenu.PERMISSION)) {
            return;
        }

        final String normalizedQuery = this.query.toLowerCase(Locale.ROOT);

        final List<Entry> filteredEntries = this.entries.stream()
                .filter(entry -> entry.rule().getName()
                        .toLowerCase(Locale.ROOT)
                        .contains(normalizedQuery))
                .toList();

        final int maximumPages = Math.max(
                1,
                (filteredEntries.size() + DefaultWorldGameRuleMenu.PAGE_SIZE - 1) / DefaultWorldGameRuleMenu.PAGE_SIZE
        );

        this.page = Math.max(1, Math.min(this.page, maximumPages));

        final int startIndex = (this.page - 1) * DefaultWorldGameRuleMenu.PAGE_SIZE;
        final int endIndex = Math.min(
                startIndex + DefaultWorldGameRuleMenu.PAGE_SIZE,
                filteredEntries.size()
        );

        for (int index = startIndex; index < endIndex; index++) {
            final Entry entry = filteredEntries.get(index);

            super.setSlot(index - startIndex, new InventorySlot(
                    this.item(
                            this.resolveIcon(entry.rule()),
                            WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_RULE_NAME,
                            WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_RULE_LORE,
                            Map.of(
                                    "%rule%", Component.text(entry.rule().getName()),
                                    "%value%", this.formatValue(entry.value()),
                                    "%default%", this.formatValue(entry.defaultValue())
                            )
                    ),
                    event -> {
                        if ((event.getClick() != ClickType.LEFT)
                                && (event.getClick() != ClickType.RIGHT)) {
                            return;
                        }

                        final boolean reset = event.getClick() == ClickType.RIGHT;

                        this.later(() -> this.edit(entry, reset));
                    }
            ));
        }

        this.navigation(this.page, maximumPages, nextPage -> {
            if (nextPage == this.page) {
                return;
            }

            this.page = nextPage;
            super.getPlayer().playSound(DefaultWorldGameRuleMenu.PAGE_SOUND);

            this.render();
        });

        this.action(
                DefaultWorldGameRuleMenu.SEARCH_SLOT,
                Material.COMPASS,
                WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_SEARCH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_SEARCH_LORE,
                DefaultWorldGameRuleMenu.PERMISSION,
                this.value(this.query.isBlank() ? "-" : this.query),
                () -> {
                    super.getPlayer().playSound(DefaultWorldGameRuleMenu.CLICK_SOUND);

                    this.input(
                            DefaultWorldGameRuleMenu.PERMISSION,
                            this.query,
                            input -> input.length() <= 64,
                            input -> {
                                this.query = input;
                                this.page = 1;
                                this.render();
                            }
                    );
                }
        );
    }

    private void edit(@NotNull final Entry entry, final boolean reset) {
        if (!this.visible() || !this.allowed(DefaultWorldGameRuleMenu.PERMISSION)) {
            return;
        }

        super.getPlayer().playSound(DefaultWorldGameRuleMenu.CLICK_SOUND);

        if (reset) {
            this.change(DefaultWorldGameRuleMenu.PERMISSION, world -> this.setGameRule(
                    world,
                    entry.rule(),
                    world.getGameRuleDefault(entry.rule())
            ));
            return;
        }

        if (entry.value() instanceof Boolean) {
            this.change(DefaultWorldGameRuleMenu.PERMISSION, world -> this.setGameRule(
                    world,
                    entry.rule(),
                    !Boolean.TRUE.equals(world.getGameRuleValue(entry.rule()))
            ));
            return;
        }

        this.input(
                DefaultWorldGameRuleMenu.PERMISSION,
                String.valueOf(entry.value()),
                DefaultWorldGameRuleMenu::isValidInteger,
                input -> this.change(DefaultWorldGameRuleMenu.PERMISSION, world -> this.setGameRule(
                        world,
                        entry.rule(),
                        Integer.parseInt(input)
                ))
        );
    }

    private <T> void setGameRule(@NotNull final World world,
                                 @NotNull final GameRule<T> gameRule,
                                 final Object value) {
        if ((value == null)
                || !gameRule.getType().isInstance(value)
                || !world.setGameRule(gameRule, gameRule.getType().cast(value))) {
            throw new IllegalArgumentException(
                    "Invalid game rule value: " + gameRule.getName()
            );
        }
    }

    @NotNull
    private Material resolveIcon(@NotNull final GameRule<?> gameRule) {
        final String name = gameRule.getName()
                .toLowerCase(Locale.ROOT)
                .replace("minecraft:", "")
                .replace("_", "");

        return switch (name) {

            // World and environment
            case "dodaylightcycle", "advancedaytime" -> Material.CLOCK;
            case "doweathercycle", "advanceweather" -> Material.WATER_BUCKET;
            case "dofiretick", "firespread" -> Material.FLINT_AND_STEEL;
            case "randomtickspeed" -> Material.WHEAT_SEEDS;
            case "snowaccumulationheight" -> Material.SNOW_BLOCK;
            case "water source conversion", "watersourceconversion" -> Material.WATER_BUCKET;
            case "lavasourceconversion" -> Material.LAVA_BUCKET;

            // Players
            case "keepinventory" -> Material.CHEST;
            case "naturalregeneration" -> Material.GOLDEN_APPLE;
            case "playerssleepingpercentage" -> Material.RED_BED;
            case "doimmediaterespawn", "immediaterespawn" -> Material.RESPAWN_ANCHOR;
            case "spawnradius" -> Material.COMPASS;
            case "spectatorsgeneratechunks" -> Material.ENDER_EYE;
            case "disableelytramovementcheck" -> Material.ELYTRA;
            case "disableplayer movementcheck", "disableplayermovementcheck" -> Material.FEATHER;
            case "allowenteringnetherusingportals" -> Material.OBSIDIAN;

            // Damage
            case "falldamage" -> Material.FEATHER;
            case "firedamage" -> Material.BLAZE_POWDER;
            case "drowningdamage" -> Material.TURTLE_HELMET;
            case "freezedamage" -> Material.POWDER_SNOW_BUCKET;
            case "pvp" -> Material.IRON_SWORD;

            // Entities and spawning
            case "domobspawning", "spawnmobs" -> Material.SPAWNER;
            case "mobgriefing" -> Material.CREEPER_HEAD;
            case "maxentitycramming" -> Material.ZOMBIE_HEAD;
            case "doinsomnia", "spawnphantoms" -> Material.PHANTOM_MEMBRANE;
            case "dopatrolspawning", "spawnpatrols" -> Material.CROSSBOW;
            case "dotraderspawning", "spawnwanderingtraders" -> Material.EMERALD;
            case "dowardenspawning", "spawnwardens" -> Material.SCULK_SHRIEKER;
            case "disable raids", "disableraids", "raids" -> Material.OMINOUS_BOTTLE;
            case "universalanger" -> Material.PIGLIN_HEAD;
            case "forgiv deadplayers", "forgivdeadplayers", "forgivedeadplayers" -> Material.TOTEM_OF_UNDYING;

            // Drops and loot
            case "domobloot", "mobdrops" -> Material.ROTTEN_FLESH;
            case "dotiledrops", "blockdrops" -> Material.DIAMOND_PICKAXE;
            case "doentitydrops", "entitydrops" -> Material.ITEM_FRAME;
            case "dovinespread", "vinespread" -> Material.VINE;
            case "doholimitedcrafting", "dolimitedcrafting", "limitedcrafting" -> Material.CRAFTING_TABLE;

            // Explosions
            case "tntexplosiondropdecay", "tntexplodes" -> Material.TNT;
            case "blockexplosiondropdecay" -> Material.COBBLESTONE;
            case "mobexplosiondropdecay" -> Material.GUNPOWDER;
            case "projectilescanbreakblocks" -> Material.ARROW;

            // Commands and debugging
            case "commandblockoutput" -> Material.COMMAND_BLOCK;
            case "commandblocksenabled" -> Material.COMMAND_BLOCK;
            case "sendcommandfeedback" -> Material.PAPER;
            case "logadmincommands" -> Material.WRITABLE_BOOK;
            case "maxcommandchainlength" -> Material.CHAIN_COMMAND_BLOCK;
            case "maxcommandforkcount" -> Material.REPEATING_COMMAND_BLOCK;
            case "commandmodificationblocklimit" -> Material.STRUCTURE_BLOCK;
            case "reduceddebuginfo" -> Material.SPYGLASS;

            // Messages and notifications
            case "showdeathmessages" -> Material.SKELETON_SKULL;
            case "announceadvancements", "showadvancementmessages" -> Material.EXPERIENCE_BOTTLE;

            // Vehicles and portals
            case "maxminecartspeed", "minecartmaxspeed" -> Material.MINECART;
            case "playersnetherportaldefaultdelay" -> Material.CRYING_OBSIDIAN;
            case "playersnetherportalcreativedelay" -> Material.OBSIDIAN;

            // Miscellaneous
            case "global soundevents", "globalsoundevents" -> Material.NOTE_BLOCK;
            case "enderpearlsvanishondeath" -> Material.ENDER_PEARL;
            case "spawnchunkradius" -> Material.GRASS_BLOCK;
            case "maxblockspeed", "maxblockupdates" -> Material.REDSTONE;

            default -> Material.BOOK;
        };
    }

    @NotNull
    private Component formatValue(@NotNull final Object value) {
        if (value instanceof final Boolean enabled) {
            return this.state(enabled);
        }

        return Component.text(String.valueOf(value));
    }

    private static boolean isValidInteger(@NotNull final String input) {
        try {
            Integer.parseInt(input);
            return true;

        } catch (final NumberFormatException exception) {
            return false;
        }
    }

    private record Entry(
            GameRule<?> rule,
            Object value,
            Object defaultValue
    ) {
    }

}