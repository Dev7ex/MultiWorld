package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.world.WorldTransferService;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;


@PaperCommandProperties(name = "rename", permission = "multiworld.command.world.rename")
public class RenameCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private final WorldTransferService transfers;

    public RenameCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
        this.transfers = new WorldTransferService(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_RENAME_USAGE);
            return;
        }
        this.transfers.renameWorld(sender, arguments[1].asString(), arguments[2].asString());
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        return arguments.length == 2 ? this.plugin.getWorldRegistry().getUnloadedWorlds().stream()
                .map(WorldContext::getName)
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[1].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList() : List.of();
    }
}
