package com.dev7ex.multiworld.api.world;

import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface WorldContext extends WorldHolder, Comparable<WorldContext>, Cloneable {

    NamespacedKey getKey();

    void setKey(@NotNull final NamespacedKey key);

    String getName();

    void setName(@NotNull final String name);

    String getDisplayName();

    void setDisplayName(@NotNull final String displayName);

    @NotNull
    default String getDescription() { return ""; }

    default void setDescription(@NotNull final String description) {
        throw new UnsupportedOperationException("Description is not supported by this world context");
    }

    @NotNull
    default WorldAccessPolicy getAccessPolicy() {
        return WorldAccessPolicy.OPEN;
    }

    default void setAccessPolicy(@NotNull final WorldAccessPolicy policy) {
        throw new UnsupportedOperationException("Access policy is not supported by this world context");
    }

    TextColor getColor();

    void setColor(@NotNull final TextColor color);

    Component getColoredDisplayName();

    Material getIcon();

    void setIcon(final Material material);

    String getCreatorName();

    void setCreatorName(@NotNull final String creatorName);

    long getRegistrationTimestamp();

    void setRegistrationTimestamp(final long registrationTimestamp);

    int getGroupId();

    void setGroupId(final int id);

    WorldGroup getGroup();

    void setGroup(@NotNull final WorldGroup group);

    @NotNull
    default WorldLinks getLinks() {
        return WorldLinks.EMPTY;
    }

    default void setLinks(@NotNull final WorldLinks links) {
        throw new UnsupportedOperationException("World links are not supported by this context");
    }

    @NotNull
    default WorldFlags getFlags() { return WorldFlags.EMPTY; }

    default void setFlags(@NotNull final WorldFlags flags) {
        throw new UnsupportedOperationException("Flags are not supported by this context");
    }

    /** Returns only explicitly configured values, without accessing Bukkit world state. */
    @NotNull
    default <T> Optional<T> findFlag(@NotNull final WorldFlag<T> flag) {
        return this.getFlags().find(flag);
    }

    /** Stable legacy folder name, independent of the editable registration name. */
    @NotNull
    default String getDirectoryName() { return this.getName(); }

    default void setDirectoryName(@NotNull final String directoryName) {
        throw new UnsupportedOperationException("Directory names are not supported by this context");
    }

    WorldDirectory getDirectory();

    void setDirectory(@NotNull final WorldDirectory directory);

    WorldEnvironment getEnvironment();

    void setEnvironment(@NotNull final WorldEnvironment environment);

    long getSeed();

    void setSeed(final long seed);

    WorldType getType();

    void setType(@NotNull final WorldType type);

    String getGeneratorName();

    void setGeneratorName(@NotNull final String generatorName);

    @Override
    @Nullable
    World getWorld();

    boolean isLoaded();

    @Override
    default int compareTo(@NotNull final WorldContext worldContext) {
        return this.getName().compareTo(worldContext.getName());
    }

    WorldContext clone();

}
