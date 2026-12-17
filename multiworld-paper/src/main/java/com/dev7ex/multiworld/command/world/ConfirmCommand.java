package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationManager;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRegistry;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationTask;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

/**
 * @author Dev7ex
 * @since 13.11.2026
 */
@PaperCommandProperties(name = "confirm", permission = "multiworld.command.world.confirm")
public class ConfirmCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldConfirmationManager confirmationManager;
    private final WorldConfirmationRegistry confirmationRegistry;
    private final WorldLocalizationManager localizationManager;

    public ConfirmCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.confirmationManager = plugin.getConfirmationManager();
        this.confirmationRegistry = plugin.getConfirmationRegistry();
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length == 1) {
            if (!this.confirmationManager.isPending(commandSender)) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIRM_REQUEST_NOT_FOUND));
                return;
            }
            if (this.confirmationRegistry.findAll(commandSender).size() > 1) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIRM_REQUEST_AMBIGUOUS));
                return;
            }
            if (this.confirmationManager.confirm(commandSender)) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIRM_SUCCESSFULLY_CONFIRMED));
            }
            return;
        }
        if (arguments.length != 2) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIRM_USAGE));
            return;
        }
        final int token;

        try {
            token = Integer.parseInt(arguments[1].asString());
        } catch (final NumberFormatException exception) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIRM_INVALID_TOKEN));
            return;
        }
        if (this.confirmationRegistry.findAll(commandSender).stream().noneMatch(task -> task.getToken() == token)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIRM_REQUEST_NOT_FOUND));
            return;
        }
        if (this.confirmationManager.confirm(commandSender, token)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIRM_SUCCESSFULLY_CONFIRMED));
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) {
            return Collections.emptyList();
        }
        return this.confirmationRegistry.findAll(commandSender).stream()
                .map(WorldConfirmationTask::getToken)
                .sorted()
                .map(String::valueOf)
                .toList();
    }

}