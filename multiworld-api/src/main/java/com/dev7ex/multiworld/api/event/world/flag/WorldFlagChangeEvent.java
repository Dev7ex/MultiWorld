package com.dev7ex.multiworld.api.event.world.flag;

import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Called before an explicit flag override is set or removed on the global thread.
 * A null new value represents removal, not a null flag value.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
@Getter(AccessLevel.PUBLIC)
public final class WorldFlagChangeEvent<T> extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    @Nullable
    private final WorldContext context;

    @Nullable
    private final WorldGroup group;

    @NotNull
    private final WorldFlag<T> flag;

    @Nullable
    private final T newValue;

    @Nullable
    private final String previousEncodedValue;

    @Setter(AccessLevel.PUBLIC)
    private boolean cancelled;

    public WorldFlagChangeEvent(@Nullable final WorldContext context, @Nullable final WorldGroup group,
                                @NotNull final WorldFlag<T> flag, @Nullable final T newValue) {
        if ((context == null) == (group == null)) {
            throw new IllegalArgumentException("Exactly one flag owner is required");
        }
        this.context = context;
        this.group = group;
        this.flag = flag;
        this.newValue = newValue;
        this.previousEncodedValue = (context == null ? group.getFlags() : context.getFlags()).values().get(flag.getKey());
    }

    public static HandlerList getHandlerList() {
        return WorldFlagChangeEvent.HANDLERS;
    }

    @Override
    @NotNull
    public HandlerList getHandlers() {
        return WorldFlagChangeEvent.HANDLERS;
    }

}
