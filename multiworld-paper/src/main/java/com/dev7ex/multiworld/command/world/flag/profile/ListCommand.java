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
import com.dev7ex.multiworld.api.world.flag.WorldFlagManager;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "list", permission = "multiworld.command.world.flag.profile.list")
public class ListCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final int PROFILES_PER_PAGE = 8;

    private final WorldFlagManager flagManager;
    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;

    public ListCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.flagManager = plugin.getFlagManager();
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3 || arguments.length > 4) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_LIST_USAGE);
            return;
        }
        final List<WorldFlagProfile> profiles = this.flagManager.getProfileNames().stream()
                .flatMap(name -> this.flagManager.findProfile(name).stream()).toList();
        final int maxPages = Math.max(1, PaginationUtil.getPageCount(profiles, PROFILES_PER_PAGE));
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
        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_LIST_MESSAGE,
                Map.of("profile_count", String.valueOf(profiles.size()))));
        commandSender.sendMessage(Component.empty());
        for (final WorldFlagProfile profile : PaginationUtil.splitPage(profiles, PROFILES_PER_PAGE, page)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_LIST_ENTRY,
                    Map.of("profile", profile.name(), "flag_count", String.valueOf(profile.flags().values().size())))
                    .clickEvent(ClickEvent.runCommand("/world flag profile info " + profile.name())));
        }
        commandSender.sendMessage(Component.empty());
        if (maxPages > 1) {
            commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, maxPages, "/world flag profile list "));
        }
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        final int maxPages = Math.max(1, PaginationUtil.getPageCount(this.flagManager.getProfileNames(), PROFILES_PER_PAGE));
        return arguments.length == 4 ? PaginationUtil.getPages(maxPages).stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[3].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList() : List.of();
    }

}
