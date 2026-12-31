package com.dev7ex.multiworld.command.world.support;

import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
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

    public static List<String> complete(final List<String> candidates, final String input) {
        final String prefix = input.toLowerCase(Locale.ROOT);
        return candidates.stream().distinct().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(prefix))
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}
