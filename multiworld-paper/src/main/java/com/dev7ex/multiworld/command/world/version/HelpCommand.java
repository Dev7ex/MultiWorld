package com.dev7ex.multiworld.command.world.version;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
@PaperCommandProperties(name = "help", permission = "multiworld.command.world.version")
public class HelpCommand extends PaperCommand implements ArgumentTabCompleter {

    private final String command = "/mw version help ";
    private final String helpPath = WorldLocalizationEntry.COMMAND_WORLD_VERSION_HELP.getKey();

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;

    public HelpCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        final int page;

        if ((arguments.length == 1) || (arguments.length == 2)) {
            page = 1;

        } else {
            final String pageArgument = arguments[2].asString();

            try {
                page = Integer.parseInt(pageArgument);

            } catch (final NumberFormatException exception) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_NOT_FOUND)
                        .replaceText(builder -> builder.match("%page%").replacement(pageArgument)));
                return;
            }
        }
        final int maximumPages = this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_VERSION_HELP);

        if ((page < 1) || (page > maximumPages)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_OUT_OF_RANGE)
                    .replaceText(builder -> builder.match("%maximum_pages%").replacement(String.valueOf(maximumPages))));
            return;
        }
        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.plugin.getConfiguration().getPrefix()));
        this.localizationManager.resolveComponents(commandSender, this.helpPath + "." + page).forEach(commandSender::sendMessage);
        commandSender.sendMessage(Component.empty());
        commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, this.command, WorldLocalizationEntry.COMMAND_WORLD_VERSION_HELP));
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.plugin.getConfiguration().getPrefix()));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) {
            return Collections.emptyList();
        }
        return IntStream.rangeClosed(1, this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_VERSION_HELP))
                .mapToObj(String::valueOf)
                .toList();
    }

}