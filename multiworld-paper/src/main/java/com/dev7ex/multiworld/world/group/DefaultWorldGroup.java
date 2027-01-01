package com.dev7ex.multiworld.world.group;

import com.dev7ex.multiworld.api.world.group.WorldGroup;
import lombok.*;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

/**
 * @author Dev7ex
 * @since 09.07.2025
 */
@Getter(AccessLevel.PUBLIC)
@Setter(AccessLevel.PUBLIC)
@AllArgsConstructor(access = AccessLevel.PUBLIC)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class DefaultWorldGroup implements WorldGroup {

    @EqualsAndHashCode.Include
    @ToString.Include
    private final int id;

    @Nullable
    @ToString.Include
    private volatile Integer parentId;

    @NonNull
    private volatile WorldFlags flags;

    @NonNull
    @ToString.Include
    private String name;

    @NonNull
    private String displayName;

    @NonNull
    private TextColor color;

    @NonNull
    private Material icon;

    @NonNull
    private String creatorName;

    private long registrationTimestamp;

}