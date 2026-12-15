package com.dev7ex.multiworld.localization;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 13.12.2026
 */
public class DefaultWorldLocalizationManager implements WorldLocalizationManager {

    private final MultiWorldApi multiWorldApi;

    public DefaultWorldLocalizationManager(@NotNull final MultiWorldApi multiWorldApi) {
        this.multiWorldApi = multiWorldApi;
    }

    @Override
    public int resolveMaxPages(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry) {
        final FileConfiguration configuration = this.multiWorldApi.getLocalizationRegistry().resolveConfiguration(audience);
        final FileConfiguration section = configuration.getSection(entry.getKey());

        if (section == null) {
            return 1;
        }
        return section.getKeys().stream()
                .mapToInt(Integer::parseInt)
                .filter(page -> page > 0)
                .max()
                .orElse(1);
    }

    @Override
    public Component resolveComponent(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry) {
        return null;
    }

    @Override
    public List<Component> resolveComponents(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry) {
        return List.of();
    }

    @Override
    public List<Component> resolveComponents(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> replacements) {
        return List.of();
    }

    @Override
    public Component createPagination(@NotNull final Audience audience, final int currentPage, @NotNull final String command, @NotNull final WorldLocalizationEntry entry) {
        return null;
    }

    @Override
    public Component createHeader(@NotNull final Audience audience, @NotNull final Component replacement) {
        return null;
    }

    @Override
    public Component createFooter(@NotNull final Audience audience, @NotNull final Component replacement) {
        return null;
    }

    @Override
    public List<Component> resolveItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> placeholders) {
        return List.of();
    }

    @Override
    public List<Component> resolveItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry) {
        return List.of();
    }

    @Override
    public @NotNull DateTimeFormatter resolveDateTimeFormatter(@NotNull final Audience audience) {
        return null;
    }
}
