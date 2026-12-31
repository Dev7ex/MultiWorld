package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldEditor;
import com.dev7ex.multiworld.api.world.WorldProperty;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import org.bukkit.World;
import net.kyori.adventure.text.Component;
import org.bukkit.Difficulty;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldRuntimeMenu extends AbstractWorldContextMenu {

    public DefaultWorldRuntimeMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 5);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.snapshot(world -> new State(world.getDifficulty(), world.getPVP(), world.isHardcore(), world.isAutoSave(),
                world.getAllowMonsters(), world.getAllowAnimals(), world.getViewDistance(), world.getSimulationDistance()), this::render);
    }

    private void render(final State state) {
        final MultiWorldPermission permission = MultiWorldPermission.GUI_WORLD_RUNTIME;
        this.action(13, Material.WITHER_SKELETON_SKULL, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_HARDCORE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_HARDCORE_LORE, permission, this.value(this.state(state.hardcore())),
                () -> this.change(permission, world -> WorldEditor.of(world).hardcore(!world.isHardcore())));
        if (this.plugin.getScheduler().isRegionized()) {
            this.info(31, Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_FOLIA_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_FOLIA_LORE, Map.of());
            return;
        }
        this.action(10, Material.IRON_SWORD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_PVP_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_PVP_LORE, permission, this.value(this.state(state.pvp())),
                () -> this.change(permission, world -> this.setFlag(world, WorldFlag.PVP, String.valueOf(!world.getPVP()))));
        this.action(16, Material.ZOMBIE_HEAD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_DIFFICULTY_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_DIFFICULTY_LORE, permission, this.value(state.difficulty()),
                () -> this.change(permission, world -> {
                    final Difficulty[] difficulties = Difficulty.values();
                    this.setFlag(world, WorldFlag.DIFFICULTY, difficulties[(world.getDifficulty().ordinal() + 1) % difficulties.length].name());
                }));
        this.action(19, Material.CHEST, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_AUTO_SAVE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_AUTO_SAVE_LORE, permission, this.value(this.state(state.autoSave())),
                () -> this.change(permission, world -> this.setFlag(world, WorldFlag.AUTO_SAVE, String.valueOf(!world.isAutoSave()))));
        this.action(22, Material.ROTTEN_FLESH, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_MONSTERS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_MONSTERS_LORE, permission, this.value(this.state(state.monsters())),
                () -> this.change(permission, world -> this.setFlag(world, WorldFlag.SPAWN_MONSTERS, String.valueOf(!world.getAllowMonsters()))));
        this.action(25, Material.WHEAT, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_ANIMALS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_ANIMALS_LORE, permission, this.value(this.state(state.animals())),
                () -> this.change(permission, world -> this.setFlag(world, WorldFlag.SPAWN_ANIMALS, String.valueOf(!world.getAllowAnimals()))));
        this.action(28, Material.SPYGLASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_VIEW_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_VIEW_LORE, permission, this.value(state.view()),
                () -> this.input(permission, String.valueOf(state.view()), value -> validDistance(value),
                        value -> this.change(permission, world -> WorldEditor.of(world).viewDistance(Integer.parseInt(value)))));
        this.action(30, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_SIMULATION_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_SIMULATION_LORE, permission, this.value(state.simulation()),
                () -> this.input(permission, String.valueOf(state.simulation()), value -> validDistance(value),
                        value -> this.change(permission, world -> WorldEditor.of(world).simulationDistance(Integer.parseInt(value)))));
        this.action(34, Material.SPAWNER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_SPAWN_LIMITS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_SPAWN_LIMITS_LORE, permission, Map.of(),
                () -> this.open(() -> new DefaultWorldSpawnLimitMenu(this.viewer, this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_LIMITS_TITLE), this, this.context)));
    }

    private void setFlag(final World world, final WorldFlag flag, final String value) {
        final String previous = flag.read(world);
        final var flags = this.context.getFlags().with(flag, value);
        flag.apply(world, value);
        try {
            this.plugin.getWorldRepository().update(this.context, WorldProperty.FLAGS, flags);
            this.context.setFlags(flags);
        } catch (final RuntimeException exception) {
            flag.apply(world, previous);
            throw exception;
        }
    }

    private static boolean validDistance(final String value) {
        try {
            final int distance = Integer.parseInt(value);
            return distance >= 2 && distance <= 32;
        } catch (final NumberFormatException exception) {
            return false;
        }
    }

    private record State(Difficulty difficulty, boolean pvp, boolean hardcore, boolean autoSave, boolean monsters,
                         boolean animals, int view, int simulation) {}

}
