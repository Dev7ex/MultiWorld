package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationManager;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRegistry;
import com.dev7ex.multiworld.api.confirmation.WorldConfirmationRequest;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldFactory;
import com.dev7ex.multiworld.api.world.WorldManager;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.List;

/**
 * @author Dev7ex
 * @since 20.05.2021
 */
@PaperCommandProperties(name = "delete", permission = "multiworld.command.world.delete")
public class DeleteCommand extends PaperCommand implements ArgumentTabCompleter {

    private final NamespacedKey confirmationKey = new NamespacedKey("multiworld", "world_delete");

    private final WorldConfirmationManager confirmationManager;
    private final WorldConfirmationRegistry confirmationRegistry;
    private final WorldFactory worldFactory;
    private final WorldManager worldManager;
    private final WorldRegistry worldRegistry;

    public DeleteCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);

        this.confirmationManager = plugin.getConfirmationManager();
        this.confirmationRegistry = plugin.getConfirmationRegistry();
        this.worldFactory = plugin.getWorldFactory();
        this.worldManager = plugin.getWorldManager();
        this.worldRegistry = plugin.getWorldRegistry();
    }

    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) {
            commandSender.sendMessage("Usage: /mw delete <world>");
            return;
        }
        final String worldName = arguments[1].asString();

        this.worldRegistry.find(worldName).ifPresentOrElse(world -> {
            final NamespacedKey worldKey = world.getKey();

            final WorldConfirmationRequest request = WorldConfirmationRequest.builder(commandSender)
                    .key(this.confirmationKey)
                    .description("Do you really want to delete world " + worldName + "?")
                    .timeout(Duration.ofSeconds(30))
                    .onConfirm(sender -> {
                        if (!sender.hasPermission("multiworld.command.world.delete")) {
                            sender.sendMessage("You do not have permission to delete worlds.");
                            return;
                        }
                        this.worldRegistry.find(worldKey).ifPresentOrElse(currentWorld -> {
                            if (currentWorld != world) {
                                sender.sendMessage("The world has changed.");
                                return;
                            }
                            this.worldFactory.delete(commandSender, currentWorld);
                        }, () -> sender.sendMessage("World not found."));
                    })
                    .onDeny(sender -> sender.sendMessage("World deletion cancelled."))
                    .onTimeout(sender -> sender.sendMessage("Confirmation expired."))
                    .build();

            if (!this.confirmationManager.submit(request)) {
                commandSender.sendMessage("A world deletion is already pending.");
                return;
            }
            this.confirmationRegistry.find(commandSender, this.confirmationKey)
                    .filter(task -> task.getRequest() == request)
                    .ifPresent(task -> {
                        commandSender.sendMessage(request.getDescription());
                        commandSender.sendMessage("Confirmation token: " + task.getToken());
                        commandSender.sendMessage("Use /mw confirm " + task.getToken() + " to confirm the deletion.");
                        commandSender.sendMessage("Use /mw deny " + task.getToken() + " to cancel the deletion.");
                    });
        }, () -> commandSender.sendMessage("World not found."));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) {
            return List.of();
        }
        return this.worldRegistry.getWorlds().stream()
                .map(WorldContext::getName)
                .toList();
    }

}