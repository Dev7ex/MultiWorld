package com.dev7ex.multiworld.command.world.group;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.IntStream;

/**
 * @author Dev7ex
 * @since 09.07.2025
 */
@PaperCommandProperties(name = "list", permission = "multiworld.command.world.group.list")
public class ListCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final int GROUPS_PER_PAGE = 8;

    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final WorldGroupRegistry groupRegistry;

    public ListCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.groupRegistry = plugin.getGroupRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if ((arguments.length < 2) || (arguments.length > 3)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_LIST_USAGE));
            return;
        }
        final String pageArgument = (arguments.length == 2) ? "1" : arguments[2].asString();
        final int page;

        try {
            page = Integer.parseInt(pageArgument);

        } catch (final NumberFormatException exception) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_NOT_FOUND)
                    .replaceText(builder -> builder.matchLiteral("%page%").replacement(pageArgument)));
            return;
        }
        final List<GroupEntry> entries = this.resolveGroupEntries();
        final int maxPages = this.resolveMaxPages(entries.size());

        if ((page < 1) || (page > maxPages)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_OUT_OF_RANGE)
                    .replaceText(builder -> builder.matchLiteral("%maximum_pages%").replacement(String.valueOf(maxPages))));
            return;
        }
        final DateTimeFormatter formatter = this.localizationManager.resolveDateTimeFormatter(commandSender);

        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));

        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_LIST_MESSAGE)
                .replaceText(builder -> builder.matchLiteral("%group_count%").replacement(String.valueOf(entries.size()))));

        commandSender.sendMessage(Component.empty());

        entries.stream()
                .skip((long) (page - 1) * ListCommand.GROUPS_PER_PAGE)
                .limit(ListCommand.GROUPS_PER_PAGE)
                .map(entry -> this.createGroupComponent(commandSender, entry, formatter))
                .forEach(commandSender::sendMessage);

        commandSender.sendMessage(Component.empty());

        if (maxPages > 1) {
            commandSender.sendMessage(this.createPagination(commandSender, page, maxPages));
        }

        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            return Collections.emptyList();
        }
        final String input = arguments[2].asString();
        final int maxPages = this.resolveMaxPages(this.groupRegistry.size());

        return IntStream.rangeClosed(1, maxPages)
                .mapToObj(String::valueOf)
                .filter(page -> page.startsWith(input))
                .toList();
    }

    @NotNull
    private Component createGroupComponent(@NotNull final CommandSender commandSender,
                                           @NotNull final GroupEntry entry,
                                           @NotNull final DateTimeFormatter formatter) {
        final WorldGroup group = entry.group();

        final String registrationTimestamp = formatter.format(
                Instant.ofEpochMilli(group.getRegistrationTimestamp())
                        .atZone(ZoneId.systemDefault())
        );

        final Component parentDisplayName = this.groupRegistry.findParent(group)
                .map(WorldGroup::getColoredDisplayName)
                .orElse(Component.text("-", NamedTextColor.GRAY));

        return this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_LIST_ENTRY)
                .replaceText(builder -> builder.matchLiteral("%indentation%").replacement(entry.indentation()))
                .replaceText(builder -> builder.matchLiteral("%group_id%").replacement(String.valueOf(group.getId())))
                .replaceText(builder -> builder.matchLiteral("%group_name%").replacement(group.getName()))
                .replaceText(builder -> builder.matchLiteral("%group_display_name%").replacement(group.getDisplayName()))
                .replaceText(builder -> builder.matchLiteral("%colored_group_display_name%").replacement(group.getColoredDisplayName()))
                .replaceText(builder -> builder.matchLiteral("%parent_group_display_name%").replacement(parentDisplayName))
                .replaceText(builder -> builder.matchLiteral("%creator_name%").replacement(group.getCreatorName()))
                .replaceText(builder -> builder.matchLiteral("%registration_timestamp%").replacement(registrationTimestamp))
                .clickEvent(ClickEvent.runCommand("/world group info " + group.getId()));
    }

    @NotNull
    private List<GroupEntry> resolveGroupEntries() {
        final List<WorldGroup> groups = this.groupRegistry.getGroups(Comparator.naturalOrder());
        final Map<Integer, List<WorldGroup>> groupsByParent = new HashMap<>();

        for (final WorldGroup group : groups) {
            groupsByParent.computeIfAbsent(group.getParentId(), key -> new ArrayList<>())
                    .add(group);
        }
        final List<GroupEntry> entries = new ArrayList<>();
        final Set<Integer> visitedGroups = new HashSet<>();

        for (final WorldGroup group : groupsByParent.getOrDefault(null, List.of())) {
            this.collectGroupEntries(group, "", "", groupsByParent, entries, visitedGroups);
        }

        for (final WorldGroup group : groups) {
            if (!visitedGroups.contains(group.getId())) {
                this.collectGroupEntries(group, "", "", groupsByParent, entries, visitedGroups);
            }
        }

        return entries;
    }

    private void collectGroupEntries(@NotNull final WorldGroup group,
                                     @NotNull final String indentation,
                                     @NotNull final String childIndentation,
                                     @NotNull final Map<Integer, List<WorldGroup>> groupsByParent,
                                     @NotNull final List<GroupEntry> entries,
                                     @NotNull final Set<Integer> visitedGroups) {
        if (!visitedGroups.add(group.getId())) {
            return;
        }

        entries.add(new GroupEntry(group, indentation));

        final List<WorldGroup> subGroups = groupsByParent.getOrDefault(group.getId(), List.of());

        for (int index = 0; index < subGroups.size(); index++) {
            final boolean last = index == subGroups.size() - 1;

            this.collectGroupEntries(
                    subGroups.get(index),
                    childIndentation + (last ? "└─ " : "├─ "),
                    childIndentation + (last ? "    " : "│   "),
                    groupsByParent,
                    entries,
                    visitedGroups
            );
        }
    }

    @NotNull
    private Component createPagination(@NotNull final CommandSender commandSender, final int page, final int maxPages) {
        return this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_LIST_PAGINATION)
                .replaceText(builder -> builder.matchLiteral("%current_page%").replacement(String.valueOf(page)))
                .replaceText(builder -> builder.matchLiteral("%maximum_pages%").replacement(String.valueOf(maxPages)))
                .replaceText(builder -> builder.matchLiteral("%previous_page%").replacement(this.createPageButton("«", page - 1, page > 1)))
                .replaceText(builder -> builder.matchLiteral("%next_page%").replacement(this.createPageButton("»", page + 1, page < maxPages)));
    }

    @NotNull
    private Component createPageButton(@NotNull final String text, final int page, final boolean available) {
        if (!available) {
            return Component.text(text, NamedTextColor.DARK_GRAY);
        }

        return Component.text(text, NamedTextColor.GREEN)
                .clickEvent(ClickEvent.runCommand("/world group list " + page));
    }

    private int resolveMaxPages(final int groupCount) {
        return Math.max(1, (int) Math.ceil((double) groupCount / ListCommand.GROUPS_PER_PAGE));
    }

    private record GroupEntry(WorldGroup group, String indentation) {
    }

}