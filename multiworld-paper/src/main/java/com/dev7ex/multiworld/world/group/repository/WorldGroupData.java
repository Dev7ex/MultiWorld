package com.dev7ex.multiworld.world.group.repository;

import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupFactory;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * @author Dev7ex
 * @since 19.12.2026
 */
record WorldGroupData(
        int id,
        @Nullable Integer parentId,
        String name,
        String displayName,
        String color,
        String icon,
        String creatorName,
        long registrationTimestamp,
        WorldFlags flags
) {

    WorldGroupData(final int id, @Nullable final Integer parentId, final String name, final String displayName,
                   final String color, final String icon, final String creatorName, final long registrationTimestamp) {
        this(id, parentId, name, displayName, color, icon, creatorName, registrationTimestamp, WorldFlags.EMPTY);
    }

    @NotNull
    static WorldGroupData from(@NotNull final WorldGroup group) {
        return new WorldGroupData(
                group.getId(),
                group.getParentId(),
                group.getName(),
                group.getDisplayName(),
                group.getColor().asHexString(),
                group.getIcon().name(),
                group.getCreatorName(),
                group.getRegistrationTimestamp(),
                group.getFlags()
        );
    }

    @NotNull
    WorldGroup toGroup(@NotNull final WorldGroupFactory factory) {
        return factory.builder()
                .id(this.id)
                .parentId(this.parentId)
                .flags(this.flags)
                .name(this.name)
                .displayName(this.displayName)
                .color(Objects.requireNonNull(TextColor.fromHexString(this.color), "color"))
                .icon(Material.valueOf(this.icon))
                .creatorName(this.creatorName)
                .registrationTimestamp(this.registrationTimestamp)
                .build();
    }

}