package com.dev7ex.multiworld.command.world.generator;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorProvider;
import com.dev7ex.multiworld.api.world.generator.WorldGeneratorRegistry;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 15.12.2026
 */
@PaperCommandProperties(name = "list", permission = "multiworld.command.world.generator.list")
public class ListCommand extends PaperCommand {

    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;
    private final WorldGeneratorRegistry generatorRegistry;

    public ListCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
        this.generatorRegistry = plugin.getGeneratorRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        final List<WorldGeneratorProvider> providers = this.generatorRegistry.getProviders().stream()
                .sorted(Comparator.comparing(provider -> provider.key().toString()))
                .toList();

        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));

        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GENERATOR_LIST_MESSAGE)
                .replaceText(builder -> builder.matchLiteral("%generator_count%").replacement(String.valueOf(providers.size()))));

        for (final WorldGeneratorProvider provider : providers) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender,
                    WorldLocalizationEntry.COMMAND_WORLD_GENERATOR_LIST_ENTRY,
                    Map.of(
                            "generator_key", provider.key().toString(),
                            "generator_namespace", provider.key().namespace(),
                            "generator_name", provider.key().key(),
                            "generator_owner", provider.owner(),
                            "generator_source", provider.source().key()
                    )));
        }
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

}