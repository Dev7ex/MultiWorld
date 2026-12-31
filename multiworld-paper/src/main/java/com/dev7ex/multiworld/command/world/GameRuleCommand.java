package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multicommon.api.util.Booleans;
import com.dev7ex.multicommon.api.util.Numbers;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.localization.WorldLocalizationRegistry;
import com.dev7ex.multiworld.api.scheduler.WorldScheduler;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Represents a command for modifying game rules of registered worlds.
 *
 * <p>Provides game rule validation, type-safe value conversion
 * and context-sensitive argument completion.</p>
 *
 * @author Dev7ex
 * @since 29.03.2024
 */
@PaperCommandProperties(name = "gamerule", permission = "multiworld.command.world.gamerule")
public class GameRuleCommand extends PaperCommand implements ArgumentTabCompleter {
    
    private final WorldLocalizationManager localizationManager;
    private final WorldRegistry worldRegistry;
    private final WorldScheduler scheduler;

    public GameRuleCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.localizationManager = plugin.getLocalizationManager();
        this.worldRegistry = plugin.getWorldRegistry();
        this.scheduler = plugin.getScheduler();
    }

    /**
     * Executes the command and modifies the specified game rule
     * of the selected world.
     *
     * @param commandSender the sender executing the command
     * @param arguments     the provided command arguments
     */
    @Override
    public void execute(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 4) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GAMERULE_USAGE));
            return;
        }

        final String worldName = this.resolveWorldName(commandSender, arguments[1].asString());
        final String gameRuleName = arguments[2].asString();
        final String value = arguments[3].asString();

        final WorldContext worldContext = this.worldRegistry.find(worldName).orElse(null);

        if (worldContext == null) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_EXISTS)
                    .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(worldName)));
            return;
        }
        final World world = worldContext.getWorld();

        if (!worldContext.isLoaded() || world == null) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_LOADED)
                    .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(worldName)));
            return;
        }

        final GameRule<?> gameRule = GameRule.getByName(gameRuleName);

        if (gameRule == null) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_GAMERULE_NOT_EXISTS)
                    .replaceText(builder -> builder.matchLiteral("%gamerule%").replacement(gameRuleName)));
            return;
        }

        final Object parsedValue = this.parseValue(gameRule, value);

        if (parsedValue == null) {
            commandSender.sendMessage(this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_GAMERULE_INVALID_VALUE)
                    .replaceText(builder -> builder.matchLiteral("%gamerule%").replacement(gameRule.getName()))
                    .replaceText(builder -> builder.matchLiteral("%value%").replacement(value)));
            return;
        }

        final Component successMessage = this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.COMMAND_WORLD_GAMERULE_SUCCESSFULLY_SET)
                .replaceText(builder -> builder.matchLiteral("%gamerule%").replacement(gameRule.getName()))
                .replaceText(builder -> builder.matchLiteral("%value%").replacement(value));
        final Component invalidValueMessage = this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_GAMERULE_INVALID_VALUE)
                .replaceText(builder -> builder.matchLiteral("%gamerule%").replacement(gameRule.getName()))
                .replaceText(builder -> builder.matchLiteral("%value%").replacement(value));
        final Component notLoadedMessage = this.localizationManager.resolveComponent(commandSender, WorldLocalizationEntry.MESSAGE_WORLD_NOT_LOADED)
                .replaceText(builder -> builder.matchLiteral("%world_name%").replacement(worldName));

        this.scheduler.runGlobal(() -> {
            final World currentWorld = worldContext.isLoaded() ? worldContext.getWorld() : null;

            if (currentWorld == null) {
                this.reply(commandSender, notLoadedMessage);
                return;
            }
            this.reply(commandSender, this.setGameRule(currentWorld, gameRule, parsedValue) ? successMessage : invalidValueMessage);
        });
    }

    /**
     * Returns context-sensitive completions for world names,
     * game rule names and game rule values.
     *
     * @param commandSender the sender requesting completions
     * @param arguments     the current command arguments
     * @return the available argument completions
     */
    @Override
    public @NotNull List<String> onTabComplete(@NotNull final CommandSender commandSender, @NotNull final PaperCommandArgument[] arguments) {
        return switch (arguments.length) {
            case 2 -> this.worldRegistry.getLoadedWorlds()
                    .stream()
                    .map(WorldContext::getName)
                    .toList();

            case 3 -> Arrays.stream(GameRule.values())
                    .map(GameRule::getName)
                    .toList();

            case 4 -> this.getGameRuleValues(
                    this.resolveWorldName(commandSender, arguments[1].asString()),
                    arguments[2].asString());

            default -> List.of();
        };
    }

    /**
     * Resolves the specified world name by replacing the creator
     * placeholder with the name of the command sender.
     *
     * @param commandSender the sender executing the command
     * @param worldName     the original world name
     * @return the resolved world name
     */
    private @NotNull String resolveWorldName(@NotNull final CommandSender commandSender, @NotNull final String worldName) {
        return worldName.equalsIgnoreCase("%creator_name%")
                ? commandSender.getName()
                : worldName;
    }

    private @Nullable Object parseValue(@NotNull final GameRule<?> gameRule, @NotNull final String value) {
        final Class<?> type = gameRule.getType();

        if (type == Integer.class && Numbers.isInteger(value)) {
            return Integer.parseInt(value);
        }
        if (type == Boolean.class && Booleans.isBoolean(value)) {
            return Boolean.parseBoolean(value);
        }
        return null;
    }

    private <T> boolean setGameRule(@NotNull final World world, @NotNull final GameRule<T> gameRule, @NotNull final Object parsedValue) {
        try {
            return world.setGameRule(gameRule, gameRule.getType().cast(parsedValue));
        } catch (final IllegalArgumentException exception) {
            return false;
        }
    }

    private void reply(@NotNull final CommandSender commandSender, @NotNull final Component message) {
        if (commandSender instanceof Player player && !this.scheduler.isEntityThread(player)) {
            this.scheduler.runOnEntity(player, () -> player.sendMessage(message));
            return;
        }
        commandSender.sendMessage(message);
    }

    /**
     * Returns the available value completions for the specified
     * game rule within the selected world.
     *
     * <p>Boolean game rules provide both possible values, whereas
     * integer game rules provide their current world-specific value.</p>
     *
     * @param worldName    the name of the selected world
     * @param gameRuleName the name of the selected game rule
     * @return the available game rule value completions
     */
    private @NotNull List<String> getGameRuleValues(@NotNull final String worldName, @NotNull final String gameRuleName) {
        final WorldContext worldContext = this.worldRegistry.find(worldName).orElse(null);

        if (worldContext == null || !worldContext.isLoaded()) {
            return List.of();
        }

        final World world = worldContext.getWorld();
        final GameRule<?> gameRule = GameRule.getByName(gameRuleName);

        if (world == null || gameRule == null) {
            return List.of();
        }

        if (gameRule.getType() == Boolean.class) {
            return List.of("true", "false");
        }

        // Do not access world-specific rules from a tab-completion thread.
        return List.of("0", "1");
    }

}
