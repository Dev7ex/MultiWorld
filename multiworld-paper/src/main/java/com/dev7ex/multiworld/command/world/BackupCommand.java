package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import com.dev7ex.multiworld.command.world.backup.ClearCommand;
import com.dev7ex.multiworld.command.world.backup.CreateCommand;
import com.dev7ex.multiworld.command.world.backup.DeleteCommand;
import com.dev7ex.multiworld.command.world.backup.HelpCommand;
import com.dev7ex.multiworld.command.world.backup.ListCommand;
import com.dev7ex.multiworld.command.world.backup.RestoreCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * @author Dev7ex
 * @since 19.06.2023
 */
@PaperCommandProperties(name = "backup", permission = "multiworld.command.world.backup")
public class BackupCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldLocalizationRegistry localizationRegistry;
    private final HelpCommand helpCommand;

    public BackupCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.localizationRegistry = plugin.getLocalizationRegistry();
        this.helpCommand = new HelpCommand(plugin);

        this.registerSubCommand(new ClearCommand(plugin));
        this.registerSubCommand(new CreateCommand(plugin));
        this.registerSubCommand(new DeleteCommand(plugin));
        this.registerSubCommand(this.helpCommand);
        this.registerSubCommand(new ListCommand(plugin));
        this.registerSubCommand(new RestoreCommand(plugin));
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 2) {
            this.helpCommand.execute(commandSender, arguments);
            return;
        }
        final String subCommandName = arguments[1].asString().toLowerCase(Locale.ROOT);
        final PaperCommand subCommand = super.findSubCommand(subCommandName).orElse(this.helpCommand);

        if (!this.hasPermission(commandSender, subCommand)) {
            commandSender.sendMessage(this.localizationRegistry.getComponent(commandSender, WorldLocalizationEntry.MESSAGE_NO_PERMISSION));
            return;
        }
        subCommand.execute(commandSender, arguments);
    }

    @Override
    @NotNull
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 2) {
            return List.of();
        }
        final String subCommandName = arguments[1].asString().toLowerCase(Locale.ROOT);

        if (arguments.length == 2) {
            return super.getSubCommands().values().stream()
                    .filter(subCommand -> this.hasPermission(commandSender, subCommand))
                    .map(PaperCommand::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(subCommandName))
                    .distinct()
                    .sorted()
                    .toList();
        }
        return super.findSubCommand(subCommandName)
                .filter(subCommand -> this.hasPermission(commandSender, subCommand))
                .filter(ArgumentTabCompleter.class::isInstance)
                .map(ArgumentTabCompleter.class::cast)
                .map(completer -> completer.onTabComplete(commandSender, arguments))
                .orElseGet(List::of);
    }

    private boolean hasPermission(@NotNull final CommandSender commandSender, @NotNull final PaperCommand subCommand) {
        return !subCommand.hasPermission() || commandSender.hasPermission(subCommand.getPermission());
    }

}