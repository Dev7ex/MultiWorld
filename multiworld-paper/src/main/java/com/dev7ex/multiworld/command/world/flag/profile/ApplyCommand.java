package com.dev7ex.multiworld.command.world.flag.profile;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.api.world.flag.WorldFlagManager;
import com.dev7ex.multiworld.world.flag.WorldFlagProfileConfirmation;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "apply", permission = "multiworld.command.world.flag.profile.apply")
public class ApplyCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldFlagManager flagManager;
    private final WorldRegistry worldRegistry;
    private final WorldLocalizationManager localizationManager;
    private final WorldFlagProfileConfirmation confirmation;

    public ApplyCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.flagManager = plugin.getFlagManager();
        this.worldRegistry = plugin.getWorldRegistry();
        this.localizationManager = plugin.getLocalizationManager();
        this.confirmation = new WorldFlagProfileConfirmation(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 5) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_APPLY_USAGE);
            return;
        }
        final WorldContext context = this.worldRegistry.find(arguments[3].asString()).orElse(null);
        if (context == null) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("world_name", arguments[3].asString()));
            return;
        }
        this.flagManager.findProfile(arguments[4].asString()).ifPresentOrElse(
                profile -> this.confirmation.request(commandSender, context, profile,
                        MultiWorldPermission.COMMAND_WORLD_FLAG_PROFILE_APPLY, () -> {}),
                () -> this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_PROFILE_UNKNOWN, Map.of("input", arguments[4].asString())));
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length == 4) {
            return this.worldRegistry.getWorlds().stream().map(WorldContext::getName)
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[3].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        return arguments.length == 5 ? this.flagManager.getProfileNames().stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[4].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList() : List.of();
    }

}
