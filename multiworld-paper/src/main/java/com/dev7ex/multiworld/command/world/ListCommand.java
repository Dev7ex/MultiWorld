package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;

/**
 * @author Dev7ex
 * @since 20.05.2021
 */
@PaperCommandProperties(name = "list", permission = "multiworld.command.world.list")
public class ListCommand extends PaperCommand implements EmptyTabCompleter {

    private final WorldLocalizationManager localizationManager;
    private final WorldRegistry worldRegistry;

    public ListCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.localizationManager = plugin.getLocalizationManager();
        this.worldRegistry = plugin.getWorldRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 1) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LIST_USAGE));
            return;
        }
        final List<WorldContext> worldContexts = this.worldRegistry.getWorlds().stream()
                .sorted(Comparator.comparing(WorldContext::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        final TextComponent.Builder componentBuilder = Component.text();

        for (final WorldContext worldContext : worldContexts) {
            if (!componentBuilder.children().isEmpty()) {
                componentBuilder.append(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LIST_SEPARATOR));
            }
            final boolean loaded = worldContext.isLoaded();
            final boolean currentWorld = commandSender instanceof final Player player && player.getWorld().getName().equals(worldContext.getName());
            final NamedTextColor nameColor = loaded ? NamedTextColor.GREEN : NamedTextColor.RED;

            final Component statusComponent = this.localizationManager.resolveComponent(commandSender, loaded
                    ? WorldLocalizationEntry.COMMAND_WORLD_LIST_STATUS_LOADED
                    : WorldLocalizationEntry.COMMAND_WORLD_LIST_STATUS_UNLOADED);

            final TextComponent.Builder hoverBuilder = Component.text()
                    .append(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LIST_HOVER)
                            .replaceText(builder -> builder.match("%world_name%").replacement(worldContext.getName()))
                            .replaceText(builder -> builder.match("%world_status%").replacement(statusComponent)));

            if (currentWorld) {
                hoverBuilder.append(Component.newline())
                        .append(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LIST_HOVER_CURRENT_WORLD));
            }

            if (loaded && !currentWorld && commandSender instanceof Player) {
                hoverBuilder.append(Component.newline())
                        .append(Component.newline())
                        .append(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LIST_HOVER_TELEPORT));
            }
            final TextComponent.Builder worldComponent = Component.text()
                    .content(worldContext.getName())
                    .color(nameColor)
                    .hoverEvent(hoverBuilder.build());

            if (currentWorld) {
                worldComponent.decorate(TextDecoration.UNDERLINED);
            }

            if (loaded && !currentWorld && commandSender instanceof Player) {
                worldComponent.clickEvent(ClickEvent.runCommand("/world teleport " + worldContext.getName()));
            }
            componentBuilder.append(worldComponent);
        }

        if (worldContexts.isEmpty()) {
            componentBuilder.append(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LIST_EMPTY));
        }
        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LIST_MESSAGE)
                .replaceText(builder -> builder.match("%world_count%").replacement(String.valueOf(worldContexts.size())))
                .replaceText(builder -> builder.match("%world_names%").replacement(componentBuilder.build())));
    }

}