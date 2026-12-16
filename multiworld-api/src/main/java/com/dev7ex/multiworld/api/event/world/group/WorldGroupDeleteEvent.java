package com.dev7ex.multiworld.api.event.world.group;

import com.dev7ex.multiworld.api.world.group.WorldGroup;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 16.10.2025
 */
@Getter(AccessLevel.PUBLIC)
@Setter(AccessLevel.PUBLIC)
public class WorldGroupDeleteEvent extends WorldGroupEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled = false;
    private boolean notifyOnCancel = true;

    public WorldGroupDeleteEvent(@NotNull final WorldGroup group) {
        super(group);
    }

    public static HandlerList getHandlerList() {
        return WorldGroupDeleteEvent.HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return WorldGroupDeleteEvent.HANDLERS;
    }

}
