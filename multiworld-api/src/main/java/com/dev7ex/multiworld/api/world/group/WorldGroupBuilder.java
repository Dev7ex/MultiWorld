
package com.dev7ex.multiworld.api.world.group;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 16.10.2025
 */
public interface WorldGroupBuilder {

    @NotNull WorldGroupBuilder id(final int id);

    @NotNull WorldGroupBuilder name(@NotNull final String name);

    @NotNull WorldGroupBuilder displayName(@NotNull final String displayName);

    @NotNull WorldGroupBuilder color(@NotNull final TextColor color);

    @NotNull WorldGroupBuilder icon(@NotNull final Material icon);

    @NotNull WorldGroupBuilder creatorName(@NotNull final String creatorName);

    @NotNull WorldGroupBuilder registrationTimestamp(final long registrationTimestamp);

    @NotNull WorldGroup build();

}
