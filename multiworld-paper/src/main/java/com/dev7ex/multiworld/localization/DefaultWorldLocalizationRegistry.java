package com.dev7ex.multiworld.localization;

import com.dev7ex.multicommon.api.configuration.ConfigurationProvider;
import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import com.dev7ex.multicommon.api.configuration.JsonConfiguration;
import com.dev7ex.multicommon.api.localization.LocalizationMeta;
import com.dev7ex.multicommon.api.text.TextFormatter;
import com.dev7ex.multicommon.api.util.Files;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import com.dev7ex.multiworld.module.DefaultWorldModule;
import lombok.AccessLevel;
import lombok.Getter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * @author Dev7ex
 * @since 13.04.2025
 */
@Getter(AccessLevel.PUBLIC)
public class DefaultWorldLocalizationRegistry extends DefaultWorldModule implements WorldLocalizationRegistry {

    private static final String DEFAULT_DATE_TIME_PATTERN = "dd.MM.yyyy-HH:mm:ss";

    private final Map<Locale, FileConfiguration> translationConfigurations = new ConcurrentHashMap<>();
    private final Locale defaultLocale = new Locale("en", "US");

    public DefaultWorldLocalizationRegistry(@NotNull final MultiWorldApi multiWorldApi) {
        super(multiWorldApi);
    }

    @Override
    public void onEnable() {
        super.getMultiWorldApi().saveResource("language/de_DE.json", true);
        super.getMultiWorldApi().saveResource("language/en_US.json", true);
        super.getMultiWorldApi().saveResource("language/ru_RU.json", true);
        super.getMultiWorldApi().saveResource("language/es_ES.json", true);
        super.getMultiWorldApi().saveResource("language/fr_FR.json", true);
        super.getMultiWorldApi().saveResource("language/it_IT.json", true);
        super.getMultiWorldApi().saveResource("language/ja_JP.json", true);
        super.getMultiWorldApi().saveResource("language/ko_KR.json", true);
        super.getMultiWorldApi().saveResource("language/pl_PL.json", true);
        super.getMultiWorldApi().saveResource("language/pt_BR.json", true);
        super.getMultiWorldApi().saveResource("language/tr_TR.json", true);
        super.getMultiWorldApi().saveResource("language/uk_UA.json", true);
        super.getMultiWorldApi().saveResource("language/zh_CN.json", true);

        for (final File file : Files.getFiles(Objects.requireNonNull(super.getMultiWorldApi().getLanguageDirectory()))) {
            if ((file.isFile()) && (file.getName().endsWith(".json"))) {
                final String[] parts = file.getName().replaceAll(".json", "").split("_");
                final Locale locale = new Locale(parts[0], parts[1]);

                try {
                    final FileConfiguration nextConfiguration = ConfigurationProvider.getProvider(JsonConfiguration.class).load(file);
                    this.translationConfigurations.put(locale, nextConfiguration);

                } catch (final IOException exception) {
                    super.getMultiWorldApi().getLogger().log(Level.SEVERE,
                            String.format("Can't load configuration File for Locale %s", locale),
                            exception);
                }
            }
        }
        super.getMultiWorldApi().getLogger().info(String.format("Found: [%d] Translation Files",
                this.translationConfigurations.size()));
    }

    @Override
    public void onDisable() {
        this.translationConfigurations.clear();
    }

    @Override
    public void register(@NotNull final Locale locale, @NotNull final File file) {
        try {
            final FileConfiguration configuration = ConfigurationProvider.getProvider(JsonConfiguration.class).load(file);
            this.translationConfigurations.put(locale, configuration);

        } catch (final IOException exception) {
            super.getMultiWorldApi().getLogger().log(Level.SEVERE,
                    String.format("Can't load configuration File for Locale %s", locale),
                    exception);
        }
    }

    @Override
    public void unregister(@NotNull final Locale locale) {
        this.translationConfigurations.remove(locale);
    }

    @Override
    public void unregister(@NotNull final String localeCode) {
        if (localeCode.isEmpty()) {
            throw new IllegalArgumentException("The localeCode parameter must not be null or empty.");
        }

        final String[] parts = localeCode.split("_");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid localeCode format. Expected format: 'language_COUNTRY', e.g., 'en_US'.");
        }
        this.translationConfigurations.remove(new Locale(parts[0], parts[1]));
    }


    @Override
    public boolean isRegistered(@NotNull final Locale locale) {
        return this.translationConfigurations.containsKey(locale);
    }

    @Override
    public boolean isRegistered(@NotNull final String localeCode) {
        if (localeCode.isEmpty()) {
            throw new IllegalArgumentException("The localeCode parameter must not be null or empty.");
        }

        final String[] parts = localeCode.split("_");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid localeCode format. Expected format: 'language_COUNTRY', e.g., 'en_US'.");
        }
        return this.translationConfigurations.containsKey(new Locale(parts[0], parts[1]));
    }

    @Override
    public Optional<LocalizationMeta> findMeta(@NotNull final Locale locale) {
        return Optional.empty();
    }


    @Override
    public Locale getLocale(@NotNull final CommandSender commandSender) {
        return (commandSender instanceof final Player player) ? player.locale() : this.defaultLocale;
    }

    @Override
    @NotNull
    public Locale resolveLocale(@NotNull final Audience audience) {
        return audience.getOrDefault(Identity.LOCALE, this.defaultLocale);
    }

    @Override
    @NotNull
    public Optional<FileConfiguration> findConfiguration(@NotNull final Locale locale) {
        return Optional.ofNullable(this.translationConfigurations.get(locale));
    }

    @Override
    @NotNull
    public FileConfiguration getDefaultConfiguration() {
        return this.findConfiguration(this.defaultLocale)
                .orElseThrow(() -> new IllegalStateException("Default localization configuration is not registered"));
    }


}