package com.dev7ex.multiworld.command.world.group;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupManager;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupDeleteOperation;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * @author Dev7ex
 * @since 09.07.2025
 */
@PaperCommandProperties(name = "delete", permission = "multiworld.command.world.group.delete")
public class DeleteCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldScheduler scheduler;
    private final WorldLocalizationManager localizationManager;
    private final WorldGroupManager groupManager;
    private final WorldGroupRegistry groupRegistry;
    private final Logger logger;

    public DeleteCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.scheduler = plugin.getScheduler();
        this.localizationManager = plugin.getLocalizationManager();
        this.groupManager = plugin.getGroupManager();
        this.groupRegistry = plugin.getGroupRegistry();
        this.logger = plugin.getLogger();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (!this.scheduler.isGlobalThread()) {
            this.scheduler.runGlobal(() -> this.execute(commandSender, arguments));
            return;
        }

        if (arguments.length != 3) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_USAGE));
            return;
        }
        final String groupArgument = arguments[2].asString();

        this.resolveGroup(groupArgument).ifPresentOrElse(group -> {
            try {
                this.groupManager.delete(group.getId())
                        .ifSuccessOrElse(
                                deletedGroup -> this.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_SUCCESSFULLY_DELETED, deletedGroup, groupArgument),
                                failure -> this.handleFailure(commandSender, failure, group, groupArgument)
                        );

            } catch (final CompletionException exception) {
                this.logger.log(Level.WARNING, "Can't delete world group: " + group.getId(), exception);

                this.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_FAILED, group, groupArgument);
            }

        }, () -> this.reply(commandSender, this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_NOT_FOUND)
                .replaceText(builder -> builder.matchLiteral("%input%").replacement(groupArgument))));
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            return Collections.emptyList();
        }
        final String input = arguments[2].asString().toLowerCase(Locale.ROOT);

        return this.groupRegistry.getGroups().stream()
                .filter(group -> !this.groupRegistry.isDefaultGroup(group))
                .sorted()
                .flatMap(group -> Stream.of(group.getName(), String.valueOf(group.getId())))
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(input))
                .distinct()
                .toList();
    }

    @NotNull
    private Optional<WorldGroup> resolveGroup(@NotNull final String input) {
        try {
            return this.groupRegistry.find(Integer.parseInt(input))
                    .or(() -> this.groupRegistry.find(input));

        } catch (final NumberFormatException exception) {
            return this.groupRegistry.find(input);
        }
    }

    private void handleFailure(@NotNull final CommandSender commandSender,
                               @NotNull final WorldGroupDeleteOperation failure,
                               @NotNull final WorldGroup group,
                               @NotNull final String input) {
        final WorldLocalizationEntry localizationEntry = switch (failure) {
            case NOT_FOUND -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_NOT_FOUND;
            case NOT_EMPTY -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_NOT_EMPTY;
            case DEFAULT_GROUP -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_DEFAULT_GROUP;
            case HAS_SUB_GROUPS -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_HAS_SUB_GROUPS;
            case CANCELLED -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_DELETE_CANCELLED;
            case CANCELLED_SILENTLY -> null;
        };

        if (localizationEntry != null) {
            this.sendMessage(commandSender, localizationEntry, group, input);
        }
    }

    private void sendMessage(@NotNull final CommandSender commandSender,
                             @NotNull final WorldLocalizationEntry localizationEntry,
                             @NotNull final WorldGroup group,
                             @NotNull final String input) {
        this.reply(commandSender, this.localizationManager.resolveComponent(commandSender, localizationEntry)
                .replaceText(builder -> builder.matchLiteral("%input%").replacement(input))
                .replaceText(builder -> builder.matchLiteral("%group_id%").replacement(String.valueOf(group.getId())))
                .replaceText(builder -> builder.matchLiteral("%group_name%").replacement(group.getName()))
                .replaceText(builder -> builder.matchLiteral("%group_display_name%").replacement(group.getDisplayName()))
                .replaceText(builder -> builder.matchLiteral("%colored_group_display_name%").replacement(group.getColoredDisplayName())));
    }

    private void reply(@NotNull final CommandSender sender, @NotNull final Component message) {
        if (sender instanceof final Player player && !this.scheduler.isEntityThread(player)) {
            this.scheduler.runOnEntity(player, () -> player.sendMessage(message));
            return;
        }
        sender.sendMessage(message);
    }

}
