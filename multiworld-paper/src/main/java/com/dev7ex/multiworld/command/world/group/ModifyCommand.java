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
import com.dev7ex.multiworld.api.world.group.WorldGroupProperty;
import com.dev7ex.multiworld.api.world.group.WorldGroupRegistry;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupModifyOperation;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Stream;

/**
 * @author Dev7ex
 * @since 28.12.2026
 */
@PaperCommandProperties(name = "modify", permission = "multiworld.command.world.group.modify")
public class ModifyCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final String PLACEHOLDER_GROUP_NAME = "%group_name%";
    private static final String PLACEHOLDER_PROPERTY = "%property%";
    private static final String PLACEHOLDER_INPUT = "%input%";
    private static final String ROOT_GROUP = "none";

    private static final Map<String, WorldGroupProperty> PROPERTIES = Map.of(
            "--name", WorldGroupProperty.NAME,
            "--display-name", WorldGroupProperty.DISPLAY_NAME,
            "--color", WorldGroupProperty.COLOR,
            "--icon", WorldGroupProperty.ICON,
            "--parent", WorldGroupProperty.PARENT_ID
    );

    private static final List<String> MATERIAL_NAMES = Arrays.stream(Material.values())
            .filter(Material::isItem)
            .filter(material -> !material.isAir())
            .map(Material::name)
            .sorted()
            .toList();

    private final WorldScheduler scheduler;
    private final WorldLocalizationManager localizationManager;
    private final WorldGroupManager groupManager;
    private final WorldGroupRegistry groupRegistry;

    public ModifyCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.scheduler = plugin.getScheduler();
        this.localizationManager = plugin.getLocalizationManager();
        this.groupManager = plugin.getGroupManager();
        this.groupRegistry = plugin.getGroupRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender,
                        @NotNull final PaperCommandArgument[] arguments) {
        if (!this.scheduler.isGlobalThread()) {
            this.scheduler.runGlobal(() -> this.execute(commandSender, arguments));
            return;
        }

        if (arguments.length < 5 || (arguments.length - 3) % 2 != 0) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                    WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_USAGE));
            return;
        }

        final String groupArgument = arguments[2].asString();
        final Optional<WorldGroup> optionalGroup = this.findGroup(groupArgument);

        if (optionalGroup.isEmpty()) {
            this.handleFailure(commandSender, WorldGroupModifyOperation.NOT_FOUND, groupArgument);
            return;
        }

        final WorldGroup group = optionalGroup.get();
        final Map<WorldGroupProperty, Object> properties = this.parseProperties(commandSender, arguments);

        if (properties == null) {
            return;
        }

        this.groupManager.modify(group.getId(), properties).ifSuccessOrElse(
                modifiedGroup -> this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                                WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_SUCCESSFULLY_MODIFIED)
                        .replaceText(builder -> builder.matchLiteral("%group_id%").replacement(String.valueOf(modifiedGroup.getId())))
                        .replaceText(builder -> builder.matchLiteral(ModifyCommand.PLACEHOLDER_GROUP_NAME).replacement(modifiedGroup.getName()))
                        .replaceText(builder -> builder.matchLiteral("%group_display_name%").replacement(modifiedGroup.getDisplayName()))
                        .replaceText(builder -> builder.matchLiteral("%colored_group_display_name%").replacement(modifiedGroup.getColoredDisplayName()))),
                failure -> this.handleFailure(commandSender, failure, groupArgument)
        );
    }

    @Override
    @NotNull
    public List<String> onTabComplete(@NotNull final CommandSender commandSender,
                                      @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3) {
            return List.of();
        }

        final int index = arguments.length - 1;
        final String input = arguments[index].asString().toLowerCase(Locale.ROOT);
        final List<String> suggestions;

        if (index == 2) {
            suggestions = this.groupRegistry.getGroups().stream()
                    .flatMap(group -> Stream.of(group.getName(), String.valueOf(group.getId())))
                    .toList();
        } else if (index % 2 != 0) {
            final List<String> usedOptions = new ArrayList<>();

            for (int position = 3; position < index; position += 2) {
                usedOptions.add(arguments[position].asString().toLowerCase(Locale.ROOT));
            }

            suggestions = ModifyCommand.PROPERTIES.keySet().stream()
                    .filter(option -> !usedOptions.contains(option))
                    .toList();
        } else {
            final Optional<WorldGroup> group = this.findGroup(arguments[2].asString());
            final WorldGroupProperty property = ModifyCommand.PROPERTIES.get(arguments[index - 1].asString().toLowerCase(Locale.ROOT));

            suggestions = (group.isEmpty() || property == null)
                    ? List.of()
                    : this.getPropertySuggestions(group.get(), property);
        }

        return suggestions.stream()
                .filter(suggestion -> suggestion.toLowerCase(Locale.ROOT).startsWith(input))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    @Nullable
    private Map<WorldGroupProperty, Object> parseProperties(@NotNull final CommandSender commandSender,
                                                            @NotNull final PaperCommandArgument[] arguments) {
        final Map<WorldGroupProperty, Object> properties = new EnumMap<>(WorldGroupProperty.class);

        for (int index = 3; index < arguments.length; index += 2) {
            final String option = arguments[index].asString();
            final String value = arguments[index + 1].asString();
            final WorldGroupProperty property = ModifyCommand.PROPERTIES.get(option.toLowerCase(Locale.ROOT));

            if (property == null) {
                this.sendPropertyError(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_INVALID_PROPERTY, option, value);
                return null;
            }

            if (properties.containsKey(property)) {
                this.sendPropertyError(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_DUPLICATE_PROPERTY, option, value);
                return null;
            }

            try {
                properties.put(property, this.parseValue(property, value));
            } catch (final IllegalArgumentException exception) {
                this.sendPropertyError(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_INVALID_PROPERTY_VALUE, option, value);
                return null;
            }
        }

        return properties;
    }

    @Nullable
    private Object parseValue(@NotNull final WorldGroupProperty property, @NotNull final String value) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("Property value must not be blank");
        }

        return switch (property) {
            case NAME, DISPLAY_NAME -> value;

            case COLOR -> {
                final TextColor color = value.startsWith("#")
                        ? TextColor.fromHexString(value)
                        : NamedTextColor.NAMES.value(value.toLowerCase(Locale.ROOT));

                if (color == null) {
                    throw new IllegalArgumentException("Invalid color");
                }

                yield color;
            }

            case ICON -> {
                final Material material = Material.matchMaterial(value);

                if (material == null || material.isAir() || !material.isItem()) {
                    throw new IllegalArgumentException("Invalid icon material");
                }

                yield material;
            }

            case PARENT_ID -> ModifyCommand.ROOT_GROUP.equalsIgnoreCase(value)
                    ? null
                    : this.findGroup(value)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown parent group"))
                    .getId();

            default -> throw new IllegalArgumentException("Unsupported property: " + property);
        };
    }

    @NotNull
    private List<String> getPropertySuggestions(@NotNull final WorldGroup group,
                                                @NotNull final WorldGroupProperty property) {
        return switch (property) {
            case NAME -> List.of(group.getName());
            case DISPLAY_NAME -> List.of(group.getDisplayName());

            case COLOR -> Stream.concat(
                    Stream.of(group.getColor().asHexString()),
                    NamedTextColor.NAMES.keys().stream()
            ).toList();

            case ICON -> ModifyCommand.MATERIAL_NAMES;

            case PARENT_ID -> this.groupRegistry.isDefaultGroup(group)
                    ? List.of()
                    : Stream.concat(Stream.of(ModifyCommand.ROOT_GROUP), this.groupRegistry.getGroups().stream()
                            .filter(candidate -> candidate.getId() != group.getId())
                            .filter(candidate -> !this.groupRegistry.isDescendant(candidate.getId(), group.getId()))
                            .flatMap(candidate -> Stream.of(candidate.getName(), String.valueOf(candidate.getId()))))
                    .toList();

            default -> List.of();
        };
    }

    @NotNull
    private Optional<WorldGroup> findGroup(@NotNull final String input) {
        try {
            return this.groupRegistry.find(Integer.parseInt(input))
                    .or(() -> this.groupRegistry.find(input));
        } catch (final NumberFormatException exception) {
            return this.groupRegistry.find(input);
        }
    }

    private void sendPropertyError(@NotNull final CommandSender commandSender,
                                   @NotNull final WorldLocalizationEntry entry,
                                   @NotNull final String property,
                                   @NotNull final String input) {
        this.reply(commandSender, this.localizationManager.resolveComponent(commandSender, entry)
                .replaceText(builder -> builder.matchLiteral(ModifyCommand.PLACEHOLDER_PROPERTY).replacement(property))
                .replaceText(builder -> builder.matchLiteral(ModifyCommand.PLACEHOLDER_INPUT).replacement(input)));
    }

    private void handleFailure(@NotNull final CommandSender commandSender,
                               @NotNull final WorldGroupModifyOperation operation,
                               @NotNull final String groupName) {
        final WorldLocalizationEntry entry = switch (operation) {
            case NOT_FOUND -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_NOT_FOUND;
            case NAME_ALREADY_EXISTS -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_NAME_ALREADY_EXISTS;
            case DEFAULT_GROUP -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_DEFAULT_GROUP;
            case PARENT_NOT_FOUND -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_PARENT_NOT_FOUND;
            case CIRCULAR_HIERARCHY -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_CIRCULAR_HIERARCHY;
            case INVALID_PROPERTY, INVALID_VALUE, STORAGE_FAILURE ->
                    WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_FAILED;
            case CANCELLED -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_MODIFY_CANCELLED;
            case CANCELLED_SILENTLY -> null;
        };

        if (entry == null) {
            return;
        }

        this.reply(commandSender, this.localizationManager.resolveComponent(commandSender, entry)
                .replaceText(builder -> builder.matchLiteral(ModifyCommand.PLACEHOLDER_GROUP_NAME).replacement(groupName)));
    }

    private void reply(@NotNull final CommandSender sender, @NotNull final Component message) {
        if (sender instanceof final Player player && !this.scheduler.isEntityThread(player)) {
            this.scheduler.runOnEntity(player, () -> player.sendMessage(message));
            return;
        }
        sender.sendMessage(message);
    }

}
