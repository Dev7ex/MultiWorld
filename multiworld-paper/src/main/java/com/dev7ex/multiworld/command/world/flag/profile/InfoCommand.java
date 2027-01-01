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
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import com.dev7ex.multiworld.world.flag.WorldFlagProfilePreview;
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
@PaperCommandProperties(name = "info", permission = "multiworld.command.world.flag.profile.info")
public class InfoCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final int FLAGS_PER_PAGE = 8;

    private final WorldFlagManager flagManager;
    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final WorldFlagProfilePreview preview;
    private final WorldFlagPresentation presentation;

    public InfoCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.flagManager = plugin.getFlagManager();
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.preview = new WorldFlagProfilePreview(plugin);
        this.presentation = new WorldFlagPresentation(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 4 || arguments.length > 5) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_INFO_USAGE);
            return;
        }
        final WorldFlagProfile profile = this.flagManager.findProfile(arguments[3].asString()).orElse(null);
        if (profile == null) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_PROFILE_UNKNOWN, Map.of("input", arguments[3].asString()));
            return;
        }
        final List<WorldFlagProfilePreview.Entry> entries = this.preview.read(profile);
        final int maxPages = Math.max(1, PaginationUtil.getPageCount(entries, FLAGS_PER_PAGE));
        final String pageArgument = arguments.length == 5 ? arguments[4].asString() : "1";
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
        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_INFO_MESSAGE,
                Map.of("profile", profile.name(), "flag_count", String.valueOf(entries.size()))));
        commandSender.sendMessage(Component.empty());
        for (final WorldFlagProfilePreview.Entry entry : PaginationUtil.splitPage(entries, FLAGS_PER_PAGE, page)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_INFO_ENTRY)
                    .replaceText(builder -> builder.matchLiteral("%flag_key%").replacement(entry.key().toString()))
                    .replaceText(builder -> builder.matchLiteral("%flag_value%").replacement(this.presentation.value(commandSender, entry.value())))
                    .replaceText(builder -> builder.matchLiteral("%flag_source%").replacement(this.localizationManager.resolveComponent(commandSender, this.presentation.profileStatus(entry.status())))));
        }
        commandSender.sendMessage(Component.empty());
        if (maxPages > 1) {
            commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, maxPages, "/world flag profile info " + profile.name() + " "));
        }
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length == 4) {
            return this.flagManager.getProfileNames().stream()
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[3].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        if (arguments.length != 5) {
            return List.of();
        }
        final int maxPages = this.flagManager.findProfile(arguments[3].asString())
                .map(profile -> Math.max(1, PaginationUtil.getPageCount(profile.flags().values().size(), FLAGS_PER_PAGE))).orElse(0);
        return PaginationUtil.getPages(maxPages).stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[4].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

}
