package com.dev7ex.multiworld.command.world.support;

import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import java.util.logging.Level;

/** Shared localized command feedback and thread-safe replies. */
public final class CommandFeedback {

    private final MultiWorldPlugin plugin;

    public CommandFeedback(final MultiWorldPlugin plugin) {
        this.plugin = plugin;
    }

    public Component text(final CommandSender sender, final WorldLocalizationEntry entry, final Map<String, String> replacements) {
        Component text = this.plugin.getLocalizationManager().resolveComponent(sender, entry);
        for (final var replacement : replacements.entrySet()) {
            text = text.replaceText(builder -> builder.matchLiteral(replacement.getKey()).replacement(replacement.getValue()));
        }
        return text;
    }

    public void reply(final CommandSender sender, final Component message) {
        if (sender instanceof final Player player && !this.plugin.getScheduler().isEntityThread(player)) {
            this.plugin.getScheduler().runOnEntity(player, () -> player.sendMessage(message));
        } else {
            sender.sendMessage(message);
        }
    }

    public void send(final CommandSender sender, final WorldLocalizationEntry entry, final Map<String, String> values) {
        if (sender instanceof final Player player && !this.plugin.getScheduler().isEntityThread(player)) {
            this.plugin.getScheduler().runOnEntity(player, () -> sender.sendMessage(this.text(sender, entry, values)));
        } else {
            sender.sendMessage(this.text(sender, entry, values));
        }
    }

    public void send(final CommandSender sender, final WorldLocalizationEntry entry) {
        this.send(sender, entry, Map.of());
    }

    public void failure(final CommandSender sender, final Exception exception) {
        this.plugin.getLogger().log(Level.WARNING, "World command operation failed", exception);
        this.send(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
    }

    public void respond(final CommandSender sender, final Runnable response) {
        if (sender instanceof final Player player && !this.plugin.getScheduler().isEntityThread(player)) {
            this.plugin.getScheduler().runOnEntity(player, response);
        } else {
            response.run();
        }
    }

    public OptionalInt resolvePage(final CommandSender sender, final String input, final int maximum) {
        final int page;
        try {
            page = Integer.parseInt(input);
        } catch (final NumberFormatException exception) {
            this.send(sender, WorldLocalizationEntry.MESSAGE_PAGINATION_NOT_FOUND, Map.of("%page%", input));
            return OptionalInt.empty();
        }
        if (page < 1 || page > maximum) {
            this.send(sender, WorldLocalizationEntry.MESSAGE_PAGINATION_OUT_OF_RANGE, Map.of("%maximum_pages%", String.valueOf(maximum)));
            return OptionalInt.empty();
        }
        return OptionalInt.of(page);
    }

    public static List<String> pages(final int maximum) {
        return IntStream.rangeClosed(1, maximum).mapToObj(String::valueOf).toList();
    }

    public static List<String> complete(final List<String> candidates, final String input) {
        final String prefix = input.toLowerCase(Locale.ROOT);
        return candidates.stream().distinct().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(prefix))
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}
