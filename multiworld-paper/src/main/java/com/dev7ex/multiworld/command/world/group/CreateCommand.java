package com.dev7ex.multiworld.command.world.group;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupManager;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * @author Dev7ex
 * @since 09.07.2025
 */
@PaperCommandProperties(name = "create", permission = "multiworld.command.world.group.create")
public class CreateCommand extends PaperCommand implements EmptyTabCompleter {

    private final WorldLocalizationManager localizationManager;
    private final WorldGroupManager groupManager;
    private final WorldGroupRegistry groupRegistry;

    public CreateCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.localizationManager = plugin.getLocalizationManager();
        this.groupManager = plugin.getGroupManager();
        this.groupRegistry = plugin.getGroupRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 4) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_USAGE));
            return;
        }
        final String groupName = arguments[2].asString();
        final String idArgument = arguments[3].asString();

        final int id;

        try {
            id = Integer.parseInt(idArgument);

        } catch (final NumberFormatException exception) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_VALIDATION_INVALID_NUMBER)
                    .replaceText(builder -> builder.matchLiteral("%input%").replacement(idArgument)));
            return;
        }

        this.groupManager.create(id, groupName, commandSender.getName())
                .ifSuccessOrElse(
                        group -> this.handleSuccess(commandSender, group),
                        failure -> this.handleFailure(commandSender, WorldGroupCreateOperation.INVALID_ID, id, groupName) // TODO: fix
                );
    }

    private void handleSuccess(@NotNull final CommandSender commandSender, @NotNull final WorldGroup group) {
        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_SUCCESSFULLY_CREATED)
                .replaceText(builder -> builder.matchLiteral("%group_id%").replacement(String.valueOf(group.getId())))
                .replaceText(builder -> builder.matchLiteral("%group_name%").replacement(group.getName()))
                .replaceText(builder -> builder.matchLiteral("%group_display_name%").replacement(group.getDisplayName()))
                .replaceText(builder -> builder.matchLiteral("%colored_group_display_name%").replacement(group.getColoredDisplayName())));
    }

    private void handleFailure(@NotNull final CommandSender commandSender,
                               @NotNull final WorldGroupCreateOperation operation,
                               final int id,
                               @NotNull final String groupName) {
        switch (operation) {
            case INVALID_ID -> commandSender.sendMessage(
                    this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_VALIDATION_INVALID_NUMBER)
                            .replaceText(builder -> builder.matchLiteral("%input%").replacement(String.valueOf(id)))
            );

            case INVALID_NAME -> commandSender.sendMessage(
                    this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_USAGE)
            );

            case ID_ALREADY_EXISTS -> commandSender.sendMessage(
                    this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_GROUP_ALREADY_EXISTS_ID)
                            .replaceText(builder -> builder.matchLiteral("%group_id%").replacement(String.valueOf(id)))
            );

            case NAME_ALREADY_EXISTS -> {
                final Optional<WorldGroup> existingGroup = this.groupRegistry.find(groupName);

                final String displayName = existingGroup.map(WorldGroup::getDisplayName)
                        .orElse(groupName);

                final Component coloredDisplayName = existingGroup.map(WorldGroup::getColoredDisplayName)
                        .orElseGet(() -> Component.text(groupName));

                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_GROUP_ALREADY_EXISTS_NAME)
                        .replaceText(builder -> builder.matchLiteral("%group_name%").replacement(groupName))
                        .replaceText(builder -> builder.matchLiteral("%group_display_name%").replacement(displayName))
                        .replaceText(builder -> builder.matchLiteral("%colored_group_display_name%").replacement(coloredDisplayName)));
            }

            case CANCELLED_SILENTLY -> {
                // Intentionally omitted.
            }
        }
    }

}