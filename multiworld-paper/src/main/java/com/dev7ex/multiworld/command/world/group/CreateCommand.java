package com.dev7ex.multiworld.command.world.group;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.group.*;
import com.dev7ex.multiworld.api.world.group.operation.WorldGroupCreateOperation;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * @author Dev7ex
 * @since 09.07.2025
 */
@PaperCommandProperties(name = "create", permission = "multiworld.command.world.group.create")
public class CreateCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final String PROPERTY_ID = "--id";
    private static final String PROPERTY_PARENT = "--parent";

    private static final String PLACEHOLDER_INPUT = "%input%";
    private static final String PLACEHOLDER_PROPERTY = "%property%";
    private static final String PLACEHOLDER_GROUP_ID = "%group_id%";
    private static final String PLACEHOLDER_GROUP_NAME = "%group_name%";
    private static final String PLACEHOLDER_GROUP_DISPLAY_NAME = "%group_display_name%";
    private static final String PLACEHOLDER_COLORED_GROUP_DISPLAY_NAME = "%colored_group_display_name%";

    private static final List<String> PROPERTIES = List.of(
            CreateCommand.PROPERTY_ID,
            CreateCommand.PROPERTY_PARENT,
            WorldGroupProperty.DISPLAY_NAME.getArgument(),
            WorldGroupProperty.COLOR.getArgument(),
            WorldGroupProperty.ICON.getArgument()
    );

    private final WorldScheduler scheduler;
    private final WorldLocalizationManager localizationManager;
    private final WorldGroupFactory groupFactory;
    private final WorldGroupManager groupManager;
    private final WorldGroupRegistry groupRegistry;
    private final Logger logger;

    public CreateCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.scheduler = plugin.getScheduler();
        this.localizationManager = plugin.getLocalizationManager();
        this.groupFactory = plugin.getGroupFactory();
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

        if (arguments.length < 4) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                    WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_USAGE));
            return;
        }
        final String groupName = arguments[2].asString();
        final Optional<Map<String, String>> optionalProperties = this.resolveProperties(commandSender, arguments);

        if (optionalProperties.isEmpty()) {
            return;
        }
        final Map<String, String> properties = optionalProperties.get();

        if (groupName.isBlank() || !properties.containsKey(CreateCommand.PROPERTY_ID)) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                    WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_USAGE));
            return;
        }
        final String idArgument = properties.get(CreateCommand.PROPERTY_ID);
        final int id;

        try {
            id = Integer.parseInt(idArgument);

        } catch (final NumberFormatException exception) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                            WorldLocalizationEntry.MESSAGE_VALIDATION_INVALID_NUMBER)
                    .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_INPUT).replacement(idArgument)));
            return;
        }

        if (id < 0) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                            WorldLocalizationEntry.MESSAGE_VALIDATION_INVALID_NUMBER)
                    .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_INPUT).replacement(idArgument)));
            return;
        }

        if (commandSender.getName().isBlank()) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                    WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_INVALID_CREATOR_NAME));
            return;
        }
        final WorldGroupBuilder groupBuilder = this.groupFactory.builder()
                .id(id)
                .name(groupName)
                .creatorName(commandSender.getName());

        if (!this.applyProperties(commandSender, groupBuilder, properties, id)) {
            return;
        }
        final WorldGroup worldGroup = groupBuilder.build();

        try {
            this.groupManager.create(worldGroup).ifSuccessOrElse(group -> {
                this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                                WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_SUCCESSFULLY_CREATED)
                        .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_GROUP_ID).replacement(String.valueOf(group.getId())))
                        .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_GROUP_NAME).replacement(group.getName()))
                        .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_GROUP_DISPLAY_NAME).replacement(group.getDisplayName()))
                        .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_COLORED_GROUP_DISPLAY_NAME).replacement(group.getColoredDisplayName())));

            }, operation -> this.handleFailure(commandSender, operation, worldGroup, properties));

        } catch (final CompletionException exception) {
            this.logger.log(Level.WARNING, exception, () -> "Can't create world group: " + id);

            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                            WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_FAILED)
                    .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_GROUP_NAME).replacement(groupName)));
        }
    }

    @Override
    @NotNull
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 4) {
            return Collections.emptyList();
        }
        final int index = arguments.length - 1;
        final String input = arguments[index].asString().toLowerCase(Locale.ROOT);

        if (arguments.length == 4) {
            return CreateCommand.PROPERTY_ID.startsWith(input)
                    ? List.of(CreateCommand.PROPERTY_ID)
                    : Collections.emptyList();
        }
        final boolean legacySyntax = !arguments[3].asString().startsWith("--");
        final int firstPropertyIndex = legacySyntax ? 4 : 3;

        if ((index - firstPropertyIndex) % 2 == 0) {
            final Set<String> usedProperties = new HashSet<>();

            if (legacySyntax) {
                usedProperties.add(CreateCommand.PROPERTY_ID);
            }

            for (int propertyIndex = firstPropertyIndex; propertyIndex < index; propertyIndex += 2) {
                usedProperties.add(arguments[propertyIndex].asString().toLowerCase(Locale.ROOT));
            }

            return CreateCommand.PROPERTIES.stream()
                    .filter(property -> !usedProperties.contains(property))
                    .filter(property -> property.startsWith(input))
                    .toList();
        }
        final String property = arguments[index - 1].asString().toLowerCase(Locale.ROOT);
        final String groupName = arguments[2].asString();

        final Stream<String> suggestions = switch (property) {
            case CreateCommand.PROPERTY_ID -> IntStream.rangeClosed(1, Integer.MAX_VALUE)
                    .filter(id -> !this.groupRegistry.isRegistered(id))
                    .limit(5)
                    .mapToObj(String::valueOf);

            case CreateCommand.PROPERTY_PARENT -> this.groupRegistry.getGroups().stream()
                    .sorted()
                    .flatMap(group -> Stream.of(group.getName(), String.valueOf(group.getId())))
                    .distinct();

            default -> WorldGroupProperty.findByArgument(property)
                    .map(groupProperty -> switch (groupProperty) {
                        case DISPLAY_NAME -> groupName.isEmpty()
                                ? Stream.<String>empty()
                                : Stream.of(groupName.substring(0, 1).toUpperCase(Locale.ROOT) + groupName.substring(1));

                        case COLOR -> NamedTextColor.NAMES.keys().stream()
                                .sorted();

                        case ICON -> Arrays.stream(Material.values())
                                .filter(material -> !material.isLegacy())
                                .filter(Material::isItem)
                                .filter(material -> !material.isAir())
                                .map(Material::name)
                                .sorted();

                        default -> Stream.<String>empty();
                    })
                    .orElseGet(Stream::empty);
        };

        return suggestions
                .filter(suggestion -> suggestion.toLowerCase(Locale.ROOT).startsWith(input))
                .toList();
    }

    @NotNull
    private Optional<Map<String, String>> resolveProperties(@NotNull final CommandSender commandSender,
                                                            @NotNull final PaperCommandArgument[] arguments) {
        final Map<String, String> properties = new LinkedHashMap<>();
        int index = 3;

        if (!arguments[index].asString().startsWith("--")) {
            properties.put(CreateCommand.PROPERTY_ID, arguments[index].asString());
            index++;
        }

        while (index < arguments.length) {
            final String property = arguments[index].asString().toLowerCase(Locale.ROOT);

            if (!CreateCommand.PROPERTIES.contains(property) || properties.containsKey(property)) {
                this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                                WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_INVALID_PROPERTY)
                        .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_PROPERTY).replacement(property)));
                return Optional.empty();
            }

            if ((index + 1 >= arguments.length) || arguments[index + 1].asString().startsWith("--")) {
                this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                        WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_USAGE));
                return Optional.empty();
            }
            properties.put(property, arguments[index + 1].asString());
            index += 2;
        }

        return Optional.of(properties);
    }

    private boolean applyProperties(@NotNull final CommandSender commandSender,
                                    @NotNull final WorldGroupBuilder groupBuilder,
                                    @NotNull final Map<String, String> properties,
                                    final int id) {
        final String parentInput = properties.get(CreateCommand.PROPERTY_PARENT);

        if ((parentInput != null) && !this.applyParent(commandSender, groupBuilder, parentInput, id)) {
            return false;
        }
        final String displayName = properties.get(WorldGroupProperty.DISPLAY_NAME.getArgument());

        if (displayName != null) {
            if (displayName.isBlank()) {
                return this.rejectProperty(commandSender, WorldGroupProperty.DISPLAY_NAME.getArgument(), displayName);
            }
            groupBuilder.displayName(displayName);
        }
        final String colorInput = properties.get(WorldGroupProperty.COLOR.getArgument());

        if (colorInput != null) {
            final TextColor color = colorInput.startsWith("#")
                    ? TextColor.fromHexString(colorInput)
                    : NamedTextColor.NAMES.value(colorInput.toLowerCase(Locale.ROOT));

            if (color == null) {
                return this.rejectProperty(commandSender, WorldGroupProperty.COLOR.getArgument(), colorInput);
            }
            groupBuilder.color(color);
        }
        final String iconInput = properties.get(WorldGroupProperty.ICON.getArgument());

        if (iconInput != null) {
            final Material material = Material.matchMaterial(iconInput);

            if ((material == null) || material.isLegacy() || !material.isItem() || material.isAir()) {
                return this.rejectProperty(commandSender, WorldGroupProperty.ICON.getArgument(), iconInput);
            }
            groupBuilder.icon(material);
        }

        return true;
    }

    private boolean applyParent(@NotNull final CommandSender commandSender,
                                @NotNull final WorldGroupBuilder groupBuilder,
                                @NotNull final String input,
                                final int id) {
        final Optional<WorldGroup> optionalParent = this.resolveGroup(input);

        if (optionalParent.isEmpty()) {
            this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                            WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_PARENT_NOT_FOUND)
                    .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_INPUT).replacement(input)));
            return false;
        }
        final WorldGroup parent = optionalParent.get();

        if (parent.getId() == id) {
            return this.rejectProperty(commandSender, CreateCommand.PROPERTY_PARENT, input);
        }
        groupBuilder.parentId(parent.getId());

        return true;
    }

    private boolean rejectProperty(@NotNull final CommandSender commandSender,
                                   @NotNull final String property,
                                   @NotNull final String input) {
        this.reply(commandSender, this.localizationManager.resolveComponent(commandSender,
                        WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_INVALID_PROPERTY_VALUE)
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_PROPERTY).replacement(property))
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_INPUT).replacement(input)));

        return false;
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
                               @NotNull final WorldGroupCreateOperation operation,
                               @NotNull final WorldGroup group,
                               @NotNull final Map<String, String> properties) {
        final WorldLocalizationEntry localizationEntry = switch (operation) {
            case INVALID_ID -> WorldLocalizationEntry.MESSAGE_VALIDATION_INVALID_NUMBER;
            case INVALID_NAME -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_USAGE;
            case INVALID_CREATOR_NAME -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_INVALID_CREATOR_NAME;
            case INVALID_PARENT_ID -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_INVALID_PROPERTY_VALUE;
            case PARENT_NOT_FOUND -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_PARENT_NOT_FOUND;
            case ID_ALREADY_EXISTS -> WorldLocalizationEntry.MESSAGE_WORLD_GROUP_ALREADY_EXISTS_ID;
            case NAME_ALREADY_EXISTS -> WorldLocalizationEntry.MESSAGE_WORLD_GROUP_ALREADY_EXISTS_NAME;
            case CANCELLED -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_CREATE_CANCELLED;
            case CANCELLED_SILENTLY -> null;
        };

        if (localizationEntry == null) {
            return;
        }
        final WorldGroup messageGroup = (operation == WorldGroupCreateOperation.NAME_ALREADY_EXISTS)
                ? this.groupRegistry.find(group.getName()).orElse(group)
                : group;

        final String input = (operation == WorldGroupCreateOperation.INVALID_ID)
                ? String.valueOf(group.getId())
                : properties.getOrDefault(CreateCommand.PROPERTY_PARENT, "-");

        this.reply(commandSender, this.localizationManager.resolveComponent(commandSender, localizationEntry)
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_INPUT).replacement(input))
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_PROPERTY).replacement(CreateCommand.PROPERTY_PARENT))
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_GROUP_ID).replacement(String.valueOf(messageGroup.getId())))
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_GROUP_NAME).replacement(messageGroup.getName()))
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_GROUP_DISPLAY_NAME).replacement(messageGroup.getDisplayName()))
                .replaceText(builder -> builder.matchLiteral(CreateCommand.PLACEHOLDER_COLORED_GROUP_DISPLAY_NAME).replacement(messageGroup.getColoredDisplayName())));
    }

    private void reply(@NotNull final CommandSender sender, @NotNull final Component message) {
        if (sender instanceof final Player player && !this.scheduler.isEntityThread(player)) {
            this.scheduler.runOnEntity(player, () -> player.sendMessage(message));
            return;
        }
        sender.sendMessage(message);
    }

}
