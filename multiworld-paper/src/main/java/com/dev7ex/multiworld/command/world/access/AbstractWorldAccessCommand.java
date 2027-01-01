package com.dev7ex.multiworld.command.world.access;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.user.offline.WorldOfflineUser;
import com.dev7ex.multiworld.api.world.WorldAccessPolicy;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Executes the same policy operations for both access lists. */
public abstract class AbstractWorldAccessCommand extends PaperCommand implements ArgumentTabCompleter {

    public enum Action { ADD, REMOVE, ENABLE, DISABLE, LIST }

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private final boolean whitelist;
    private final Action action;
    private final WorldLocalizationEntry usage;

    protected AbstractWorldAccessCommand(final MultiWorldPlugin plugin, final boolean whitelist,
                                         final Action action, final WorldLocalizationEntry usage) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
        this.whitelist = whitelist;
        this.action = action;
        this.usage = usage;
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        final boolean member = this.action == Action.ADD || this.action == Action.REMOVE;
        if (arguments.length != (member ? 4 : 3)) {
            this.localizationManager.sendMessage(sender, this.usage);
            return;
        }

        final String worldName = arguments[1].asString();
        final String input = member ? arguments[3].asString() : "";
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                this.apply(sender, worldName, input);
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(Level.WARNING, "World command operation failed", exception);
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
            }
        });
    }

    private void apply(final CommandSender sender, final String worldName, final String input) {
        final WorldContext context = this.plugin.getWorldRegistry().find(worldName).orElse(null);
        if (context == null) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("world_name", worldName));
            return;
        }
        final WorldAccessPolicy previous = context.getAccessPolicy();
        if (this.action == Action.LIST) {
            this.respond(sender, () -> this.show(sender, context, previous));
            return;
        }
        if (this.plugin.getBackupRegistry().isLocked(context)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_BUSY);
            return;
        }
        if (this.action == Action.ENABLE && this.plugin.getWorldRegistry().findDefaultWorld()
                .map(world -> world.getKey().equals(context.getKey())).orElse(true)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_WORLD_PROTECTED);
            return;
        }

        final WorldAccessPolicy updated;
        final WorldLocalizationEntry status;
        if (this.action == Action.ENABLE || this.action == Action.DISABLE) {
            final boolean enabled = this.action == Action.ENABLE;
            updated = previous.withEnabled(this.whitelist, enabled);
            status = enabled ? WorldLocalizationEntry.COMMAND_RESULT_ACCESS_ENABLED : WorldLocalizationEntry.COMMAND_RESULT_ACCESS_DISABLED;
        } else {
            final UUID id = this.resolveUser(input);
            if (id == null) {
                this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_ACCESS_USER_NOT_FOUND, Map.of("input", input));
                return;
            }
            final boolean add = this.action == Action.ADD;
            updated = previous.withMember(this.whitelist, id, add);
            status = add ? WorldLocalizationEntry.COMMAND_RESULT_ACCESS_ADDED : WorldLocalizationEntry.COMMAND_RESULT_ACCESS_REMOVED;
        }
        if (previous.equals(updated)) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_ACCESS_UNCHANGED);
            return;
        }
        this.plugin.getWorldRepository().update(context, WorldProperty.ACCESS_POLICY, updated);
        context.setAccessPolicy(updated);

        this.respond(sender, () -> {
            final Component message = this.localizationManager.resolveComponent(sender, WorldLocalizationEntry.COMMAND_RESULT_ACCESS_CHANGED,
                Map.of("list", this.listName(), "world_name", context.getName()))
                .replaceText(builder -> builder.matchLiteral("%status%").replacement(this.localizationManager.resolveComponent(sender, status, Map.of("input", input))));
            sender.sendMessage(message);
        });
    }

    private void respond(final CommandSender sender, final Runnable response) {
        if (sender instanceof final org.bukkit.entity.Player player && !this.plugin.getScheduler().isEntityThread(player)) {
            this.plugin.getScheduler().runOnEntity(player, response);
        } else {
            response.run();
        }
    }

    private UUID resolveUser(final String input) {
        try {
            final UUID id = UUID.fromString(input);
            if (id.toString().equalsIgnoreCase(input)) return id;
        } catch (final IllegalArgumentException ignored) {
            // Resolve the registered offline user instead.
        }
        return this.plugin.getUserRegistry().find(input).map(WorldOfflineUser::getUniqueId).orElse(null);
    }

    private void show(final CommandSender sender, final WorldContext context, final WorldAccessPolicy policy) {
        final Component status = this.localizationManager.resolveComponent(sender, policy.enabled(this.whitelist)
                ? WorldLocalizationEntry.COMMAND_RESULT_ACCESS_ENABLED : WorldLocalizationEntry.COMMAND_RESULT_ACCESS_DISABLED, Map.of());
        Component message = this.localizationManager.resolveComponent(sender, WorldLocalizationEntry.COMMAND_RESULT_ACCESS_HEADER,
                Map.of("list", this.listName(), "world_name", context.getName(), "count", String.valueOf(policy.members(this.whitelist).size())))
                .replaceText(builder -> builder.matchLiteral("%status%").replacement(status));
        for (final UUID id : policy.members(this.whitelist).stream().sorted().toList()) {
            final String name = this.plugin.getUserRegistry().find(id).map(WorldOfflineUser::getName).orElse(id.toString());
            message = message.append(Component.newline()).append(Component.text("» ", NamedTextColor.DARK_GRAY))
                    .append(Component.text(name, NamedTextColor.AQUA).hoverEvent(Component.text(id.toString())));
        }
        sender.sendMessage(message);
    }

    private String listName() {
        return this.whitelist ? "Whitelist" : "Blacklist";
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 4 || (this.action != Action.ADD && this.action != Action.REMOVE)) return List.of();
        final WorldContext context = this.plugin.getWorldRegistry().find(arguments[1].asString()).orElse(null);
        if (context == null) return List.of();
        final var members = context.getAccessPolicy().members(this.whitelist);
        final List<String> names = this.action == Action.REMOVE
                ? members.stream().map(id -> this.plugin.getUserRegistry().find(id).map(WorldOfflineUser::getName).orElse(id.toString())).toList()
                : this.plugin.getUserRegistry().getUsers().stream().filter(user -> !members.contains(user.getUniqueId())).map(WorldOfflineUser::getName).toList();
        return names.stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[3].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
