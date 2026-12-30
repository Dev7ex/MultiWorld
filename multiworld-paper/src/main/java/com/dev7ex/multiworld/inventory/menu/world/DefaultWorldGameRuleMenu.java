package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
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
                    availableEntries.add(new Entry(gameRule, value, defaultValue));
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

            final Material material = (entry.value() instanceof final Boolean enabled)
                    ? (enabled ? Material.LIME_DYE : Material.RED_DYE)
                    : Material.PAPER;

            super.setSlot(index - startIndex, new InventorySlot(
                    this.item(
                            material,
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

                        this.later(() -> this.edit(
                                entry,
                                event.getClick() == ClickType.RIGHT
                        ));
                    }
            ));
        }

        this.navigation(this.page, maximumPages, nextPage -> {
            this.page = nextPage;
            this.render();
        });

        this.action(
                DefaultWorldGameRuleMenu.SEARCH_SLOT,
                Material.COMPASS,
                WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_SEARCH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_SEARCH_LORE,
                DefaultWorldGameRuleMenu.PERMISSION,
                this.value(this.query.isBlank() ? "-" : this.query),
                () -> this.input(
                        DefaultWorldGameRuleMenu.PERMISSION,
                        this.query,
                        input -> input.length() <= 64,
                        input -> {
                            this.query = input;
                            this.page = 1;
                            this.render();
                        }
                )
        );
    }

    private void edit(@NotNull final Entry entry, final boolean reset) {
        if (!this.visible() || !this.allowed(DefaultWorldGameRuleMenu.PERMISSION)) {
            return;
        }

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