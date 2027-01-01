package com.dev7ex.multiworld.api.localization;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 07.12.2026
 */
public interface WorldLocalizationManager {

    int resolveMaxPages(@NotNull final Audience audience,
                        @NotNull final WorldLocalizationEntry entry);

    Component resolveComponent(@NotNull final Audience audience,
                               @NotNull final WorldLocalizationEntry entry);

    @NotNull
    Component resolveComponent(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> replacements);

    /**
     * Sends a localized message. Platform implementations should dispatch player
     * replies on the owning entity thread when called from another thread.
     *
     * @param audience the recipient
     * @param entry the localization entry
     */
    default void sendMessage(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry) {
        this.sendMessage(audience, entry, Map.of());
    }

    /**
     * Sends a localized message with literal placeholder replacements.
     * Placeholder keys are supplied without the surrounding percent signs.
     */
    default void sendMessage(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry,
                             @NotNull final Map<String, String> replacements) {
        audience.sendMessage(this.resolveComponent(audience, entry, replacements));
    }

    List<Component> resolveComponents(@NotNull final Audience audience,
                                      @NotNull final WorldLocalizationEntry entry);


    List<Component> resolveComponents(@NotNull final Audience audience,
                                      @NotNull final String path);

    List<Component> resolveComponents(@NotNull final Audience audience,
                                      @NotNull final WorldLocalizationEntry entry,
                                      @NotNull final Map<String, String> replacements);

    Component createPagination(@NotNull final Audience audience,
                               final int currentPage,
                               @NotNull final String command,
                               @NotNull final WorldLocalizationEntry entry);

    Component createPagination(@NotNull final Audience audience,
                               final int currentPage,
                               final int maxPages,
                               @NotNull final String command);

    @NotNull
    Component createHeader(@NotNull final Audience audience,
                           @NotNull final Component replacement);

    Component createFooter(@NotNull final Audience audience,
                           @NotNull final Component replacement);

    List<Component> resolveItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> placeholders);

    List<Component> resolveItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry);

    @NotNull
    DateTimeFormatter resolveDateTimeFormatter(@NotNull final Audience audience);

}
