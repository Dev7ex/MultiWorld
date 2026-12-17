package com.dev7ex.multiworld.api.event.confirmation;

import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRequest;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
@Getter(AccessLevel.PUBLIC)
@Setter(AccessLevel.PUBLIC)
public final class WorldConfirmationConfirmEvent extends WorldConfirmationEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled;

    public WorldConfirmationConfirmEvent(@NotNull final CommandSender commandSender, @NotNull final WorldConfirmationRequest request) {
        super(commandSender, request);
    }

    public static HandlerList getHandlerList() {
        return WorldConfirmationConfirmEvent.HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return WorldConfirmationConfirmEvent.HANDLERS;
    }

}
