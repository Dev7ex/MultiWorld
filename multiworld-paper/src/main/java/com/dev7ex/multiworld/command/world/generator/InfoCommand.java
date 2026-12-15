package com.dev7ex.multiworld.command.world.generator;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorKey;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * @author Dev7ex
 * @since 20.11.2026
 */
@PaperCommandProperties(name = "info", permission = "multiworld.command.world.generator.info")
public class InfoCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final WorldGeneratorRegistry generatorRegistry;

    public InfoCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.generatorRegistry = plugin.getGeneratorRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GENERATOR_INFO_USAGE));
            return;
        }
        final String generatorName = arguments[2].asString();
        final Optional<WorldGeneratorProvider> optionalProvider = WorldGeneratorKey.tryCreate(generatorName)
                .flatMap(this.generatorRegistry::find);

        if (optionalProvider.isEmpty()) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_GENERATOR_INVALID)
                    .replaceText(builder -> builder.matchLiteral("%generator%").replacement(generatorName)));
            return;
        }
        final WorldGeneratorProvider provider = optionalProvider.get();

        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));

        this.localizationManager.resolveComponents(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GENERATOR_INFO_MESSAGE)
                .stream()
                .map(component -> component
                        .replaceText(builder -> builder.matchLiteral("%generator_key%").replacement(provider.key().toString()))
                        .replaceText(builder -> builder.matchLiteral("%generator_namespace%").replacement(provider.key().namespace()))
                        .replaceText(builder -> builder.matchLiteral("%generator_name%").replacement(provider.key().key()))
                        .replaceText(builder -> builder.matchLiteral("%generator_owner%").replacement(provider.owner()))
                        .replaceText(builder -> builder.matchLiteral("%generator_source%").replacement(provider.source().key())))
                .forEach(commandSender::sendMessage);

        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    @NotNull
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            return Collections.emptyList();
        }
        return this.generatorRegistry.getProviders().stream()
                .map(provider -> provider.key().toString())
                .sorted()
                .toList();
    }

}