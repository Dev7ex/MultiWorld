
package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.command.world.blacklist.*;
import com.dev7ex.multiworld.command.world.blacklist.HelpCommand;
import com.dev7ex.multiworld.command.world.blacklist.ListCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * @author Dev7ex
 * @since 04.01.2025
 */
@PaperCommandProperties(name = "blacklist", permission = "multiworld.command.world.blacklist")
public class BlacklistCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private final HelpCommand helpCommand;

    public BlacklistCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
        this.helpCommand = new HelpCommand(plugin);

        this.registerSubCommand(new AddCommand(plugin));
        this.registerSubCommand(new DisableCommand(plugin));
        this.registerSubCommand(new EnableCommand(plugin));
        this.registerSubCommand(this.helpCommand);
        this.registerSubCommand(new ListCommand(plugin));
        this.registerSubCommand(new RemoveCommand(plugin));
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        final String action = this.resolveAction(arguments);
        final PaperCommand child = super.findSubCommand(action).orElse(this.helpCommand);
        if (child.hasPermission() && !sender.hasPermission(child.getPermission())) {
            sender.sendMessage(this.localizationManager.resolveComponent(sender, WorldLocalizationEntry.MESSAGE_NO_PERMISSION));
            return;
        }
        child.execute(sender, arguments);
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length == 2) {
            final java.util.ArrayList<String> candidates = new java.util.ArrayList<>(this.plugin.getWorldRegistry().getWorlds().stream()
                    .map(com.dev7ex.multiworld.api.world.WorldContext::getName).toList());
            if (!this.helpCommand.hasPermission() || sender.hasPermission(this.helpCommand.getPermission())) candidates.add("help");
            return candidates.stream()
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[1].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        if (arguments.length == 3 && !arguments[1].asString().equalsIgnoreCase("help")) {
            return super.getSubCommands().values().stream()
                    .filter(child -> !child.getName().equalsIgnoreCase("help"))
                    .filter(child -> !child.hasPermission() || sender.hasPermission(child.getPermission()))
                    .map(PaperCommand::getName)
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[2].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        return super.findSubCommand(this.resolveAction(arguments))
                .filter(child -> !child.hasPermission() || sender.hasPermission(child.getPermission()))
                .filter(ArgumentTabCompleter.class::isInstance)
                .map(child -> ((ArgumentTabCompleter) child).onTabComplete(sender, arguments)).orElseGet(List::of);
    }

    private String resolveAction(final PaperCommandArgument[] arguments) {
        if (arguments.length < 2) return "help";
        if (arguments.length >= 3 && !arguments[2].asString().equalsIgnoreCase("help")
                && super.findSubCommand(arguments[2].asString().toLowerCase(Locale.ROOT)).isPresent()) {
            return arguments[2].asString().toLowerCase(Locale.ROOT);
        }
        return "help";
    }
}
