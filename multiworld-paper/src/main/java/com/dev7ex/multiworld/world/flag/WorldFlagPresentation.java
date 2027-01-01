package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.api.MultiWorldApi;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.api.world.flag.operation.WorldFlagOperation;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.Objects;

/** Presentation stays outside flag definitions and storage. */
public final class WorldFlagPresentation {

    private final MultiWorldApi api;

    public WorldFlagPresentation(final MultiWorldApi api) {
        this.api = api;
    }

    public Component name(final Audience audience, final WorldFlag<?> flag) {
        return this.translate(audience, flag, "name", flag.getDisplayName());
    }

    public Component description(final Audience audience, final WorldFlag<?> flag) {
        return this.translate(audience, flag, "description", flag.getDescription());
    }

    private Component translate(final Audience audience, final WorldFlag<?> flag, final String field, final String fallback) {
        if (!flag.getKey().getNamespace().equals("multiworld")) return Component.text(fallback);
        final String path = "flags.multiworld." + flag.getKey().getKey() + "." + field;
        final var registry = this.api.getLocalizationRegistry();
        if (registry.resolveConfiguration(audience).contains(path) || registry.getDefaultConfiguration().contains(path)) {
            return this.api.getLocalizationManager().resolveComponents(audience, path).stream().findFirst().orElse(Component.text(fallback));
        }
        return Component.text(fallback);
    }

    public Component source(final Audience audience, final WorldFlagValue<?> value, final boolean invalid) {
        final WorldLocalizationEntry entry;
        if (invalid) {
            entry = WorldLocalizationEntry.FLAG_SOURCE_INVALID;
        } else if (!value.supported()) {
            entry = WorldLocalizationEntry.FLAG_SOURCE_UNSUPPORTED;
        } else {
            entry = switch (value.source()) {
                case OVERRIDE -> WorldLocalizationEntry.FLAG_SOURCE_OVERRIDE;
                case GROUP -> WorldLocalizationEntry.FLAG_SOURCE_GROUP;
                case PARENT_GROUP -> WorldLocalizationEntry.FLAG_SOURCE_PARENT_GROUP;
                case CONFIGURATION -> WorldLocalizationEntry.FLAG_SOURCE_CONFIGURATION;
                case WORLD -> WorldLocalizationEntry.FLAG_SOURCE_WORLD;
                case DEFAULT -> WorldLocalizationEntry.FLAG_SOURCE_DEFAULT;
            };
        }
        return this.api.getLocalizationManager().resolveComponent(audience, entry);
    }

    public Component value(final Audience audience, final Object value) {
        if (value instanceof final Boolean enabled) {
            return this.api.getLocalizationManager().resolveComponent(audience, enabled
                    ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_ENABLED
                    : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_DISABLED);
        }
        return Component.text(Objects.toString(value, "-"), NamedTextColor.AQUA);
    }

    public WorldLocalizationEntry profileStatus(final WorldFlagProfilePreview.Status status) {
        return switch (status) {
            case AVAILABLE -> WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_VALUE_VALID;
            case UNKNOWN -> WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_VALUE_UNKNOWN;
            case INVALID -> WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_VALUE_INVALID;
            case UNSUPPORTED -> WorldLocalizationEntry.FLAG_SOURCE_UNSUPPORTED;
        };
    }

    public static WorldLocalizationEntry failure(final WorldFlagOperation failure) {
        return switch (failure) {
            case WORLD_NOT_FOUND -> WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS;
            case FLAG_NOT_REGISTERED -> WorldLocalizationEntry.COMMAND_RESULT_FLAG_UNKNOWN;
            case GROUP_NOT_FOUND -> WorldLocalizationEntry.COMMAND_WORLD_GROUP_INFO_NOT_FOUND;
            case CANCELLED -> WorldLocalizationEntry.COMMAND_RESULT_FLAG_CANCELLED;
            case WORLD_BUSY -> WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY;
            case INVALID_VALUE -> WorldLocalizationEntry.COMMAND_RESULT_FLAG_INVALID;
            case UNSUPPORTED -> WorldLocalizationEntry.COMMAND_RESULT_FLAG_UNSUPPORTED;
            case STORAGE_FAILURE, APPLY_FAILURE -> WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED;
        };
    }

    public static String commandKey(final WorldFlag<?> flag) {
        return flag.getKey().getNamespace().equals("multiworld") ? flag.getKey().getKey() : flag.getKey().toString();
    }
}
