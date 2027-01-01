package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.logging.Level;

@PaperCommandProperties(name = "debug", permission = "multiworld.command.world.debug")
public class DebugCommand extends PaperCommand implements EmptyTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private boolean enabled;
    private Level previousLevel;

    public DebugCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 1) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_DEBUG_USAGE);
            return;
        }
        this.plugin.getScheduler().runGlobal(() -> {
            if (this.enabled) {
                this.plugin.getLogger().setLevel(this.previousLevel);
            } else {
                this.previousLevel = this.plugin.getLogger().getLevel();
                this.plugin.getLogger().setLevel(Level.FINE);
            }
            this.enabled = !this.enabled;
            this.localizationManager.sendMessage(sender, this.enabled ? WorldLocalizationEntry.COMMAND_WORLD_DEBUG_ENABLED
                    : WorldLocalizationEntry.COMMAND_WORLD_DEBUG_DISABLED);
        });
    }
}
