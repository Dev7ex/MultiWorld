package com.dev7ex.multiworld.command.world.group;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "flag", permission = "multiworld.command.world.group.flag")
public final class FlagCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final int PAGE_SIZE = 8;
    private static final String RESET = "--reset";
    private static final String DEFAULT = "--default";
    private static final String VALUE = "--value";

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private final WorldFlagPresentation presentation;

    public FlagCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
        this.presentation = new WorldFlagPresentation(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_FLAG_USAGE);
            return;
        }
        final String[] input = Arrays.stream(arguments).map(PaperCommandArgument::asString).toArray(String[]::new);
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                this.execute(sender, input);
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(Level.WARNING, "World command operation failed", exception);
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    private void execute(@NotNull final CommandSender sender, @NotNull final String[] input) {
        final WorldGroup group = this.findGroup(input[2]);
        if (group == null) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_NOT_FOUND, Map.of("input", input[2]));
            return;
        }
        if (input.length == 3 || input[3].equalsIgnoreCase("list")) {
            this.list(sender, group, input);
            return;
        }
        final WorldFlag<?> flag = this.plugin.getFlagRegistry().find(input[3]).orElse(null);
        if (flag == null) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_UNKNOWN, Map.of("input", input[3]));
            return;
        }
        this.handle(sender, group, flag, input);
    }

    private <T> void handle(@NotNull final CommandSender sender, @NotNull final WorldGroup group,
                            @NotNull final WorldFlag<T> flag, @NotNull final String[] input) {
        final var manager = this.plugin.getFlagManager();
        if (input.length == 4) {
            final Entry entry = this.snapshot(group, flag);
            this.respond(sender, () -> sender.sendMessage(this.line(sender, entry)));
            return;
        }
        final String option = input[4];
        final boolean reset = input.length == 5 && RESET.equalsIgnoreCase(option);
        final boolean defaultValue = input.length == 5 && DEFAULT.equalsIgnoreCase(option);
        final String value = String.join(" ", Arrays.copyOfRange(input, VALUE.equalsIgnoreCase(option) ? 5 : 4, input.length));
        if (input.length == 5 && VALUE.equalsIgnoreCase(option)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_FLAG_USAGE);
            return;
        }
        final Map<String, String> placeholders = Map.of("%world_name%", group.getName(), "%flag%",
                WorldFlagPresentation.commandKey(flag), "%input%", value);
        try {
            final var result = reset ? manager.resetGroupFlag(group.getId(), flag)
                    : manager.setGroupFlag(group.getId(), flag, defaultValue ? flag.getDefaultValue() : flag.deserialize(value));
            result.ifSuccessOrElse(current -> this.localizationManager.sendMessage(sender,
                    reset ? WorldLocalizationEntry.COMMAND_RESULT_FLAG_RESET : WorldLocalizationEntry.COMMAND_RESULT_FLAG_VALUE,
                    Map.of("world_name", group.getName(), "flag", WorldFlagPresentation.commandKey(flag), "input", flag.serialize(current.value()))),
                    failure -> this.localizationManager.sendMessage(sender, WorldFlagPresentation.failure(failure), placeholders));
        } catch (final IllegalArgumentException exception) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_INVALID, placeholders);
        }
    }

    private void list(@NotNull final CommandSender sender, @NotNull final WorldGroup group, @NotNull final String[] input) {
        final List<WorldFlag<?>> flags = this.plugin.getFlagRegistry().getFlags();
        final int maximum = Math.max(1, (flags.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        final int page;
        try {
            page = input.length == 5 ? Integer.parseInt(input[4]) : 1;
            if (page < 1 || page > maximum || input.length > 5) {
                throw new IllegalArgumentException("Invalid page");
            }
        } catch (final IllegalArgumentException exception) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_FLAG_USAGE);
            return;
        }
        final List<Entry> entries = flags.stream().skip((long) (page - 1) * PAGE_SIZE).limit(PAGE_SIZE)
                .map(flag -> this.snapshot(group, flag)).toList();
        this.respond(sender, () -> {
            sender.sendMessage(this.localizationManager.resolveComponent(sender, WorldLocalizationEntry.COMMAND_RESULT_GROUP_FLAG_LIST, Map.of(
                    "group_name", group.getName(), "count", String.valueOf(flags.size()))));
            entries.forEach(entry -> sender.sendMessage(this.line(sender, entry).clickEvent(
                    ClickEvent.suggestCommand("/world group flag " + group.getId() + " " + WorldFlagPresentation.commandKey(entry.flag()) + " "))));
            final String command = "/world group flag " + group.getId() + " list ";
            final Component previous = Component.text("« ", page > 1 ? NamedTextColor.YELLOW : NamedTextColor.DARK_GRAY);
            final Component next = Component.text(" »", page < maximum ? NamedTextColor.YELLOW : NamedTextColor.DARK_GRAY);
            sender.sendMessage((page > 1 ? previous.clickEvent(ClickEvent.runCommand(command + (page - 1))) : previous)
                    .append(Component.text(page + "/" + maximum, NamedTextColor.GRAY))
                    .append(page < maximum ? next.clickEvent(ClickEvent.runCommand(command + (page + 1))) : next));
        });
    }

    private Entry snapshot(@NotNull final WorldGroup group, @NotNull final WorldFlag<?> flag) {
        try {
            return new Entry(flag, this.plugin.getFlagManager().getGroupValue(group.getId(), flag));
        } catch (final IllegalArgumentException exception) {
            return new Entry(flag, new WorldFlagValue<>("Invalid", WorldFlagValue.Source.OVERRIDE, false));
        }
    }

    private Component line(@NotNull final CommandSender sender, @NotNull final Entry entry) {
        return Component.text("» ", NamedTextColor.DARK_GRAY)
                .append(this.presentation.name(sender, entry.flag()).color(NamedTextColor.GRAY))
                .append(Component.text(": ", NamedTextColor.GRAY))
                .append(this.presentation.value(sender, entry.value().value()))
                .append(Component.text(" [", NamedTextColor.DARK_GRAY))
                .append(this.presentation.source(sender, entry.value(), false))
                .append(Component.text("]", NamedTextColor.DARK_GRAY));
    }

    private void respond(@NotNull final CommandSender sender, @NotNull final Runnable action) {
        if (sender instanceof final org.bukkit.entity.Player player) {
            this.plugin.getScheduler().runOnEntity(player, action);
        } else {
            action.run();
        }
    }

    @Nullable
    private WorldGroup findGroup(@NotNull final String value) {
        try {
            return this.plugin.getGroupRegistry().find(Integer.parseInt(value)).orElse(null);
        } catch (final NumberFormatException exception) {
            return this.plugin.getGroupRegistry().find(value).orElse(null);
        }
    }

    @Override
    @NotNull
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3 || arguments.length > 5) {
            return List.of();
        }
        final String prefix = arguments[arguments.length - 1].asString().toLowerCase(Locale.ROOT);
        final List<String> choices = new ArrayList<>();
        switch (arguments.length) {
            case 3 -> this.plugin.getGroupRegistry().getGroups().forEach(group -> choices.add(group.getName()));
            case 4 -> {
                choices.add("list");
                this.plugin.getFlagRegistry().getFlags().forEach(flag -> choices.add(WorldFlagPresentation.commandKey(flag)));
            }
            case 5 -> {
                if ("list".equalsIgnoreCase(arguments[3].asString())) {
                    final int maximum = Math.max(1, (this.plugin.getFlagRegistry().getFlags().size() + PAGE_SIZE - 1) / PAGE_SIZE);
                    for (int page = 1; page <= maximum; page++) {
                        choices.add(String.valueOf(page));
                    }
                } else {
                    this.plugin.getFlagRegistry().find(arguments[3].asString()).ifPresent(flag -> {
                        choices.addAll(flag.getSuggestions());
                        choices.add(RESET);
                        choices.add(DEFAULT);
                    });
                }
            }
            default -> { }
        }
        return choices.stream().filter(choice -> choice.toLowerCase(Locale.ROOT).startsWith(prefix)).sorted().toList();
    }

    private record Entry(WorldFlag<?> flag, WorldFlagValue<?> value) {
    }

}
