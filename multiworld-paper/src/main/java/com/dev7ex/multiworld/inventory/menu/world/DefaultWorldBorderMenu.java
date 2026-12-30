package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldEditor;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.WorldBorder;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldBorderMenu extends AbstractWorldContextMenu {

    public DefaultWorldBorderMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 4);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        if (this.plugin.getScheduler().isRegionized()) {
            this.info(13, Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_FOLIA_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_FOLIA_LORE, Map.of());
            return;
        }
        this.snapshot(world -> {
            final WorldBorder border = world.getWorldBorder();
            return new State(border.getSize(), border.getCenter().getX() + " " + border.getCenter().getZ(), border.getDamageAmount(),
                    border.getDamageBuffer(), border.getWarningDistance(), border.getWarningTime());
        }, this::render);
    }

    private void render(final State state) {
        this.action(10, Material.FILLED_MAP, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_SIZE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_SIZE_LORE,
                MultiWorldPermission.GUI_WORLD_BORDER, this.value(state.size()), () -> this.input(MultiWorldPermission.GUI_WORLD_BORDER, String.valueOf(state.size()), value -> validNumber(value, 1, 59999968, false), value -> this.change(MultiWorldPermission.GUI_WORLD_BORDER, world -> WorldEditor.of(world).borderSize(Double.parseDouble(value)))));
        this.action(14, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_CENTER_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_CENTER_LORE,
                MultiWorldPermission.GUI_WORLD_BORDER, this.value(state.center()), () -> this.input(MultiWorldPermission.GUI_WORLD_BORDER, String.valueOf(state.center()), DefaultWorldBorderMenu::validCenter, value -> this.change(MultiWorldPermission.GUI_WORLD_BORDER, world -> { final String[] parts = value.trim().split("\\s+"); WorldEditor.of(world).borderCenter(Double.parseDouble(parts[0]), Double.parseDouble(parts[1])); })));
        this.action(16, Material.REDSTONE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_DAMAGE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_DAMAGE_LORE,
                MultiWorldPermission.GUI_WORLD_BORDER, this.value(state.damage()), () -> this.input(MultiWorldPermission.GUI_WORLD_BORDER, String.valueOf(state.damage()), value -> validNumber(value, 0, 100000, false), value -> this.change(MultiWorldPermission.GUI_WORLD_BORDER, world -> WorldEditor.of(world).borderDamageAmount(Double.parseDouble(value)))));
        this.action(19, Material.FEATHER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_BUFFER_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_BUFFER_LORE,
                MultiWorldPermission.GUI_WORLD_BORDER, this.value(state.buffer()), () -> this.input(MultiWorldPermission.GUI_WORLD_BORDER, String.valueOf(state.buffer()), value -> validNumber(value, 0, 59999968, false), value -> this.change(MultiWorldPermission.GUI_WORLD_BORDER, world -> WorldEditor.of(world).borderDamageBuffer(Double.parseDouble(value)))));
        this.action(21, Material.BELL, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_WARNING_DISTANCE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_WARNING_DISTANCE_LORE,
                MultiWorldPermission.GUI_WORLD_BORDER, this.value(state.warningDistance()), () -> this.input(MultiWorldPermission.GUI_WORLD_BORDER, String.valueOf(state.warningDistance()), value -> validNumber(value, 0, 1000000, true), value -> this.change(MultiWorldPermission.GUI_WORLD_BORDER, world -> WorldEditor.of(world).borderWarningDistance(Integer.parseInt(value)))));
        this.action(23, Material.CLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_WARNING_TIME_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_WARNING_TIME_LORE,
                MultiWorldPermission.GUI_WORLD_BORDER, this.value(state.warningTime()), () -> this.input(MultiWorldPermission.GUI_WORLD_BORDER, String.valueOf(state.warningTime()), value -> validNumber(value, 0, 1000000, true), value -> this.change(MultiWorldPermission.GUI_WORLD_BORDER, world -> WorldEditor.of(world).borderWarningTime(Integer.parseInt(value)))));
        this.action(25, Material.BARRIER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_RESET_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_BORDER_RESET_LORE,
                MultiWorldPermission.GUI_WORLD_BORDER, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_BORDER, world -> world.getWorldBorder().reset()));

    }

    private static boolean validCenter(final String value) {
        final String[] parts = value.trim().split("\\s+");
        return parts.length == 2 && validNumber(parts[0], -29999984, 29999984, false)
                && validNumber(parts[1], -29999984, 29999984, false);
    }

    private static boolean validNumber(final String value, final double min, final double max, final boolean integer) {
        try {
            final double number = integer ? Integer.parseInt(value) : Double.parseDouble(value);
            return Double.isFinite(number) && number >= min && number <= max;
        } catch (final NumberFormatException exception) { return false; }
    }

    private record State(double size, String center, double damage, double buffer, int warningDistance, int warningTime) {}

}
