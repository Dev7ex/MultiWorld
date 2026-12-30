package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldEditor;
import net.kyori.adventure.text.Component;
import org.bukkit.GameRule;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldTimeMenu extends AbstractWorldContextMenu {

    public DefaultWorldTimeMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 5);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.action(10, Material.SUNFLOWER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_DAY_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_DAY_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).time(1000L)));
        this.action(12, Material.CLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_NOON_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_NOON_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).time(6000L)));
        this.action(14, Material.REDSTONE_TORCH, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_SUNSET_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_SUNSET_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).time(12000L)));
        this.action(16, Material.END_ROD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_NIGHT_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_NIGHT_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).time(18000L)));
        this.action(19, Material.BUCKET, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_CLEAR_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_CLEAR_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).storm(false).thundering(false)));
        this.action(21, Material.WATER_BUCKET, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_RAIN_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_RAIN_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).storm(true).thundering(false)));
        this.action(23, Material.LIGHTNING_ROD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_THUNDER_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_THUNDER_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, Map.of(), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).storm(true).thundering(true)));
        this.snapshot(world -> new State(world.getTime(), Boolean.TRUE.equals(world.getGameRuleValue(GameRule.DO_DAYLIGHT_CYCLE)),
                Boolean.TRUE.equals(world.getGameRuleValue(GameRule.DO_WEATHER_CYCLE))), this::render);

    }

    private void render(final State state) {
        this.action(25, Material.CLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_CUSTOM_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_CUSTOM_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, this.value(state.time()), () -> this.input(MultiWorldPermission.GUI_WORLD_TIME, String.valueOf(state.time()), DefaultWorldTimeMenu::validTime, value -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).time(Long.parseLong(value)))));
        this.action(30, Material.DAYLIGHT_DETECTOR, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_DAYLIGHT_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_DAYLIGHT_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, this.value(this.state(state.daylight())), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).gameRule(GameRule.DO_DAYLIGHT_CYCLE, !Boolean.TRUE.equals(world.getGameRuleValue(GameRule.DO_DAYLIGHT_CYCLE)))));
        this.action(32, Material.WATER_BUCKET, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_WEATHER_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_TIME_WEATHER_LORE,
                MultiWorldPermission.GUI_WORLD_TIME, this.value(this.state(state.weather())), () -> this.change(MultiWorldPermission.GUI_WORLD_TIME, world -> WorldEditor.of(world).gameRule(GameRule.DO_WEATHER_CYCLE, !Boolean.TRUE.equals(world.getGameRuleValue(GameRule.DO_WEATHER_CYCLE)))));

    }

    private static boolean validTime(final String value) {
        try { final long time = Long.parseLong(value); return time >= 0 && time < 24000; }
        catch (final NumberFormatException exception) { return false; }
    }

    private record State(long time, boolean daylight, boolean weather) {}

}
