package com.dev7ex.multiworld.command.world.flag.profile;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.WorldUserRegistry;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import com.dev7ex.multiworld.inventory.menu.world.flag.DefaultWorldFlagProfileMenu;
import com.dev7ex.multiworld.inventory.menu.world.flag.DefaultWorldFlagSelectMenu;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
@PaperCommandProperties(name = "gui", permission = "multiworld.command.world.flag.profile.gui")
public class GuiCommand extends PaperCommand implements ArgumentTabCompleter {

    private final WorldRegistry worldRegistry;
    private final WorldUserRegistry userRegistry;
    private final WorldScheduler scheduler;
    private final WorldLocalizationManager localizationManager;

    public GuiCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.worldRegistry = plugin.getWorldRegistry();
        this.userRegistry = plugin.getUserRegistry();
        this.scheduler = plugin.getScheduler();
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (!(commandSender instanceof final Player player)) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.MESSAGE_NO_CONSOLE_COMMAND, Map.of("command_name", "/world flag profile gui"));
            return;
        }
        if (arguments.length != 4) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.COMMAND_WORLD_FLAG_PROFILE_GUI_USAGE);
            return;
        }
        final WorldContext context = this.worldRegistry.find(arguments[3].asString()).orElse(null);
        if (context == null) {
            this.localizationManager.sendMessage(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("world_name", arguments[3].asString()));
            return;
        }
        this.scheduler.runOnEntity(player, () -> {
            if (!MultiWorldPermission.COMMAND_WORLD_FLAG_PROFILE_GUI.isGrantedTo(player)
                    || !MultiWorldPermission.GUI_WORLD_FLAGS.isGrantedTo(player) || !MultiWorldPermission.GUI_WORLD_FLAG_PROFILES.isGrantedTo(player)) {
                this.localizationManager.sendMessage(player, WorldLocalizationEntry.MESSAGE_NO_PERMISSION);
                return;
            }
            if (this.worldRegistry.find(context.getKey()).orElse(null) != context) {
                this.localizationManager.sendMessage(player, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS, Map.of("world_name", context.getName()));
                return;
            }
            final WorldUser user = this.userRegistry.find(player.getUniqueId())
                    .filter(WorldUser.class::isInstance).map(WorldUser.class::cast).orElse(null);
            if (user == null || user.getEntity() == null) {
                this.localizationManager.sendMessage(player, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
                return;
            }
            final DefaultWorldFlagSelectMenu flagMenu = new DefaultWorldFlagSelectMenu(user, this.localizationManager.resolveComponent(player,
                    WorldLocalizationEntry.INVENTORY_WORLD_FLAG_TITLE).replaceText(builder -> builder.matchLiteral("%world_name%")
                    .replacement(context.getName())), null, context);
                user.openInventory(new DefaultWorldFlagProfileMenu(user, this.localizationManager.resolveComponent(player,
                        WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_TITLE).replaceText(builder -> builder.matchLiteral("%world_name%")
                        .replacement(context.getName())), flagMenu, context));
        });
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        return arguments.length == 4 && commandSender instanceof Player
                ? this.worldRegistry.getWorlds().stream().map(WorldContext::getName)
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[3].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList() : List.of();
    }

}
