package com.dev7ex.multiworld.command.world.flag.profile;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.util.PaginationUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "help", permission = "multiworld.command.world.flag.profile.help")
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
        if (arguments.length > 4) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP_USAGE);
            return;
        }
        final int maxPages = this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP);
        final String pageArgument = arguments.length == 4 ? arguments[3].asString() : "1";
        final int page;
        try {
            page = Integer.parseInt(pageArgument);
        } catch (final NumberFormatException exception) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_NOT_FOUND,
                    Map.of("page", pageArgument));
            return;
        }
        if (page < 1 || page > maxPages) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_OUT_OF_RANGE,
                    Map.of("maximum_pages", String.valueOf(maxPages)));
            return;
        }

        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));
        this.localizationManager.resolveComponents(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP.getKeyForPage(page)).forEach(commandSender::sendMessage);
        commandSender.sendMessage(Component.empty());
        if (maxPages > 1) {
            commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, "/world flag profile help ", WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP));
        }
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        return arguments.length == 4 ? PaginationUtil.getPages(
                this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_HELP)).stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[3].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList() : List.of();
    }

}
