package com.dev7ex.multiworld.api.world.generator.structure;

import com.dev7ex.multiworld.api.world.generator.terrain.defaults.SkylandsTerrainProvider;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;

import java.util.Optional;

/**
 * Marks generated spawners and their vanilla guardian mobs.
 */
public enum SkylandsGuardian {

    SKY_SENTINEL(EntityType.SKELETON, "Sky Sentinel"),
    TEMPEST_KEEPER(EntityType.BREEZE, "Tempest Keeper");

    public static final NamespacedKey MARKER = new NamespacedKey("multiworld", "skylands_guardian");

    private final EntityType type;
    private final String displayName;

    SkylandsGuardian(final EntityType type, final String displayName) {
        this.type = type;
        this.displayName = displayName;
    }

    public EntityType type() { return this.type; }
    public String displayName() { return this.displayName; }

    public static SkylandsGuardian forLandmark(final SkylandsTerrainProvider.Landmark landmark) {
        return landmark == SkylandsTerrainProvider.Landmark.VAULT ? TEMPEST_KEEPER : SKY_SENTINEL;
    }

    public static Optional<SkylandsGuardian> find(final String value) {
        if (value == null) return Optional.empty();
        for (final SkylandsGuardian guardian : values()) {
            if (guardian.name().equals(value)) return Optional.of(guardian);
        }
        return Optional.empty();
    }
}
