package com.dev7ex.multiworld.command.world.whitelist;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@PaperCommandProperties(name = "help", permission = "multiworld.command.world.whitelist.help")
public class HelpCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;

    public HelpCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        final var localization = this.plugin.getLocalizationManager();
        final int max = localization.resolveMaxPages(sender, WorldLocalizationEntry.COMMAND_WORLD_WHITELIST_HELP);
        final int page;
        try {
            page = arguments.length > 2 && arguments[1].asString().equalsIgnoreCase("help")
                    ? Integer.parseInt(arguments[2].asString()) : 1;
        } catch (final NumberFormatException exception) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.MESSAGE_PAGINATION_NOT_FOUND, Map.of("page", arguments[2].asString()));
            return;
        }
        if (page < 1 || page > max) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.MESSAGE_PAGINATION_OUT_OF_RANGE, Map.of("maximum_pages", String.valueOf(max)));
            return;
        }
        sender.sendMessage(localization.createHeader(sender, this.plugin.getConfiguration().getPrefix()));
        localization.resolveComponents(sender, WorldLocalizationEntry.COMMAND_WORLD_WHITELIST_HELP.getKey() + "." + page).forEach(sender::sendMessage);
        sender.sendMessage(localization.createPagination(sender, page, "/world whitelist help ", WorldLocalizationEntry.COMMAND_WORLD_WHITELIST_HELP));
        sender.sendMessage(localization.createFooter(sender, this.plugin.getConfiguration().getPrefix()));
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        return arguments.length == 3 ? IntStream.rangeClosed(1, this.plugin.getLocalizationManager()
                .resolveMaxPages(sender, WorldLocalizationEntry.COMMAND_WORLD_WHITELIST_HELP)).mapToObj(String::valueOf).toList() : List.of();
    }
}
