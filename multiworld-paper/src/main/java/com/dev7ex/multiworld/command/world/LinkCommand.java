package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.world.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.logging.Level;

/** @author Dev7ex */
@PaperCommandProperties(name = "link", permission = "multiworld.command.world.link")
public final class LinkCommand extends PaperCommand implements ArgumentTabCompleter {

    private static final String REMOVE = "--remove";
    private final MultiWorldPlugin plugin;

    public LinkCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 4) {
            this.send(sender, WorldLocalizationEntry.COMMAND_WORLD_LINK_USAGE, Map.of());
            return;
        }
        final String source = arguments[1].asString();
        final String environment = arguments[2].asString();
        final String target = arguments[3].asString();
        this.plugin.getScheduler().runGlobal(() -> this.link(sender, source, environment, target));
    }

    private void link(final CommandSender sender, final String sourceName, final String input, final String targetName) {
        final WorldContext source = this.plugin.getWorldRegistry().find(sourceName).orElse(null);
        final WorldEnvironment environment = this.environment(input);
        final boolean remove = REMOVE.equalsIgnoreCase(targetName);
        final WorldContext target = remove ? null : this.plugin.getWorldRegistry().find(targetName).orElse(null);
        final Map<String, String> values = Map.of("%world_name%", sourceName, "%target_world%", targetName, "%environment%", input);

        if (source == null || (!remove && target == null)) {
            this.send(sender, WorldLocalizationEntry.COMMAND_WORLD_LINK_NOT_FOUND, values);
            return;
        }
        if (environment == null || !WorldLinks.supports(source.getEnvironment(), environment)
                || (target != null && target.getEnvironment() != environment)) {
            this.send(sender, WorldLocalizationEntry.COMMAND_WORLD_LINK_INVALID_ENVIRONMENT, values);
            return;
        }
        try {
            final WorldLinks next = source.getLinks().with(environment, target == null ? null : target.getKey());
            if (next.equals(source.getLinks())) {
                this.send(sender, WorldLocalizationEntry.COMMAND_WORLD_LINK_UNCHANGED, values);
                return;
            }
            this.plugin.getWorldRepository().update(source, WorldProperty.LINKS, next);
            source.setLinks(next);
            this.send(sender, remove ? WorldLocalizationEntry.COMMAND_WORLD_LINK_REMOVED
                    : WorldLocalizationEntry.COMMAND_WORLD_LINK_SUCCESS, values);
        } catch (final RuntimeException exception) {
            this.plugin.getLogger().log(Level.WARNING, "Could not update world portal link", exception);
            this.send(sender, WorldLocalizationEntry.COMMAND_WORLD_LINK_FAILED, values);
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 2 || arguments.length > 4) return List.of();
        final String input = arguments[arguments.length - 1].asString().toLowerCase(Locale.ROOT);
        final WorldContext source = arguments.length > 2
                ? this.plugin.getWorldRegistry().find(arguments[1].asString()).orElse(null) : null;
        final Stream<String> choices;
        if (arguments.length == 2) {
            choices = this.plugin.getWorldRegistry().getWorlds().stream().map(WorldContext::getName);
        } else if (source == null) return List.of();
        else if (arguments.length == 3) {
            choices = Stream.of(WorldEnvironment.values()).filter(env -> WorldLinks.supports(source.getEnvironment(), env)).map(Enum::name);
        } else {
            final WorldEnvironment env = this.environment(arguments[2].asString());
            if (env == null || !WorldLinks.supports(source.getEnvironment(), env)) return List.of();
            choices = Stream.concat(Stream.of(REMOVE), this.plugin.getWorldRegistry().getWorlds().stream()
                    .filter(world -> world.getEnvironment() == env).map(WorldContext::getName));
        }
        return choices.filter(value -> value.toLowerCase(Locale.ROOT).startsWith(input)).distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private WorldEnvironment environment(final String input) {
        try {
            return WorldEnvironment.valueOf(input.toUpperCase(Locale.ROOT));
        } catch (final IllegalArgumentException exception) {
            return null;
        }
    }

    private void send(final CommandSender sender, final WorldLocalizationEntry entry, final Map<String, String> values) {
        final Runnable response = () -> {
            var message = this.plugin.getLocalizationManager().resolveComponent(sender, entry);
            for (final var value : values.entrySet()) {
                message = message.replaceText(builder -> builder.matchLiteral(value.getKey()).replacement(value.getValue()));
            }
            sender.sendMessage(message);
        };
        if (sender instanceof final Player player) this.plugin.getScheduler().runOnEntity(player, response);
        else response.run();
    }
}
