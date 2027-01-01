package com.dev7ex.multiworld.command.world.flag;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.command.world.flag.profile.ApplyCommand;
import com.dev7ex.multiworld.command.world.flag.profile.GuiCommand;
import com.dev7ex.multiworld.command.world.flag.profile.HelpCommand;
import com.dev7ex.multiworld.command.world.flag.profile.InfoCommand;
import com.dev7ex.multiworld.command.world.flag.profile.ListCommand;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "profile", permission = "multiworld.command.world.flag.profile")
public class ProfileCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldLocalizationManager localizationManager;
    private final HelpCommand helpCommand;

    public ProfileCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.localizationManager = plugin.getLocalizationManager();
        this.helpCommand = new HelpCommand(plugin);

        this.registerSubCommand(new ApplyCommand(plugin));
        this.registerSubCommand(new GuiCommand(plugin));
        this.registerSubCommand(this.helpCommand);
        this.registerSubCommand(new InfoCommand(plugin));
        this.registerSubCommand(new ListCommand(plugin));
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3) {
            this.showHelp(commandSender, arguments);
            return;
        }

        final String subCommandName = arguments[2].asString().toLowerCase(Locale.ROOT);

        super.findSubCommand(subCommandName).ifPresentOrElse(subCommand -> {
            if (!this.canExecute(commandSender, subCommand)) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_NO_PERMISSION));
                return;
            }
            subCommand.execute(commandSender, arguments);

        }, () -> this.showHelp(commandSender, arguments));
    }

    private void showHelp(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (!this.canExecute(commandSender, this.helpCommand)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_NO_PERMISSION));
            return;
        }
        this.helpCommand.execute(commandSender, arguments);
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3) {
            return List.of();
        }

        final String subCommandName = arguments[2].asString().toLowerCase(Locale.ROOT);

        if (arguments.length == 3) {
            return super.getSubCommands().values().stream()
                    .filter(subCommand -> this.canExecute(commandSender, subCommand))
                    .map(subCommand -> subCommand.getName().toLowerCase(Locale.ROOT))
                    .filter(name -> name.startsWith(subCommandName))
                    .sorted()
                    .toList();
        }

        return super.findSubCommand(subCommandName)
                .filter(subCommand -> this.canExecute(commandSender, subCommand))
                .filter(ArgumentTabCompleter.class::isInstance)
                .map(ArgumentTabCompleter.class::cast)
                .map(completer -> completer.onTabComplete(commandSender, arguments))
                .orElseGet(List::of);
    }

}
