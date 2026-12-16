
package com.dev7ex.multiworld.command.world.config;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * @author Dev7ex
 * @since 05.01.2025
 */
@PaperCommandProperties(name = "help", permission = "multiworld.command.world.config.help")
public class HelpCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;

    public HelpCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length > 3) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIG_HELP_USAGE));
            return;
        }
        int page = 1;

        if (arguments.length == 3) {
            final String pageArgument = arguments[2].asString();

            try {
                page = Integer.parseInt(pageArgument);

            } catch (final NumberFormatException ignored) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_NOT_FOUND)
                        .replaceText(builder -> builder.matchLiteral("%page%").replacement(pageArgument)));
                return;
            }
        }
        final int maxAvailablePages = this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIG_HELP);

        if ((page < 1) || (page > maxAvailablePages)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_OUT_OF_RANGE)
                    .replaceText(builder -> builder.matchLiteral("%maximum_pages%").replacement(String.valueOf(maxAvailablePages))));
            return;
        }
        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));
        this.localizationManager.resolveComponents(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIG_HELP.getKeyForPage(page)).forEach(commandSender::sendMessage);
        commandSender.sendMessage(Component.empty());
        commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, "/world config help ", WorldLocalizationEntry.COMMAND_WORLD_CONFIG_HELP));
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            return Collections.emptyList();
        }
        final String input = arguments[2].asString();
        final int maxAvailablePages = this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CONFIG_HELP);

        return IntStream.rangeClosed(1, maxAvailablePages)
                .mapToObj(String::valueOf)
                .filter(page -> page.startsWith(input))
                .toList();
    }

}
