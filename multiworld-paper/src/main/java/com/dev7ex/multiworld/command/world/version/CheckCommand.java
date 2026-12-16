package com.dev7ex.multiworld.command.world.version;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import com.dev7ex.multiworld.api.updater.UpdateChecker;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 19.06.2025
 */
@PaperCommandProperties(name = "check", permission = "multiworld.command.world.version.check")
public class CheckCommand extends PaperCommand implements EmptyTabCompleter {

    private final WorldLocalizationManager localizationManager;
    private final UpdateChecker updateChecker;

    public CheckCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.localizationManager = plugin.getLocalizationManager();
        this.updateChecker = new UpdateChecker("Dev7ex/MultiWorld", plugin.getDescription().getVersion());
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_VERSION_CHECK_USAGE));
            return;
        }

        this.updateChecker.check().thenAccept(result -> {
            switch (result.status()) {
                case UPDATE_AVAILABLE ->
                        commandSender.sendMessage("A new version is available: " + result.latestVersion());
                case UP_TO_DATE -> commandSender.sendMessage("You are running the latest version");
                case DEVELOPMENT_BUILD -> commandSender.sendMessage("You are running a development build");
            }

        }).exceptionally(exception -> {
            commandSender.sendMessage("Failed to check for updates");
            return null;
        });
    }

}