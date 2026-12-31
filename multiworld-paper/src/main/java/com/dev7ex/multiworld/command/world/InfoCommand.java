package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.world.WorldContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** @author Dev7ex @since 24.05.2021 */
@PaperCommandProperties(name = "info", permission = "multiworld.command.world.info")
public final class InfoCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;

    public InfoCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length == 1 && sender instanceof final Player player) {
            this.plugin.getWorldRegistry().find(player.getWorld()).ifPresentOrElse(context -> this.show(sender, context),
                    () -> sender.sendMessage(this.text(sender, WorldLocalizationEntry.COMMAND_WORLD_INFO_NOT_FOUND)));
            return;
        }
        if (arguments.length != 2) {
            sender.sendMessage(this.text(sender, WorldLocalizationEntry.COMMAND_WORLD_INFO_USAGE));
            return;
        }
        final String input = arguments[1].asString();
        this.plugin.getWorldRegistry().find(input).ifPresentOrElse(context -> this.show(sender, context),
                () -> sender.sendMessage(this.text(sender, WorldLocalizationEntry.COMMAND_WORLD_INFO_NOT_FOUND)));
    }

    private void show(final CommandSender sender, final WorldContext context) {
        this.plugin.getScheduler().runGlobal(() -> {
            final org.bukkit.World world = context.getWorld();
            final String players = world == null ? "-" : String.valueOf(world.getPlayers().size());
            final Runnable render = () -> this.render(sender, context, players);
            if (sender instanceof final Player player) this.plugin.getScheduler().runOnEntity(player, render);
            else render.run();
        });
    }

    private void render(final CommandSender sender, final WorldContext context, final String players) {
        final Map<String, Component> values = new LinkedHashMap<>();
        values.put("%world_colored_display_name%", context.getColoredDisplayName());
        values.put("%world_name%", Component.text(context.getName()));
        values.put("%world_player_count%", Component.text(players));
        values.put("%world_key%", Component.text(context.getKey().asString()));
        values.put("%world_status%", this.text(sender, context.isLoaded() ? WorldLocalizationEntry.COMMAND_WORLD_LIST_STATUS_LOADED
                : WorldLocalizationEntry.COMMAND_WORLD_LIST_STATUS_UNLOADED));
        values.put("%world_environment%", Component.text(context.getEnvironment().getDisplayName(), context.getEnvironment().getColor()));
        values.put("%description%", Component.text(context.getDescription().isBlank() ? "-" : context.getDescription()));
        values.put("%whitelist%", this.text(sender, context.getAccessPolicy().whitelistEnabled()
                ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_ENABLED : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_DISABLED));
        values.put("%blacklist%", this.text(sender, context.getAccessPolicy().blacklistEnabled()
                ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_ENABLED : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_DISABLED));
        values.put("%world_type%", Component.text(context.getType().name()));
        values.put("%seed%", Component.text(context.getSeed()));
        values.put("%generator%", Component.text(context.getGeneratorName() == null || context.getGeneratorName().isBlank() ? "-" : context.getGeneratorName()));
        values.put("%creator_name%", Component.text(context.getCreatorName()));
        values.put("%registration_timestamp%", Component.text(this.plugin.getLocalizationManager().resolveDateTimeFormatter(sender)
                .format(Instant.ofEpochMilli(context.getRegistrationTimestamp()).atZone(ZoneId.systemDefault()))));
        values.put("%group%", this.plugin.getGroupRegistry().find(context.getGroupId())
                .map(group -> group.getColoredDisplayName().clickEvent(ClickEvent.runCommand("/world group info " + group.getId())))
                .orElse(Component.text("-")));
        values.put("%world_color%", Component.text(context.getColor().asHexString()));
        values.put("%world_icon%", Component.text(context.getIcon().name()));
        final List<Component> links = context.getLinks().destinations().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .<Component>map(entry -> Component.text(entry.getKey().name() + ": ").append(this.plugin.getWorldRegistry().find(entry.getValue())
                        .map(target -> target.getColoredDisplayName().clickEvent(ClickEvent.runCommand("/world info " + target.getName())))
                        .orElse(Component.text(entry.getValue().asString())))).toList();
        values.put("%links%", links.isEmpty() ? this.text(sender, WorldLocalizationEntry.COMMAND_WORLD_INFO_NONE)
                : Component.join(JoinConfiguration.separator(Component.text(", ")), links));

        final var localization = this.plugin.getLocalizationManager();
        sender.sendMessage(localization.createHeader(sender, this.plugin.getConfiguration().getPrefix()));
        for (Component line : localization.resolveComponents(sender, WorldLocalizationEntry.COMMAND_WORLD_INFO_MESSAGE)) {
            for (final var value : values.entrySet()) {
                line = line.replaceText(builder -> builder.matchLiteral(value.getKey()).replacement(value.getValue()));
            }
            sender.sendMessage(line);
        }
        sender.sendMessage(localization.createFooter(sender, this.plugin.getConfiguration().getPrefix()));
    }

    private Component text(final CommandSender sender, final WorldLocalizationEntry entry) {
        return this.plugin.getLocalizationManager().resolveComponent(sender, entry);
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) return List.of();
        final String input = arguments[1].asString().toLowerCase(Locale.ROOT);
        return this.plugin.getWorldRegistry().getWorlds().stream().map(WorldContext::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}
