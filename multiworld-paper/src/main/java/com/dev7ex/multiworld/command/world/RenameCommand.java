package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.command.world.support.CommandFeedback;
import com.dev7ex.multiworld.world.WorldTransferService;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import java.util.List;


@PaperCommandProperties(name = "rename", permission = "multiworld.command.world.rename")
public class RenameCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;
    private final CommandFeedback feedback;
    private final WorldTransferService transfers;

    public RenameCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.feedback = new CommandFeedback(plugin);
        this.transfers = new WorldTransferService(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            this.feedback.send(sender, WorldLocalizationEntry.COMMAND_WORLD_RENAME_USAGE);
            return;
        }
        this.transfers.renameWorld(sender, arguments[1].asString(), arguments[2].asString());
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        return arguments.length == 2 ? CommandFeedback.complete(this.plugin.getWorldRegistry().getUnloadedWorlds().stream()
                .map(WorldContext::getName).toList(), arguments[1].asString()) : List.of();
    }
}
