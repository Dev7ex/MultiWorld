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
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagManager;
import com.dev7ex.multiworld.api.world.flag.WorldFlagRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.command.world.support.CommandFeedback;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "info", permission = "multiworld.command.world.flag.info")
public class InfoCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldFlagRegistry flagRegistry;
    private final WorldFlagManager flagManager;
    private final WorldRegistry worldRegistry;
    private final WorldScheduler scheduler;
    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final CommandFeedback feedback;
    private final WorldFlagPresentation presentation;

    public InfoCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.flagRegistry = plugin.getFlagRegistry();
        this.flagManager = plugin.getFlagManager();
        this.worldRegistry = plugin.getWorldRegistry();
        this.scheduler = plugin.getScheduler();
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.feedback = new CommandFeedback(plugin);
        this.presentation = new WorldFlagPresentation(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3 && arguments.length != 4) {
            this.feedback.send(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_INFO_USAGE);
            return;
        }
        final WorldContext context = arguments.length == 4 ? this.findWorld(commandSender, arguments[2].asString()) : null;
        if (arguments.length == 4 && context == null) {
            return;
        }
        final WorldFlag<?> flag = this.findFlag(commandSender, arguments[arguments.length - 1].asString());
        if (flag == null) {
            return;
        }
        this.scheduler.runGlobal(() -> {
            try {
                this.showInfo(commandSender, context, flag);
            } catch (final RuntimeException exception) {
                this.feedback.failure(commandSender, exception);
            }
        });
    }

    private void showInfo(@NotNull final CommandSender sender, @Nullable final WorldContext context, @NotNull final WorldFlag<?> flag) {
        final Entry entry = this.snapshot(context, flag);
        final String owner = this.flagRegistry.findOwner(flag.getKey()).map(plugin -> plugin.getName()).orElse("-");
        this.feedback.respond(sender, () -> {
            sender.sendMessage(this.localizationManager.createHeader(sender, this.configuration.getPrefix()));
            sender.sendMessage(this.feedback.text(sender, context == null
                    ? WorldLocalizationEntry.COMMAND_WORLD_FLAG_INFO_MESSAGE : WorldLocalizationEntry.COMMAND_WORLD_FLAG_INFO_WORLD_MESSAGE,
                    Map.of("%flag%", flag.getKey().toString(), "%world_name%", context == null ? "" : context.getName())));
            sender.sendMessage(this.presentation.description(sender, flag).color(NamedTextColor.GRAY));
            sender.sendMessage(this.feedback.text(sender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_INFO_METADATA, Map.of(
                    "%owner%", owner, "%category%", flag.getCategory().name().toLowerCase(Locale.ROOT))));
            sender.sendMessage(this.line(sender, entry));
            sender.sendMessage(this.feedback.text(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_DEFAULT, Map.of(
                    "%input%", String.valueOf(flag.getDefaultValue()), "%type%", flag.getValueType().getSimpleName())));
            if (!flag.getSuggestions().isEmpty()) {
                sender.sendMessage(this.feedback.text(sender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_INFO_VALUES,
                        Map.of("%values%", String.join(", ", flag.getSuggestions()))));
            }
            sender.sendMessage(this.localizationManager.createFooter(sender, this.configuration.getPrefix()));
        });
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        final List<String> flags = this.flagRegistry.getFlags().stream().map(WorldFlagPresentation::commandKey).toList();
        if (arguments.length == 3) {
            final List<String> values = new ArrayList<>(flags);
            this.worldRegistry.getWorlds().stream().map(WorldContext::getName).forEach(values::add);
            return CommandFeedback.complete(values, arguments[2].asString());
        }
        return arguments.length == 4 ? CommandFeedback.complete(flags, arguments[3].asString()) : List.of();
    }

    @Nullable
    private WorldContext findWorld(@NotNull final CommandSender sender, @NotNull final String name) {
        final WorldContext context = this.worldRegistry.find(name).orElse(null);
        if (context == null) {
            this.feedback.send(sender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("%world_name%", name));
        }
        return context;
    }

    @Nullable
    private WorldFlag<?> findFlag(@NotNull final CommandSender sender, @NotNull final String name) {
        final WorldFlag<?> flag = this.flagRegistry.find(name).orElse(null);
        if (flag == null) {
            this.feedback.send(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_UNKNOWN, Map.of("%input%", name));
        }
        return flag;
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
        return this.localizationManager.resolveComponent(sender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_INFO_VALUE)
                .replaceText(builder -> builder.matchLiteral("%flag_name%").replacement(this.presentation.name(sender, entry.flag())))
                .replaceText(builder -> builder.matchLiteral("%flag_value%").replacement(this.presentation.value(sender, entry.value().value())))
                .replaceText(builder -> builder.matchLiteral("%flag_source%").replacement(this.presentation.source(sender, entry.value(), entry.invalid())))
                .replaceText(builder -> builder.matchLiteral("%flag_key%").replacement(entry.flag().getKey().toString()))
                .replaceText(builder -> builder.matchLiteral("%flag_description%").replacement(this.presentation.description(sender, entry.flag())));
    }

    private record Entry(WorldFlag<?> flag, WorldFlagValue<?> value, boolean invalid) {}
}
