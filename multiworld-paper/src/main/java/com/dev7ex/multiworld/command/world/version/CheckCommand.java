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
    private final com.dev7ex.multiworld.command.world.support.CommandFeedback feedback;

    public CheckCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.localizationManager = plugin.getLocalizationManager();
        this.feedback = new com.dev7ex.multiworld.command.world.support.CommandFeedback(plugin);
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
                        this.feedback.send(commandSender, WorldLocalizationEntry.COMMAND_RESULT_VERSION_UPDATE, java.util.Map.of("%input%", result.latestVersion()));
                case UP_TO_DATE -> this.feedback.send(commandSender, WorldLocalizationEntry.COMMAND_RESULT_VERSION_CURRENT);
                case DEVELOPMENT_BUILD -> this.feedback.send(commandSender, WorldLocalizationEntry.COMMAND_RESULT_VERSION_DEVELOPMENT);
            }

        }).exceptionally(exception -> {
            this.feedback.send(commandSender, WorldLocalizationEntry.COMMAND_RESULT_VERSION_FAILED);
            return null;
        });
    }

}