package com.dev7ex.multiworld.command.world.language;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@PaperCommandProperties(name = "info", permission = "multiworld.command.world.language.info")
public class InfoCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;

    public InfoCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 3) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_LANGUAGE_INFO_USAGE);
            return;
        }
        final String input = arguments[2].asString();
        final var registry = this.plugin.getLocalizationRegistry();
        final Locale locale = registry.getTranslationConfigurations().keySet().stream()
                .filter(value -> value.toString().equalsIgnoreCase(input) || value.toLanguageTag().equalsIgnoreCase(input))
                .findFirst().orElse(null);
        if (locale == null) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_LANGUAGE_UNKNOWN, Map.of("input", input));
            return;
        }
        this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_LANGUAGE_INFO,
                Map.of("input", locale.getDisplayName(registry.resolveLocale(sender)), "locale", locale.toString()));
        final var configuration = registry.resolveConfiguration(locale);
        final var localization = this.plugin.getLocalizationManager();
        final String path = WorldLocalizationEntry.COMMAND_WORLD_LANGUAGE_INFO_MESSAGE.getKey() + ".1";
        final Map<String, String> values = Map.of(
                "%name%", configuration.getString("meta.author", "-"),
                "%website%", configuration.getString("meta.website", "-"),
                "%contact%", configuration.getString("meta.contact", "-"),
                "%contributors%", String.valueOf(java.util.Objects.requireNonNullElse(configuration.get("meta.contributors"), "-")),
                "%version%", configuration.getString("meta.supported-plugin-version.min", "-") + " – " + configuration.getString("meta.supported-plugin-version.max", "-"),
                "%notes%", configuration.getString("meta.notes", "-"),
                "%last-update%", java.time.Instant.ofEpochMilli(configuration.getLong("meta.last-update", 0L)).toString());
        localization.resolveComponents(sender, path).forEach(component -> {
            var line = component;
            for (final var value : values.entrySet()) {
                line = line.replaceText(builder -> builder.matchLiteral(value.getKey()).replacement(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(value.getValue())));
            }
            sender.sendMessage(line);
        });
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        return arguments.length == 3 ? this.plugin.getLocalizationRegistry().getTranslationConfigurations()
                .keySet().stream().map(Locale::toString)
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[2].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList() : List.of();
    }
}
