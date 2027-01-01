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
import com.dev7ex.multiworld.command.world.support.CommandFeedback;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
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
    private final CommandFeedback feedback;

    public ListCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.flagManager = plugin.getFlagManager();
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.feedback = new CommandFeedback(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3 || arguments.length > 4) {
            this.feedback.send(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_LIST_USAGE);
            return;
        }
        final List<WorldFlagProfile> profiles = this.flagManager.getProfileNames().stream()
                .flatMap(name -> this.flagManager.findProfile(name).stream()).toList();
        final int maxPages = Math.max(1, PaginationUtil.getPageCount(profiles, PROFILES_PER_PAGE));
        this.feedback.resolvePage(commandSender, arguments.length == 4 ? arguments[3].asString() : "1", maxPages).ifPresent(page -> {
            commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));
            commandSender.sendMessage(this.feedback.text(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_LIST_MESSAGE,
                    Map.of("%profile_count%", String.valueOf(profiles.size()))));
            commandSender.sendMessage(Component.empty());
            for (final WorldFlagProfile profile : PaginationUtil.splitPage(profiles, PROFILES_PER_PAGE, page)) {
                commandSender.sendMessage(this.feedback.text(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_LIST_ENTRY,
                        Map.of("%profile%", profile.name(), "%flag_count%", String.valueOf(profile.flags().values().size())))
                        .clickEvent(ClickEvent.runCommand("/world flag profile info " + profile.name())));
            }
            commandSender.sendMessage(Component.empty());
            if (maxPages > 1) {
                commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, maxPages, "/world flag profile list "));
            }
            commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
        });
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        final int maxPages = Math.max(1, PaginationUtil.getPageCount(this.flagManager.getProfileNames(), PROFILES_PER_PAGE));
        return arguments.length == 4 ? CommandFeedback.complete(CommandFeedback.pages(maxPages), arguments[3].asString()) : List.of();
    }

}
