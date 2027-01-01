package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.inventory.menu.world.main.DefaultWorldGuestMainMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.user.WorldUserRegistry;
import com.dev7ex.multiworld.inventory.menu.world.main.DefaultWorldAdminMainMenu;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 22.11.2026
 */
@PaperCommandProperties(name = "gui", permission = "multiworld.command.world.gui")
public class GuiCommand extends PaperCommand implements EmptyTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private final WorldUserRegistry userRegistry;

    public GuiCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
        this.userRegistry = plugin.getUserRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (!(commandSender instanceof final Player player)) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_NO_CONSOLE_COMMAND)
                    .replaceText(builder -> builder.match("%command_name%").replacement("/world " + super.getName())));
            return;
        }

        if (arguments.length != 1) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GUI_USAGE));
            return;
        }

        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (!player.isOnline() || !MultiWorldPermission.COMMAND_WORLD_GUI.isGrantedTo(player)) return;
            this.userRegistry.find(player.getUniqueId()).ifPresentOrElse(user -> {
                final WorldInventoryMenu menu;
                if (MultiWorldPermission.GUI_WORLD_ADMIN.isGrantedTo(player)) {
                    menu = new DefaultWorldAdminMainMenu(player, this.localizationManager.resolveComponent(
                            player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_TITLE), 1);
                } else {
                    menu = new DefaultWorldGuestMainMenu(player, this.localizationManager.resolveComponent(
                            player, WorldLocalizationEntry.INVENTORY_WORLD_MAIN_GUEST_TITLE), 1);
                }
                ((WorldUser) user).openInventory(menu);
            }, () -> player.sendMessage(this.localizationManager.resolveComponent(player,
                    WorldLocalizationEntry.MESSAGE_NO_PLAYER_FOUND)
                    .replaceText(builder -> builder.matchLiteral("%player_name%").replacement(player.getName()))));
        });
    }

}
