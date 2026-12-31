package com.dev7ex.multiworld.command.world.language;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Locale;

/**
 * @author Dev7ex
 * @since 06.06.2025
 */
@PaperCommandProperties(name = "list", permission = "multiworld.command.world.language.list")
public class ListCommand extends PaperCommand implements EmptyTabCompleter {

    private final WorldLocalizationManager localizationManager;
    private final WorldLocalizationRegistry localizationRegistry;

    public ListCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.localizationManager = plugin.getLocalizationManager();
        this.localizationRegistry = plugin.getLocalizationRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LANGUAGE_LIST_USAGE));
            return;
        }
        final Collection<Locale> locales = this.localizationRegistry.getTranslationConfigurations().keySet();
        final TextComponent.Builder componentBuilder = Component.text();

        for (final Locale locale : locales.stream().sorted(java.util.Comparator.comparing(Locale::toString)).toList()) {
            if (!componentBuilder.children().isEmpty()) {
                componentBuilder.append(Component.text(", ", NamedTextColor.GRAY));
            }
            final TextComponent.Builder hoverBuilder = Component.text()
                    .append(Component.text(locale.toLanguageTag(), NamedTextColor.GRAY));
            final boolean underline = (this.localizationRegistry.resolveLocale(commandSender).equals(locale));

            final TextComponent.Builder localeComponent = Component.text()
                    .content(locale.getDisplayName(this.localizationRegistry.resolveLocale(commandSender)))
                    .color(NamedTextColor.GREEN)
                    .hoverEvent(hoverBuilder.build())
                    .clickEvent(ClickEvent.runCommand("/world language info " + locale.toString()));

            if (underline) {
                localeComponent.decorate(TextDecoration.UNDERLINED);
            }

            componentBuilder.append(localeComponent);
        }
        commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_LANGUAGE_LIST_MESSAGE)
                .replaceText(builder -> builder.match("%locale_names%").replacement(componentBuilder.build())));
    }

}
