package com.dev7ex.multiworld.command.world.flag.profile;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.command.world.support.CommandFeedback;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "help", permission = "multiworld.command.world.flag.profile.help")
public class HelpCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final CommandFeedback feedback;

    public HelpCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.feedback = new CommandFeedback(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length > 4) {
            this.feedback.send(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP_USAGE);
            return;
        }
        final int maxPages = this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP);
        final String pageArgument = arguments.length == 4 ? arguments[3].asString() : "1";
        this.feedback.resolvePage(commandSender, pageArgument, maxPages).ifPresent(page -> {
            commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));
            this.localizationManager.resolveComponents(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP.getKeyForPage(page)).forEach(commandSender::sendMessage);
            commandSender.sendMessage(Component.empty());
            if (maxPages > 1) {
                commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, "/world flag profile help ", WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP));
            }
            commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
        });
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        return arguments.length == 4 ? CommandFeedback.complete(CommandFeedback.pages(
                this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP)), arguments[3].asString()) : List.of();
    }

}
