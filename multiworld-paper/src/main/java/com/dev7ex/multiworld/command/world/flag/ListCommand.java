package com.dev7ex.multiworld.command.world.flag;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.util.PaginationUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagManager;
import com.dev7ex.multiworld.api.world.flag.WorldFlagRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "list", permission = "multiworld.command.world.flag.list")
public class ListCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final int FLAGS_PER_PAGE = 8;

    private final WorldFlagRegistry flagRegistry;
    private final WorldFlagManager flagManager;
    private final WorldRegistry worldRegistry;
    private final WorldScheduler scheduler;
    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final Logger logger;
    private final WorldFlagPresentation presentation;

    public ListCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.flagRegistry = plugin.getFlagRegistry();
        this.flagManager = plugin.getFlagManager();
        this.worldRegistry = plugin.getWorldRegistry();
        this.scheduler = plugin.getScheduler();
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.logger = plugin.getLogger();
        this.presentation = new WorldFlagPresentation(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 2 || arguments.length > 4) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_LIST_USAGE);
            return;
        }
        final String input = arguments.length > 2 ? arguments[2].asString() : "1";
        final boolean worldSpecified = arguments.length == 4 || (arguments.length == 3 && !input.matches("[+-]?[0-9]+"));
        final WorldContext context = worldSpecified ? this.findWorld(commandSender, input) : null;
        if (worldSpecified && context == null) {
            return;
        }
        final String pageArgument = arguments.length == 4 ? arguments[3].asString() : worldSpecified ? "1" : input;
        final List<WorldFlag<?>> flags = this.flagRegistry.getFlags();
        final int maxPages = Math.max(1, PaginationUtil.getPageCount(flags, FLAGS_PER_PAGE));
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

        this.scheduler.runGlobal(() -> {
            try {
                final List<Entry> entries = PaginationUtil.splitPage(flags, FLAGS_PER_PAGE, page).stream()
                        .map(flag -> this.snapshot(context, flag)).toList();
                final Runnable response = () -> this.sendPage(commandSender, context, entries, flags.size(), page, maxPages);
                if (commandSender instanceof final Player player && !this.scheduler.isEntityThread(player)) {
                    this.scheduler.runOnEntity(player, response);
                } else {
                    response.run();
                }
            } catch (final RuntimeException exception) {
                this.logger.log(Level.WARNING, "World command operation failed", exception);
                this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    private void sendPage(@NotNull final CommandSender commandSender, @Nullable final WorldContext context,
                          @NotNull final List<Entry> entries, final int count, final int page, final int maxPages) {
        final String world = context == null ? "" : context.getName() + " ";
        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));
        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, context == null ? WorldLocalizationEntry.COMMAND_WORLD_FLAG_LIST_MESSAGE
                : WorldLocalizationEntry.COMMAND_WORLD_FLAG_LIST_WORLD_MESSAGE,
                Map.of("world_name", context == null ? "" : context.getName(), "flag_count", String.valueOf(count))));
        commandSender.sendMessage(Component.empty());

        for (final Entry entry : entries) {
            commandSender.sendMessage(this.line(commandSender, entry)
                    .clickEvent(ClickEvent.runCommand("/world flag info " + world + WorldFlagPresentation.commandKey(entry.flag()))));
        }
        commandSender.sendMessage(Component.empty());
        if (maxPages > 1) {
            commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, maxPages, "/world flag list " + world));
        }
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        final int maximum = Math.max(1, PaginationUtil.getPageCount(this.flagRegistry.getFlags(), FLAGS_PER_PAGE));
        if (arguments.length == 3) {
            final List<String> values = new ArrayList<>(PaginationUtil.getPages(maximum));
            this.worldRegistry.getWorlds().stream().map(WorldContext::getName).forEach(values::add);
            return values.stream()
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[2].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        return arguments.length == 4 ? PaginationUtil.getPages(maximum).stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[3].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList() : List.of();
    }

    @Nullable
    private WorldContext findWorld(@NotNull final CommandSender sender, @NotNull final String name) {
        final WorldContext context = this.worldRegistry.find(name).orElse(null);
        if (context == null) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("world_name", name));
        }
        return context;
    }

    private <T> Entry snapshot(@Nullable final WorldContext context, @NotNull final WorldFlag<T> flag) {
        if (context == null) {
            return new Entry(flag, new WorldFlagValue<>(flag.getDefaultValue(), WorldFlagValue.Source.DEFAULT, true), false);
        }
        try {
            return new Entry(flag, this.flagManager.getValue(context, flag), false);
        } catch (final IllegalArgumentException exception) {
            final String raw = context.getFlags().values().getOrDefault(flag.getKey(), "-");
            return new Entry(flag, new WorldFlagValue<>(raw, WorldFlagValue.Source.OVERRIDE, true), true);
        }
    }

    @NotNull
    private Component line(@NotNull final CommandSender sender, @NotNull final Entry entry) {
        return this.localizationManager.resolveComponent(sender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_LIST_ENTRY)
                .replaceText(builder -> builder.matchLiteral("%flag_name%").replacement(this.presentation.name(sender, entry.flag())))
                .replaceText(builder -> builder.matchLiteral("%flag_value%").replacement(this.presentation.value(sender, entry.value().value())))
                .replaceText(builder -> builder.matchLiteral("%flag_source%").replacement(this.presentation.source(sender, entry.value(), entry.invalid())))
                .replaceText(builder -> builder.matchLiteral("%flag_key%").replacement(entry.flag().getKey().toString()))
                .replaceText(builder -> builder.matchLiteral("%flag_description%").replacement(this.presentation.description(sender, entry.flag())));
    }

    private record Entry(WorldFlag<?> flag, WorldFlagValue<?> value, boolean invalid) {}
}
