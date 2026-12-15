package com.dev7ex.multiworld.api.localization;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import com.dev7ex.multicommon.api.localization.LocalizationRegistry;
import com.dev7ex.multiworld.api.module.WorldModule;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

public interface WorldLocalizationRegistry extends WorldModule, LocalizationRegistry {

    @NotNull
    Locale resolveLocale(@NotNull final Audience audience);

    @NotNull
    Optional<FileConfiguration> findConfiguration(@NotNull final Locale locale);


    @NotNull
    FileConfiguration getDefaultConfiguration();

    @NotNull
    default FileConfiguration resolveConfiguration(@NotNull final Audience audience) {
        return this.resolveConfiguration(this.resolveLocale(audience));
    }

    @NotNull
    default FileConfiguration resolveConfiguration(@NotNull final Locale locale) {
        return this.findConfiguration(locale).orElseGet(this::getDefaultConfiguration);
    }

    @Deprecated
    int getMaxAvailablePages(@NotNull final Audience audience, @NotNull final String path);

    @Deprecated
    int getMaxAvailablePages(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry property);

    @Deprecated
    Component getComponent(@NotNull final Audience audience, @NotNull final String path);

    @Deprecated
    Component getComponent(@NotNull final Audience audience, @NotNull final String path, @NotNull final Consumer<TextReplacementConfig.Builder> builderConsumer);

    @Deprecated
    Component getComponent(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry property);

    @Deprecated
    Component getComponent(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry property, @NotNull final Consumer<TextReplacementConfig.Builder> builderConsumer);

    @Deprecated
    List<Component> getComponentList(@NotNull final Audience audience, @NotNull final String path);

    @Deprecated
    List<Component> getComponentList(@NotNull final Audience audience, @NotNull final String path, @NotNull final Map<String, String> replacements);

    @Deprecated
    List<Component> getComponentList(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry property);

    @Deprecated
    List<Component> getComponentList(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry property, @NotNull final Map<String, String> replacements);

    @Deprecated
    Component getNavigablePaginationComponent(@NotNull final Audience audience,
                                              final int currentPage,
                                              @NotNull final String command,
                                              @NotNull final String path);

    @Deprecated
    Component getNavigablePaginationComponent(@NotNull final Audience audience,
                                              final int currentPage,
                                              @NotNull final String command,
                                              @NotNull final WorldLocalizationEntry property);

    @Deprecated
    Component getHeader(@NotNull final Audience audience, @NotNull final Component replacement);

    @Deprecated
    Component getFooter(@NotNull final Audience audience, @NotNull final Component replacement);

    @Deprecated
    @NotNull
    DateTimeFormatter getDateTimeFormat(@NotNull final Audience audience);

    @Deprecated
    List<Component> getItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> placeholders);

    @Deprecated
    List<Component> getItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry);

}
