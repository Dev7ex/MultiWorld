package com.dev7ex.multiworld.command.world.flag;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagManager;
import com.dev7ex.multiworld.api.world.flag.WorldFlagRegistry;
import com.dev7ex.multiworld.api.world.flag.operation.WorldFlagOperation;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "default", permission = "multiworld.command.world.flag.default")
public class DefaultCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldFlagRegistry flagRegistry;
    private final WorldFlagManager flagManager;
    private final WorldRegistry worldRegistry;
    private final WorldScheduler scheduler;
    private final WorldLocalizationManager localizationManager;
    private final Logger logger;

    public DefaultCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.flagRegistry = plugin.getFlagRegistry();
        this.flagManager = plugin.getFlagManager();
        this.worldRegistry = plugin.getWorldRegistry();
        this.scheduler = plugin.getScheduler();
        this.localizationManager = plugin.getLocalizationManager();
        this.logger = plugin.getLogger();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 4) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_DEFAULT_USAGE);
            return;
        }
        final WorldContext context = this.worldRegistry.find(arguments[2].asString()).orElse(null);
        if (context == null) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("world_name", arguments[2].asString()));
            return;
        }
        final WorldFlag<?> flag = this.flagRegistry.find(arguments[3].asString()).orElse(null);
        if (flag == null) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_UNKNOWN, Map.of("input", arguments[3].asString()));
            return;
        }
        this.scheduler.runGlobal(() -> {
            try {
                this.modify(commandSender, context, flag);
            } catch (final RuntimeException exception) {
                this.logger.log(Level.WARNING, "World command operation failed", exception);
                this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    private <T> void modify(@NotNull final CommandSender commandSender, @NotNull final WorldContext context,
                            @NotNull final WorldFlag<T> flag) {
        final var manager = this.flagManager;
        manager.set(context, flag, flag.getDefaultValue()).ifSuccessOrElse(current ->
                this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_VALUE, Map.of(
                        "world_name", context.getName(), "flag", WorldFlagPresentation.commandKey(flag), "input", flag.serialize(current.value()))),
                failure -> this.localizationManager.sendMessage(commandSender, WorldFlagPresentation.failure(failure), Map.of(
                        "world_name", context.getName(), "flag", WorldFlagPresentation.commandKey(flag),
                        "input", failure == WorldFlagOperation.FLAG_NOT_REGISTERED ? flag.getKey().toString() : String.valueOf(flag.getDefaultValue()))));
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        final List<String> values = switch (arguments.length) {
            case 3 -> this.worldRegistry.getWorlds().stream().map(WorldContext::getName).toList();
            case 4 -> this.flagRegistry.getFlags().stream().map(WorldFlagPresentation::commandKey).toList();
            default -> List.of();
        };
        return arguments.length == 0 ? List.of() : values.stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[arguments.length - 1].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

}
