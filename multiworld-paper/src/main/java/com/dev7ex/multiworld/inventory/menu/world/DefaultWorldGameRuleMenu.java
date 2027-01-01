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

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldGameRuleMenu extends AbstractWorldContextMenu {
    private static final int PAGE_SIZE = 45;
    private String query = "";
    private int page = 1;
    private List<Entry> entries = List.of();

    public DefaultWorldGameRuleMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 6);
        this.clear(false);
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        this.snapshot(world -> Arrays.stream(GameRule.values())
                .filter(rule -> rule.getType() == Boolean.class || rule.getType() == Integer.class)
                .map(rule -> this.readEntry(world, rule))
                .flatMap(Optional::stream)
                .sorted(Comparator.comparing(entry -> entry.rule().getName()))
                .toList(), result -> {
            this.entries = result;
            this.render();
        });
    }

    /**
     * Reads a game rule only if it is available in the selected world.
     * The server may reject a globally registered game rule for a specific world.
     */
    @NotNull
    private Optional<Entry> readEntry(@NotNull final World world, @NotNull final GameRule<?> rule) {
        final Object value;
        final Object defaultValue;

        try {
            value = world.getGameRuleValue(rule);
            defaultValue = world.getGameRuleDefault(rule);

        } catch (final IllegalArgumentException exception) {
            return Optional.empty();
        }

        if (value == null || defaultValue == null) {
            return Optional.empty();
        }
        return Optional.of(new Entry(rule, value, defaultValue));
    }

    private void render() {
        this.clear(false);
        final List<Entry> filtered = this.entries.stream().filter(entry -> entry.rule().getName().toLowerCase(Locale.ROOT)
                .contains(this.query.toLowerCase(Locale.ROOT))).toList();
        final int maximum = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.min(this.page, maximum);
        final int start = (this.page - 1) * PAGE_SIZE;
        final MultiWorldPermission permission = MultiWorldPermission.COMMAND_WORLD_GAMERULE;
        for (int index = start; index < Math.min(start + PAGE_SIZE, filtered.size()); index++) {
            final Entry entry = filtered.get(index);
            final Material material = entry.value() instanceof Boolean enabled ? (enabled ? Material.LIME_DYE : Material.RED_DYE) : Material.PAPER;
            if (!this.allowed(permission)) return;
            super.setSlot(index - start, new InventorySlot(this.item(material, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_RULE_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_RULE_LORE, Map.of("%rule%", Component.text(entry.rule().getName()),
                            "%value%", Component.text(String.valueOf(entry.value())), "%default%", Component.text(String.valueOf(entry.defaultValue())))), event -> {
                if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) return;
                final boolean reset = event.getClick() == ClickType.RIGHT;
                this.later(() -> this.edit(entry, reset));
            }));
        }
        this.navigation(this.page, maximum, next -> { this.page = next; this.render(); });
        this.action(53, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_SEARCH_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_GAMERULES_SEARCH_LORE, permission, this.value(this.query.isEmpty() ? "-" : this.query),
                () -> this.input(permission, this.query, input -> input.length() <= 64,
                        input -> { this.query = input; this.page = 1; this.render(); }));
    }

    private void edit(final Entry entry, final boolean reset) {
        final MultiWorldPermission permission = MultiWorldPermission.COMMAND_WORLD_GAMERULE;
        if (!this.visible() || !this.allowed(permission)) return;
        if (reset) {
            this.change(permission, world -> set(world, entry.rule(), world.getGameRuleDefault(entry.rule())));
        } else if (entry.value() instanceof Boolean) {
            this.change(permission, world -> set(world, entry.rule(), !Boolean.TRUE.equals(world.getGameRuleValue(entry.rule()))));
        } else {
            this.input(permission, String.valueOf(entry.value()), DefaultWorldGameRuleMenu::integer,
                    value -> this.change(permission, world -> set(world, entry.rule(), Integer.parseInt(value))));
        }
    }

    private static <T> void set(final World world, final GameRule<T> rule, final Object value) {
        if (value == null || !world.setGameRule(rule, rule.getType().cast(value))) {
            throw new IllegalArgumentException("Invalid game rule value");
        }
    }

    private static boolean integer(final String value) {
        try { Integer.parseInt(value); return true; }
        catch (final NumberFormatException exception) { return false; }
    }

    private record Entry(GameRule<?> rule, Object value, Object defaultValue) {}
}
