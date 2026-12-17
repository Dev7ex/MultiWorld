package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationManager;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRegistry;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationTask;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
@PaperCommandProperties(name = "deny", permission = "multiworld.command.world.deny")
public class DenyCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldConfirmationManager confirmationManager;
    private final WorldConfirmationRegistry confirmationRegistry;

    public DenyCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.confirmationManager = plugin.getConfirmationManager();
        this.confirmationRegistry = plugin.getConfirmationRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length == 1) {
            if (!this.confirmationManager.deny(commandSender)) {
                commandSender.sendMessage("No unambiguous pending confirmation found.");
            }
            return;
        }
        if (arguments.length != 2) {
            commandSender.sendMessage("Usage: /mw deny [token]");
            return;
        }
        final int token;

        try {
            token = Integer.parseInt(arguments[1].asString());
        } catch (final NumberFormatException exception) {
            commandSender.sendMessage("Invalid confirmation token.");
            return;
        }
        if (!this.confirmationManager.deny(commandSender, token)) {
            commandSender.sendMessage("No pending confirmation found for this token.");
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 1) {
            return Collections.emptyList();
        }
        return this.confirmationRegistry.findAll(commandSender).stream()
                .map(WorldConfirmationTask::getToken)
                .sorted()
                .map(String::valueOf)
                .toList();
    }

}