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

}
