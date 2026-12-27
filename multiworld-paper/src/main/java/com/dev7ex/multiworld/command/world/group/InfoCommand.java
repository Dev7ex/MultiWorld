package com.dev7ex.multiworld.command.world.group;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * @author Dev7ex
 * @since 09.07.2025
 */
@PaperCommandProperties(name = "info", permission = "multiworld.command.world.group.info")
public class InfoCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final WorldGroupRegistry groupRegistry;

    public InfoCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.groupRegistry = plugin.getGroupRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_USAGE));
            return;
        }
        final String groupArgument = arguments[2].asString();

        this.resolveGroup(groupArgument).ifPresentOrElse(group -> {
            this.sendInformation(commandSender, group);

        }, () -> commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_NOT_FOUND)
                .replaceText(builder -> builder.matchLiteral("%input%").replacement(groupArgument))));
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            return Collections.emptyList();
        }
        final String input = arguments[2].asString().toLowerCase(Locale.ROOT);

        return this.groupRegistry.getGroups().stream()
                .sorted()
                .flatMap(group -> Stream.of(group.getName(), String.valueOf(group.getId())))
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(input))
                .distinct()
                .toList();
    }

    private void sendInformation(@NotNull final CommandSender commandSender, @NotNull final WorldGroup group) {
        final List<WorldGroup> subGroups = this.groupRegistry.getSubGroups(group);

        final String registrationTimestamp = this.localizationManager.resolveDateTimeFormatter(commandSender)
                .format(Instant.ofEpochMilli(group.getRegistrationTimestamp()).atZone(ZoneId.systemDefault()));

        final Component parentComponent = this.groupRegistry.findParent(group)
                .map(this::createGroupComponent)
                .orElseGet(() -> this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_NONE));

        final Component subGroupsComponent = this.createSubGroupsComponent(commandSender, subGroups);

        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));

        this.localizationManager.resolveComponents(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_MESSAGE).stream()
                .map(component -> component
                        .replaceText(builder -> builder.matchLiteral("%group_id%").replacement(String.valueOf(group.getId())))
                        .replaceText(builder -> builder.matchLiteral("%group_name%").replacement(group.getName()))
                        .replaceText(builder -> builder.matchLiteral("%group_display_name%").replacement(group.getDisplayName()))
                        .replaceText(builder -> builder.matchLiteral("%colored_group_display_name%").replacement(group.getColoredDisplayName()))
                        .replaceText(builder -> builder.matchLiteral("%group_color%").replacement(group.getColor().asHexString()))
                        .replaceText(builder -> builder.matchLiteral("%group_icon%").replacement(group.getIcon().name()))
                        .replaceText(builder -> builder.matchLiteral("%creator_name%").replacement(group.getCreatorName()))
                        .replaceText(builder -> builder.matchLiteral("%registration_timestamp%").replacement(registrationTimestamp))
                        .replaceText(builder -> builder.matchLiteral("%parent_group%").replacement(parentComponent))
                        .replaceText(builder -> builder.matchLiteral("%sub_groups%").replacement(subGroupsComponent))
                        .replaceText(builder -> builder.matchLiteral("%sub_group_count%").replacement(String.valueOf(subGroups.size()))))
                .forEach(commandSender::sendMessage);

        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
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

    @NotNull
    private Component createGroupComponent(@NotNull final WorldGroup group) {
        return group.getColoredDisplayName()
                .clickEvent(ClickEvent.runCommand("/world group info " + group.getId()));
    }

    @NotNull
    private Component createSubGroupsComponent(@NotNull final CommandSender commandSender, @NotNull final List<WorldGroup> subGroups) {
        if (subGroups.isEmpty()) {
            return this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_NONE);
        }
        final Component separator = this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_SEPARATOR);

        return Component.join(
                JoinConfiguration.separator(separator),
                subGroups.stream()
                        .map(this::createGroupComponent)
                        .toList()
        );
    }

}