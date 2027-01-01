package com.dev7ex.multiworld.api.world.flag;

import com.dev7ex.multiworld.api.world.flag.defaults.*;
import java.util.List;

/** Stable references to the built-in flag definitions. */
public final class BuiltinWorldFlags {

    public static final PvpFlag PVP = new PvpFlag();
    public static final SpawnAnimalsFlag SPAWN_ANIMALS = new SpawnAnimalsFlag();
    public static final SpawnMonsterFlag SPAWN_MONSTERS = new SpawnMonsterFlag();
    public static final AutoSaveFlag AUTO_SAVE = new AutoSaveFlag();
    public static final DifficultyFlag DIFFICULTY = new DifficultyFlag();
    public static final HardcoreFlag HARDCORE = new HardcoreFlag();
    public static final ViewDistanceFlag VIEW_DISTANCE = new ViewDistanceFlag();
    public static final SimulationDistanceFlag SIMULATION_DISTANCE = new SimulationDistanceFlag();
    public static final GameModeFlag GAME_MODE = new GameModeFlag();
    public static final SpawnEntitiesFlag SPAWN_ENTITIES = new SpawnEntitiesFlag();
    public static final BlockBreakFlag BLOCK_BREAK = new BlockBreakFlag();
    public static final BlockPlaceFlag BLOCK_PLACE = new BlockPlaceFlag();
    public static final FallDamageFlag FALL_DAMAGE = new FallDamageFlag();
    public static final HungerFlag HUNGER = new HungerFlag();
    public static final ExplosionBlockDamageFlag EXPLOSION_BLOCK_DAMAGE = new ExplosionBlockDamageFlag();

    public static final InventoryFlag INVENTORY = new InventoryFlag();

    private BuiltinWorldFlags() {}

    public static List<WorldFlag<?>> values() {
        return List.of(
                PVP,
                SPAWN_ANIMALS,
                SPAWN_MONSTERS,
                AUTO_SAVE,
                DIFFICULTY,
                HARDCORE,
                VIEW_DISTANCE,
                SIMULATION_DISTANCE,
                GAME_MODE,
                SPAWN_ENTITIES,
                BLOCK_BREAK,
                BLOCK_PLACE,
                FALL_DAMAGE,
                HUNGER,
                EXPLOSION_BLOCK_DAMAGE,
                INVENTORY
        );
    }
}
