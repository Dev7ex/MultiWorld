package com.dev7ex.multiworld.api.world.flag;

import org.bukkit.Difficulty;
import org.bukkit.World;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Supported world-local runtime controls. */
public enum WorldFlag {
    PVP, SPAWN_MONSTERS, SPAWN_ANIMALS, AUTO_SAVE, DIFFICULTY;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public List<String> valuesForCompletion() {
        return this == DIFFICULTY ? Arrays.stream(Difficulty.values()).map(Enum::name)
                .map(value -> value.toLowerCase(Locale.ROOT)).toList() : List.of("true", "false");
    }

    public boolean accepts(final String input) {
        return this.valuesForCompletion().stream().anyMatch(value -> value.equalsIgnoreCase(input));
    }

    public String read(final World world) {
        return switch (this) {
            case PVP -> String.valueOf(world.getPVP());
            case SPAWN_MONSTERS -> String.valueOf(world.getAllowMonsters());
            case SPAWN_ANIMALS -> String.valueOf(world.getAllowAnimals());
            case AUTO_SAVE -> String.valueOf(world.isAutoSave());
            case DIFFICULTY -> world.getDifficulty().name().toLowerCase(Locale.ROOT);
        };
    }

    public void apply(final World world, final String input) {
        if (!this.accepts(input)) throw new IllegalArgumentException("Invalid flag value: " + input);
        final boolean enabled = Boolean.parseBoolean(input);
        switch (this) {
            case PVP -> world.setPVP(enabled);
            case SPAWN_MONSTERS -> world.setSpawnFlags(enabled, world.getAllowAnimals());
            case SPAWN_ANIMALS -> world.setSpawnFlags(world.getAllowMonsters(), enabled);
            case AUTO_SAVE -> world.setAutoSave(enabled);
            case DIFFICULTY -> world.setDifficulty(Difficulty.valueOf(input.toUpperCase(Locale.ROOT)));
        }
    }

    public static Optional<WorldFlag> find(final String key) {
        return Arrays.stream(values()).filter(flag -> flag.key().equalsIgnoreCase(key.replace('_', '-'))).findFirst();
    }
}
