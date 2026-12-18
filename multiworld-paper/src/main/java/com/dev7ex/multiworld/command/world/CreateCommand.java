package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.*;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.generator.ChunkGenerator;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * @author Dev7ex
 * @since 20.05.2021
 */
@PaperCommandProperties(name = "create", permission = "multiworld.command.world.create")
public class CreateCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldLocalizationManager localizationManager;
    private final WorldGeneratorRegistry generatorRegistry;
    private final WorldGeneratorResolver generatorResolver;
    private final WorldFactory worldFactory;
    private final WorldRegistry registry;

    public CreateCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.localizationManager = plugin.getLocalizationManager();
        this.generatorRegistry = plugin.getGeneratorRegistry();
        this.generatorResolver = plugin.getGeneratorResolver();
        this.worldFactory = plugin.getWorldFactory();
        this.registry = plugin.getWorldRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if ((arguments.length < 3) || ((arguments.length - 3) % 2 != 0)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CREATE_USAGE));
            return;
        }
        final String firstArgument = arguments[1].asString();
        final String worldName = firstArgument.equalsIgnoreCase("%creator_name%")
                ? commandSender.getName()
                : firstArgument;

        this.registry.find(worldName).ifPresentOrElse(worldHolder -> {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_ALREADY_EXISTS)
                    .replaceText(builder -> builder.match("%world_name%").replacement(worldName))
                    .replaceText(builder -> builder.match("%world_display_name%").replacement(worldHolder.getDisplayName()))
                    .replaceText(builder -> builder.match("%world_colored_display_name%").replacement(worldHolder.getColoredDisplayName())));

        }, () -> {
            final String environmentName = arguments[2].asString().toUpperCase(Locale.ROOT);
            final WorldEnvironment environment;

            try {
                environment = WorldEnvironment.valueOf(environmentName);

            } catch (final IllegalArgumentException exception) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_ENVIRONMENT_INVALID)
                        .replaceText(builder -> builder.match("%environment_name%").replacement(environmentName)));
                return;
            }
            final WorldBuilder worldBuilder = new WorldBuilder(worldName).environment(environment);
            final Set<String> usedParameters = new HashSet<>();

            for (int index = 3; index < arguments.length; index += 2) {
                final String parameter = this.resolveParameter(arguments[index].asString());
                final String value = arguments[index + 1].asString();

                if (!usedParameters.add(parameter)) {
                    commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CREATE_DUPLICATE_PARAMETER)
                            .replaceText(builder -> builder.match("%parameter%").replacement(parameter)));
                    return;
                }

                switch (parameter) {
                    case "--generator": {
                        final Optional<ChunkGenerator> generator = this.generatorResolver.resolve(value, worldName);

                        if (generator.isEmpty()) {
                            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CREATE_INVALID_GENERATOR)
                                    .replaceText(builder -> builder.match("%generator%").replacement(value)));
                            return;
                        }
                        worldBuilder.generator(value, generator.get());
                        break;
                    }

                    case "--seed": {
                        final long seed;

                        try {
                            seed = Long.parseLong(value);

                        } catch (final NumberFormatException exception) {
                            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_INVALID_SEED)
                                    .replaceText(builder -> builder.match("%seed%").replacement(value)));
                            return;
                        }
                        worldBuilder.seed(seed);
                        break;
                    }

                    case "--world-type": {
                        final WorldType worldType;

                        try {
                            worldType = WorldType.valueOf(value.toUpperCase(Locale.ROOT));

                        } catch (final IllegalArgumentException exception) {
                            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_INVALID_TYPE)
                                    .replaceText(builder -> builder.match("%world_type%").replacement(value)));
                            return;
                        }
                        worldBuilder.type(worldType);
                        break;
                    }

                    case "--structures": {
                        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CREATE_INVALID_PARAMETER_VALUE)
                                    .replaceText(builder -> builder.match("%parameter%").replacement(parameter))
                                    .replaceText(builder -> builder.match("%value%").replacement(value)));
                            return;
                        }
                        worldBuilder.generateStructures(Boolean.parseBoolean(value));
                        break;
                    }

                    case "--hardcore": {
                        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CREATE_INVALID_PARAMETER_VALUE)
                                    .replaceText(builder -> builder.match("%parameter%").replacement(parameter))
                                    .replaceText(builder -> builder.match("%value%").replacement(value)));
                            return;
                        }
                        worldBuilder.hardcore(Boolean.parseBoolean(value));
                        break;
                    }

                    case "--generator-settings": {
                        worldBuilder.generatorSettings(value);
                        break;
                    }

                    default: {
                        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_CREATE_UNKNOWN_PARAMETER)
                                .replaceText(builder -> builder.match("%parameter%").replacement(parameter)));
                        return;
                    }
                }
            }
            this.worldFactory.create(commandSender, worldBuilder);
        });
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 2) {
            return Collections.emptyList();
        }

        if (arguments.length == 2) {
            return this.registry.find(commandSender.getName()).isEmpty()
                    ? List.of("%creator_name%")
                    : Collections.emptyList();
        }

        if (arguments.length == 3) {
            return WorldEnvironment.names();
        }

        if (arguments.length % 2 == 0) {
            final Set<String> usedParameters = new HashSet<>();

            for (int index = 3; index < arguments.length - 1; index += 2) {
                usedParameters.add(this.resolveParameter(arguments[index].asString()));
            }
            return List.of("--generator", "--seed", "--world-type", "--structures", "--hardcore", "--generator-settings").stream()
                    .filter(parameter -> !usedParameters.contains(parameter))
                    .toList();
        }

        return switch (this.resolveParameter(arguments[arguments.length - 2].asString())) {
            case "--generator" -> this.generatorRegistry.getProviders().stream()
                    .map(provider -> provider.key().toString())
                    .sorted()
                    .toList();

            case "--seed" -> List.of(String.valueOf(ThreadLocalRandom.current().nextLong()));
            case "--world-type" -> WorldType.names();
            case "--structures", "--hardcore" -> List.of("true", "false");
            default -> Collections.emptyList();
        };
    }

    @NotNull
    private String resolveParameter(@NotNull final String parameter) {
        return switch (parameter.toLowerCase(Locale.ROOT)) {
            case "-g", "--generator" -> "--generator";
            case "-s", "--seed" -> "--seed";
            case "-t", "--world-type" -> "--world-type";
            case "--structures" -> "--structures";
            case "--hardcore" -> "--hardcore";
            case "--generator-settings" -> "--generator-settings";
            default -> parameter;
        };
    }

}