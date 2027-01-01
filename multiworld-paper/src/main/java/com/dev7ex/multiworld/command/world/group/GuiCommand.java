package com.dev7ex.multiworld.command.world.group;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.inventory.menu.world.group.main.DefaultWorldGroupMainMenu;
import com.dev7ex.multiworld.api.user.WorldUser;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 27.12.2026
 */
@PaperCommandProperties(name = "gui", permission = "multiworld.command.world.group.gui")
public class GuiCommand extends PaperCommand implements EmptyTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;

    public GuiCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (!(commandSender instanceof final Player player)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender,
                            WorldLocalizationEntry.MESSAGE_NO_CONSOLE_COMMAND)
                    .replaceText(builder -> builder.matchLiteral("%command_name%")
                            .replacement("/world group gui")));
            return;
        }

        if (arguments.length != 2) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender,
                    WorldLocalizationEntry.COMMAND_WORLD_GROUP_GUI_USAGE));
            return;
        }

        this.plugin.getScheduler().runOnEntity(player, () -> {
            final WorldUser user = this.plugin.getUserRegistry().find(player.getUniqueId())
                    .filter(WorldUser.class::isInstance).map(WorldUser.class::cast).orElse(null);
            if (user == null) return;
            final DefaultWorldGroupMainMenu menu = new DefaultWorldGroupMainMenu(
                    user,
                    this.localizationManager.resolveComponent(player,
                            WorldLocalizationEntry.INVENTORY_WORLD_GROUP_MAIN_TITLE),
                    1, null, null
            );

            user.openInventory(menu);
        });
    }

}