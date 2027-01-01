package com.dev7ex.multiworld.world.flag;

import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRequest;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.logging.Level;

/**
 * Shared confirmation workflow for applying JSON flag profiles from commands and menus.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class WorldFlagProfileConfirmation {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private final WorldFlagProfilePreview preview;

    public WorldFlagProfileConfirmation(@NotNull final MultiWorldPlugin plugin) {
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
        this.preview = new WorldFlagProfilePreview(plugin);
    }

    public void request(@NotNull final CommandSender sender, @NotNull final WorldContext context,
                        @NotNull final WorldFlagProfile profile, @NotNull final MultiWorldPermission permission,
                        @NotNull final Runnable onSubmitted) {
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                if (!this.isCurrent(context, profile)) {
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
                    return;
                }
                final var entries = this.preview.read(profile);
                if (entries.isEmpty() || entries.stream().anyMatch(entry -> !entry.isAvailable())) {
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_INVALID,
                            Map.of("profile", profile.name()));
                    return;
                }
                final WorldFlags original = context.getFlags();
                this.respond(sender, () -> this.submit(sender, context, profile, original, permission, onSubmitted));
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(Level.WARNING, "World flag profile operation failed", exception);
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    private boolean isCurrent(final WorldContext context, final WorldFlagProfile profile) {
        return this.plugin.getWorldRegistry().find(context.getKey()).orElse(null) == context
                && this.plugin.getFlagManager().findProfile(profile.name()).filter(profile::equals).isPresent();
    }

    private boolean allowed(final CommandSender sender, final MultiWorldPermission permission) {
        if (!permission.isGrantedTo(sender)
                || !MultiWorldPermission.COMMAND_WORLD.isGrantedTo(sender)
                || !MultiWorldPermission.COMMAND_WORLD_CONFIRM.isGrantedTo(sender)) {
            return false;
        }
        if (permission == MultiWorldPermission.COMMAND_WORLD_FLAG_PROFILE_APPLY) {
            return MultiWorldPermission.COMMAND_WORLD_FLAG.isGrantedTo(sender)
                    && MultiWorldPermission.COMMAND_WORLD_FLAG_PROFILE.isGrantedTo(sender);
        }
        return permission != MultiWorldPermission.GUI_WORLD_FLAG_PROFILES
                || MultiWorldPermission.GUI_WORLD_FLAGS.isGrantedTo(sender);
    }

    private void submit(final CommandSender sender, final WorldContext context, final WorldFlagProfile profile,
                        final WorldFlags original, final MultiWorldPermission permission, final Runnable onSubmitted) {
        if (!this.allowed(sender, permission)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.MESSAGE_NO_PERMISSION);
            return;
        }
        final var key = this.plugin.createKey("flag-profile");
        final Map<String, String> placeholders = Map.of("%profile%", profile.name(), "%world_name%", context.getName());
        final WorldConfirmationRequest request = WorldConfirmationRequest.builder(sender)
                .key(key)
                .description(this.localizationManager.resolveComponent(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_PROFILE_CONFIRM, placeholders))
                .onConfirm(current -> {
                    if (!this.allowed(current, permission)) {
                        this.localizationManager.sendMessage(current, WorldLocalizationEntry.MESSAGE_NO_PERMISSION);
                        return;
                    }
                    this.plugin.getScheduler().runGlobal(() -> this.apply(current, context, profile, original, placeholders));
                })
                .onDeny(current -> this.localizationManager.sendMessage(current, WorldLocalizationEntry.COMMAND_RESULT_FLAG_CANCELLED))
                .build();

        try {
            if (!this.plugin.getConfirmationManager().submit(request)) {
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
                return;
            }
            this.plugin.getConfirmationRegistry().find(sender, key).filter(task -> task.getRequest() == request).ifPresent(task -> {
                sender.sendMessage(request.getDescription());
                final String confirm = "/world confirm " + task.getToken();
                final String deny = "/world deny " + task.getToken();
                Component message = Component.text(confirm, NamedTextColor.YELLOW).clickEvent(ClickEvent.runCommand(confirm));
                if (MultiWorldPermission.COMMAND_WORLD_DENY.isGrantedTo(sender)) {
                    message = message.append(Component.text("  |  ", NamedTextColor.DARK_GRAY))
                            .append(Component.text(deny, NamedTextColor.RED).clickEvent(ClickEvent.runCommand(deny)));
                }
                sender.sendMessage(message);
                onSubmitted.run();
            });
        } catch (final RuntimeException exception) {
            this.plugin.getLogger().log(Level.WARNING, "World flag profile operation failed", exception);
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
        }
    }

    private void apply(final CommandSender sender, final WorldContext context, final WorldFlagProfile profile,
                       final WorldFlags original, final Map<String, String> placeholders) {
        try {
            if (!this.isCurrent(context, profile) || !context.getFlags().equals(original)) {
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
                return;
            }
            this.plugin.getFlagManager().modify(context, profile.flags()).ifSuccessOrElse(
                    flags -> this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_FLAG_PROFILE_APPLIED, placeholders),
                    failure -> {
                        final WorldLocalizationEntry entry = switch (failure) {
                            case FLAG_NOT_REGISTERED, INVALID_VALUE, UNSUPPORTED -> WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_INVALID;
                            default -> WorldFlagPresentation.failure(failure);
                        };
                        this.localizationManager.sendMessage(sender, entry, placeholders);
                    });
        } catch (final RuntimeException exception) {
            this.plugin.getLogger().log(Level.WARNING, "World flag profile operation failed", exception);
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
        }
    }

    private void respond(final CommandSender sender, final Runnable response) {
        if (sender instanceof final Player player && !this.plugin.getScheduler().isEntityThread(player)) {
            this.plugin.getScheduler().runOnEntity(player, response);
        } else {
            response.run();
        }
    }
}
