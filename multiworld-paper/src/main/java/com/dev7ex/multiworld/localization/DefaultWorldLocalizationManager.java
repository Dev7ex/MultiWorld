package com.dev7ex.multiworld.localization;

import com.dev7ex.multicommon.api.configuration.FileConfiguration;
import com.dev7ex.multicommon.api.text.TextFormatter;
import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 13.12.2026
 */
public class DefaultWorldLocalizationManager implements WorldLocalizationManager {

    private static final String DEFAULT_DATE_TIME_PATTERN = "dd.MM.yyyy-HH:mm:ss";
    private static final int PAGINATION_RANGE = 5;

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
                .filter(key -> key.matches("[0-9]+"))
                .mapToInt(Integer::parseInt)
                .filter(page -> page > 0)
                .max()
                .orElse(1);
    }

    @Override
    @NotNull
    public Component resolveComponent(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry) {
        return this.resolveComponent(audience, entry, Map.of());
    }

    @Override
    @NotNull
    public Component resolveComponent(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> replacements) {
        final FileConfiguration configuration = this.multiWorldApi.getLocalizationRegistry().resolveConfiguration(audience);
        final Object value = configuration.contains(entry.getKey()) ? configuration.get(entry.getKey())
                : this.multiWorldApi.getLocalizationRegistry().getDefaultConfiguration().get(entry.getKey());

        if (value == null) {
            return this.createMissingComponent(entry.getKey());
        }
        return this.createComponent(value, replacements);
    }

    @Override
    public void sendMessage(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry,
                            @NotNull final Map<String, String> replacements) {
        final Map<String, String> placeholders = Map.copyOf(replacements);

        if (audience instanceof final Player player && !this.multiWorldApi.getScheduler().isEntityThread(player)) {
            this.multiWorldApi.getScheduler().runOnEntity(player, () -> {
                if (player.isOnline()) {
                    player.sendMessage(this.resolveComponent(player, entry, placeholders));
                }
            });
            return;
        }

        audience.sendMessage(this.resolveComponent(audience, entry, placeholders));
    }

    @Override
    @NotNull
    public List<Component> resolveComponents(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry) {
        return this.resolveComponents(audience, entry, Map.of());
    }

    @Override
    public List<Component> resolveComponents(@NotNull final Audience audience, @NotNull final String path) {
        return this.resolveComponents(audience, path, Map.of());
    }

    @Override
    @NotNull
    public List<Component> resolveComponents(@NotNull final Audience audience, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> replacements) {
        return this.resolveComponents(audience, entry.getKey(), replacements);
    }

    @NotNull
    public List<Component> resolveComponents(@NotNull final Audience audience, @NotNull final String path, @NotNull final Map<String, String> replacements) {
        final FileConfiguration configuration = this.multiWorldApi.getLocalizationRegistry().resolveConfiguration(audience);
        final Object value = configuration.contains(path) ? configuration.get(path)
                : this.multiWorldApi.getLocalizationRegistry().getDefaultConfiguration().get(path);

        if (value == null) {
            return List.of(this.createMissingComponent(path));
        }

        if (!(value instanceof final List<?> values)) {
            return List.of(this.createComponent(value, replacements));
        }
        return values.stream()
                .map(element -> this.createComponent(element, replacements))
                .toList();
    }

    @Override
    @NotNull
    public Component createPagination(@NotNull final Audience audience, final int currentPage, @NotNull final String command, @NotNull final WorldLocalizationEntry entry) {
        return this.createPagination(audience, currentPage, this.resolveMaxPages(audience, entry), command);
    }

    @Override
    @NotNull
    public Component createPagination(@NotNull final Audience audience, final int currentPage, final int maxPages,
                                      @NotNull final String command) {
        if ((currentPage < 1) || (currentPage > maxPages)) {
            throw new IllegalArgumentException("Current page is out of range");
        }
        final Component pageIndicator = this.resolveComponent(audience, WorldLocalizationEntry.MESSAGE_PAGINATION_INDICATOR);
        final Component previousPage = this.resolveComponent(audience, WorldLocalizationEntry.MESSAGE_PAGINATION_PREVIOUS);
        final Component nextPage = this.resolveComponent(audience, WorldLocalizationEntry.MESSAGE_PAGINATION_NEXT);
        final Component gotoPage = this.resolveComponent(audience, WorldLocalizationEntry.MESSAGE_PAGINATION_GOTO);

        final TextComponent.Builder builder = Component.text();

        builder.append(pageIndicator)
                .append(Component.text(" " + currentPage + "/" + maxPages, NamedTextColor.GREEN))
                .append(Component.space())
                .append(Component.text("[", NamedTextColor.DARK_GRAY));

        if (currentPage > 1) {
            builder.append(Component.text("«", NamedTextColor.GRAY)
                            .hoverEvent(HoverEvent.showText(previousPage))
                            .clickEvent(ClickEvent.runCommand(command + (currentPage - 1))))
                    .append(Component.space());
        }
        final int startPage = Math.max(1, Math.min(currentPage - DefaultWorldLocalizationManager.PAGINATION_RANGE / 2, maxPages - DefaultWorldLocalizationManager.PAGINATION_RANGE + 1));
        final int endPage = (int) Math.min(maxPages, (long) startPage + DefaultWorldLocalizationManager.PAGINATION_RANGE - 1);

        if (startPage > 1) {
            builder.append(this.createPageComponent(1, currentPage, command, gotoPage))
                    .append(Component.text(startPage > 2 ? " ... " : " | ", NamedTextColor.DARK_GRAY));
        }

        for (long page = startPage; page <= endPage; page++) {
            if (page != startPage) {
                builder.append(Component.text(" | ", NamedTextColor.DARK_GRAY));
            }
            builder.append(this.createPageComponent((int) page, currentPage, command, gotoPage));
        }

        if (endPage < maxPages) {
            builder.append(Component.text(endPage < maxPages - 1 ? " ... " : " | ", NamedTextColor.DARK_GRAY))
                    .append(this.createPageComponent(maxPages, currentPage, command, gotoPage));
        }

        if (currentPage < maxPages) {
            builder.append(Component.space())
                    .append(Component.text("»", NamedTextColor.GRAY)
                            .hoverEvent(HoverEvent.showText(nextPage))
                            .clickEvent(ClickEvent.runCommand(command + (currentPage + 1))));
        }
        builder.append(Component.text("]", NamedTextColor.DARK_GRAY));

        return builder.build();
    }

    @Override
    @NotNull
    public Component createHeader(@NotNull final Audience audience, @NotNull final Component replacement) {
        final List<Component> components = this.resolveComponents(audience, WorldLocalizationEntry.MESSAGE_LAYOUT_HEADER)
                .stream()
                .map(component -> component.replaceText(builder -> builder.matchLiteral("%placeholder%").replacement(replacement)))
                .toList();

        return Component.join(JoinConfiguration.separator(Component.newline()), components);
    }

    @Override
    @NotNull
    public Component createFooter(@NotNull final Audience audience, @NotNull final Component replacement) {
        final List<Component> components = this.resolveComponents(audience, WorldLocalizationEntry.MESSAGE_LAYOUT_FOOTER)
                .stream()
                .map(component -> component.replaceText(builder -> builder.matchLiteral("%placeholder%").replacement(replacement)))
                .toList();

        return Component.join(JoinConfiguration.separator(Component.newline()), components);
    }

    @Override
    @NotNull
    public List<Component> resolveItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry, @NotNull final Map<String, String> placeholders) {
        final FileConfiguration configuration = this.multiWorldApi.getLocalizationRegistry().resolveConfiguration(commandSender);
        final Object value = configuration.contains(entry.getKey()) ? configuration.get(entry.getKey())
                : this.multiWorldApi.getLocalizationRegistry().getDefaultConfiguration().get(entry.getKey());

        if (value instanceof final String text) {
            return List.of(this.parseComponent(text, placeholders));
        }

        if (!(value instanceof final List<?> values)) {
            return List.of();
        }
        return values.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .map(text -> this.parseComponent(text, placeholders))
                .toList();
    }

    @Override
    @NotNull
    public List<Component> resolveItemLore(@NotNull final CommandSender commandSender, @NotNull final WorldLocalizationEntry entry) {
        return this.resolveItemLore(commandSender, entry, Map.of());
    }

    @Override
    @NotNull
    public DateTimeFormatter resolveDateTimeFormatter(@NotNull final Audience audience) {
        final Locale locale = this.multiWorldApi.getLocalizationRegistry().resolveLocale(audience);
        final FileConfiguration configuration = this.multiWorldApi.getLocalizationRegistry().resolveConfiguration(locale);
        final String pattern = configuration.getString(WorldLocalizationEntry.FORMAT_DATE_TIME.getKey(), "");

        return DateTimeFormatter.ofPattern(pattern.isBlank() ? DefaultWorldLocalizationManager.DEFAULT_DATE_TIME_PATTERN : pattern, locale);
    }

    @NotNull
    private Component createComponent(@NotNull final Object value, @NotNull final Map<String, String> replacements) {
        if (value instanceof final String text) {
            return this.parseComponent(text, replacements);
        }
        final String text = this.resolveString(value, "text");
        final String hover = this.resolveString(value, "hover");
        final Object click = this.resolveProperty(value, "click");

        if (text == null) {
            throw new IllegalArgumentException("Localization component does not contain a valid text property");
        }
        Component component = this.parseComponent(text, replacements);

        if ((hover != null) && (!hover.isEmpty())) {
            component = component.hoverEvent(HoverEvent.showText(this.parseComponent(hover, replacements)));
        }

        if (click != null) {
            component = component.clickEvent(this.createClickEvent(click, replacements));
        }
        return component;
    }

    @NotNull
    private Component createPageComponent(final int page, final int currentPage, @NotNull final String command, @NotNull final Component gotoPage) {
        if (page == currentPage) {
            return Component.text(page, NamedTextColor.GREEN);
        }
        return Component.text(page, NamedTextColor.WHITE)
                .decoration(TextDecoration.UNDERLINED, true)
                .hoverEvent(HoverEvent.showText(gotoPage.replaceText(builder -> builder.matchLiteral("%page_index%").replacement(String.valueOf(page)))))
                .clickEvent(ClickEvent.runCommand(command + page));
    }

    @NotNull
    private Component createMissingComponent(@NotNull final String path) {
        return TextFormatter.parse("§cMissing translation for: " + path);
    }

    @NotNull
    private Component parseComponent(@NotNull final String text, @NotNull final Map<String, String> replacements) {
        Component component = TextFormatter.parse(text)
                .replaceText(builder -> builder.matchLiteral("%prefix%")
                        .replacement(this.multiWorldApi.getConfiguration().getPrefix()));

        for (final Map.Entry<String, String> replacement : replacements.entrySet()) {
            component = component.replaceText(builder -> builder.matchLiteral(this.placeholder(replacement.getKey()))
                    .replacement(replacement.getValue()));
        }
        return component;
    }

    @NotNull
    private ClickEvent createClickEvent(@NotNull final Object value, @NotNull final Map<String, String> replacements) {
        if (value instanceof final String command) {
            return ClickEvent.suggestCommand(this.replacePlaceholders(command, replacements));
        }
        final String action = this.resolveString(value, "action");
        final String text = this.resolveString(value, "text");

        if ((action == null) || (action.isBlank()) || (text == null) || (text.isEmpty())) {
            throw new IllegalArgumentException("Invalid localization click event");
        }
        return this.parseClickEvent(action, this.replacePlaceholders(text, replacements));
    }

    @NotNull
    private ClickEvent parseClickEvent(@NotNull final String action, @NotNull final String value) {
        return switch (action.toUpperCase(Locale.ROOT)) {
            case "RUN_COMMAND" -> ClickEvent.runCommand(value);
            case "SUGGEST_COMMAND" -> ClickEvent.suggestCommand(value);
            case "OPEN_URL" -> ClickEvent.openUrl(value);
            case "COPY_TO_CLIPBOARD" -> ClickEvent.copyToClipboard(value);
            case "CHANGE_PAGE" -> ClickEvent.changePage(Integer.parseInt(value));
            default -> throw new IllegalArgumentException("Unsupported click action: " + action);
        };
    }

    @Nullable
    private Object resolveProperty(@NotNull final Object value, @NotNull final String key) {
        if (value instanceof final FileConfiguration configuration) {
            return configuration.get(key);
        }

        if (value instanceof final Map<?, ?> map) {
            return map.get(key);
        }
        throw new IllegalArgumentException("Unsupported localization value: " + value.getClass().getName());
    }

    @Nullable
    private String resolveString(@NotNull final Object value, @NotNull final String key) {
        final Object property = this.resolveProperty(value, key);

        return property instanceof final String text ? text : null;
    }

    @NotNull
    private String replacePlaceholders(@NotNull final String text, @NotNull final Map<String, String> replacements) {
        String result = text;

        for (final Map.Entry<String, String> replacement : replacements.entrySet()) {
            result = result.replace(this.placeholder(replacement.getKey()), replacement.getValue());
        }
        return result;
    }

    @NotNull
    private String placeholder(@NotNull final String key) {
        return key.startsWith("%") && key.endsWith("%") ? key : "%" + key + "%";
    }

}