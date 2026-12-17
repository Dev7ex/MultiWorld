package com.dev7ex.multiworld.api.event.confirmation;

import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRequest;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
@Getter(AccessLevel.PUBLIC)
public abstract class WorldConfirmationEvent extends Event {

    private final CommandSender commandSender;
    private final WorldConfirmationRequest request;

    public WorldConfirmationEvent(@NotNull final CommandSender commandSender, @NotNull final WorldConfirmationRequest request) {
        this.commandSender = commandSender;
        this.request = request;
    }
}
