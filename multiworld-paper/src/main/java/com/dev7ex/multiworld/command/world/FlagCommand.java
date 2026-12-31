package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import com.dev7ex.multiworld.command.world.support.CommandFeedback;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

@PaperCommandProperties(name = "flag", permission = "multiworld.command.world.flag")
public class FlagCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;
    private final CommandFeedback feedback;

    public FlagCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.feedback = new CommandFeedback(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3 || arguments.length > 4) {
            this.feedback.send(sender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_USAGE);
            return;
        }
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                this.apply(sender, arguments);
            } catch (final RuntimeException exception) {
                this.feedback.failure(sender, exception);
            }
        });
    }

    private void apply(final CommandSender sender, final PaperCommandArgument[] arguments) {
        final String name = arguments[1].asString();
        final WorldContext context = this.plugin.getWorldRegistry().find(name).orElse(null);
        if (context == null) {
            this.feedback.send(sender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("%world_name%", name));
            return;
        }
        final WorldFlag flag = this.plugin.getFlagRegistry().find(arguments[2].asString()).orElse(null);
        if (flag == null) {
            this.feedback.send(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_UNKNOWN, Map.of("%input%", arguments[2].asString()));
            return;
        }
        final World world = context.getWorld();
        if (world == null) {
            this.feedback.send(sender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_LOADED, Map.of("%world_name%", name));
            return;
        }
        if (arguments.length == 4) {
            if (this.plugin.getScheduler().isRegionized()) {
                this.feedback.send(sender, WorldLocalizationEntry.MESSAGE_WORLD_RUNTIME_UNSUPPORTED);
                return;
            }
            final String value = arguments[3].asString();
            if (!flag.accepts(value)) {
                this.feedback.send(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_INVALID, Map.of("%flag%", flag.key(), "%input%", value));
                return;
            }
            if (this.plugin.getBackupRegistry().isLocked(context)) {
                this.feedback.send(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
                return;
            }
            final String previous = flag.read(world);
            final WorldFlags updated = context.getFlags().with(flag, value);
            flag.apply(world, value);
            try {
                this.plugin.getWorldRepository().update(context, WorldProperty.FLAGS, updated);
                context.setFlags(updated);
            } catch (final RuntimeException exception) {
                flag.apply(world, previous);
                throw exception;
            }
        }
        this.feedback.send(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_VALUE,
                Map.of("%world_name%", name, "%flag%", flag.key(), "%input%", flag.read(world)));
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        final List<String> values = switch (arguments.length) {
            case 2 -> this.plugin.getWorldRegistry().getLoadedWorlds().stream().map(WorldContext::getName).toList();
            case 3 -> this.plugin.getFlagRegistry().getFlags().stream().map(WorldFlag::key).toList();
            case 4 -> this.plugin.getFlagRegistry().find(arguments[2].asString()).map(WorldFlag::valuesForCompletion).orElseGet(List::of);
            default -> List.of();
        };
        return arguments.length == 0 ? List.of() : CommandFeedback.complete(values, arguments[arguments.length - 1].asString());
    }
}
