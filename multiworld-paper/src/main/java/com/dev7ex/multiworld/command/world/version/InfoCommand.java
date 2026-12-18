package com.dev7ex.multiworld.command.world.version;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldConfiguration;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * @author Dev7ex
 * @since 22.06.2025
 */
@PaperCommandProperties(name = "info", permission = "multiworld.command.world.version.info")
public class InfoCommand extends PaperCommand implements ArgumentTabCompleter {

    private final String command = "/world version info ";
    private final String infoPath = WorldLocalizationEntry.COMMAND_WORLD_VERSION_INFO_MESSAGE.getKey();

    private final MultiWorldPlugin plugin;
    private final MultiWorldConfiguration configuration;
    private final WorldLocalizationManager localizationManager;

    public InfoCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.plugin = plugin;
        this.configuration = plugin.getConfiguration();
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if ((arguments.length < 2) || (arguments.length > 3)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_VERSION_INFO_USAGE));
            return;
        }
        final int page;

        if (arguments.length == 2) {
            page = 1;

        } else {
            final String pageArgument = arguments[2].asString();

            try {
                page = Integer.parseInt(pageArgument);

            } catch (final NumberFormatException exception) {
                commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_NOT_FOUND)
                        .replaceText(builder -> builder.match("%page%").replacement(pageArgument)));
                return;
            }
        }
        final int maximumPages = this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_VERSION_INFO_MESSAGE);

        if ((page < 1) || (page > maximumPages)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_PAGINATION_OUT_OF_RANGE)
                    .replaceText(builder -> builder.match("%maximum_pages%").replacement(String.valueOf(maximumPages))));
            return;
        }
        commandSender.sendMessage(this.localizationManager.createHeader(commandSender, this.configuration.getPrefix()));
        this.localizationManager.resolveComponents(commandSender, this.infoPath + "." + page).stream()
                .map(component -> component
                        .replaceText(builder -> builder.match("%authors%").replacement(this.getAuthors()))
                        .replaceText(builder -> builder.match("%server_software%").replacement(Bukkit.getName()))
                        .replaceText(builder -> builder.match("%server_version%").replacement(Bukkit.getMinecraftVersion()))
                        .replaceText(builder -> builder.match("%plugin_version%").replacement(this.plugin.getPluginMeta().getVersion()))
                        .replaceText(builder -> builder.match("%java_version%").replacement(System.getProperty("java.version")))
                        .replaceText(builder -> builder.match("%os_name%").replacement(System.getProperty("os.name")))
                        .replaceText(builder -> builder.match("%os_arch%").replacement(System.getProperty("os.arch"))))
                .forEach(commandSender::sendMessage);
        commandSender.sendMessage(Component.empty());
        commandSender.sendMessage(this.localizationManager.createPagination(commandSender, page, this.command, WorldLocalizationEntry.COMMAND_WORLD_VERSION_INFO_MESSAGE));
        commandSender.sendMessage(this.localizationManager.createFooter(commandSender, this.configuration.getPrefix()));
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            return Collections.emptyList();
        }
        return IntStream.rangeClosed(1, this.localizationManager.resolveMaxPages(commandSender, WorldLocalizationEntry.COMMAND_WORLD_VERSION_INFO_MESSAGE))
                .mapToObj(String::valueOf)
                .toList();
    }

    @NotNull
    private Component getAuthors() {
        final List<Component> authors = this.plugin.getPluginMeta().getAuthors().stream()
                .filter(author -> !author.equalsIgnoreCase("Dev7ex"))
                .map(author -> (Component) Component.text(author, NamedTextColor.GREEN))
                .toList();

        if (authors.isEmpty()) {
            return Component.text("[]", NamedTextColor.GRAY);
        }
        return Component.join(net.kyori.adventure.text.JoinConfiguration.separator(Component.text(", ", NamedTextColor.GRAY)), authors);
    }

}