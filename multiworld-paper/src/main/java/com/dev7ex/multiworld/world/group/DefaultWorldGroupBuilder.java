package com.dev7ex.multiworld.world.group;

import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupBuilder;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author Dev7ex
 * @since 16.10.2025
 */
@Setter(AccessLevel.PUBLIC)
@Accessors(fluent = true, chain = true)
@NoArgsConstructor(access = AccessLevel.PACKAGE)
public class DefaultWorldGroupBuilder implements WorldGroupBuilder {

    private int id = -1;

    @Nullable
    private Integer parentId;

    @NonNull
    private WorldFlags flags = WorldFlags.EMPTY;

    @NonNull
    private String name;

    private String displayName;

    @NonNull
    private TextColor color = NamedTextColor.WHITE;

    @NonNull
    private Material icon = Material.GRASS_BLOCK;

    @NonNull
    private String creatorName;

    private long registrationTimestamp = System.currentTimeMillis();

    @Override
    @NotNull
    public WorldGroup build() {
        if (this.id < 0) {
            throw new IllegalStateException("World group ID must not be negative");
        }

        if ((this.parentId != null) && (this.parentId < 0)) {
            throw new IllegalStateException("World group parent ID must not be negative");
        }

        if ((this.parentId != null) && (this.parentId == this.id)) {
            throw new IllegalStateException("World group must not be its own parent");
        }

        if ((this.name == null) || (this.name.isBlank())) {
            throw new IllegalStateException("World group name must not be blank");
        }

        if ((this.creatorName == null) || (this.creatorName.isBlank())) {
            throw new IllegalStateException("World group creator name must not be blank");
        }

        if (this.registrationTimestamp < 0) {
            throw new IllegalStateException("World group registration timestamp must not be negative");
        }
        final String resolvedDisplayName = ((this.displayName == null) || (this.displayName.isBlank())) ? this.name : this.displayName;

        return new DefaultWorldGroup(this.id, this.parentId, this.flags, this.name, resolvedDisplayName, this.color, this.icon, this.creatorName, this.registrationTimestamp);
    }

}