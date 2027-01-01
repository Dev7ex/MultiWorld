package com.dev7ex.multiworld.command.world.version;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.EmptyTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

@PaperCommandProperties(name = "report", permission = "multiworld.command.world.version.report")
public class ReportCommand extends PaperCommand implements EmptyTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;

    public ReportCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length != 2) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_VERSION_REPORT_USAGE);
            return;
        }
        this.plugin.getScheduler().runGlobal(() -> {
            final String content = String.join("\n",
                    "MultiWorld diagnostic report", "Created: " + Instant.now(),
                    "Plugin: " + this.plugin.getPluginMeta().getVersion(),
                    "Server: " + Bukkit.getName(), "Minecraft: " + Bukkit.getMinecraftVersion(),
                    "Java: " + System.getProperty("java.version"), "Regionized: " + this.plugin.getScheduler().isRegionized(),
                    "Registered worlds: " + this.plugin.getWorldRegistry().getWorlds().size(),
                    "Loaded worlds: " + this.plugin.getWorldRegistry().getLoadedWorlds().size(),
                    "Registered groups: " + this.plugin.getGroupRegistry().size(), "");
            final var directory = this.plugin.getDataFolder().toPath().resolve("reports");
            this.plugin.getScheduler().runAsync(() -> {
                try {
                    Files.createDirectories(directory);
                    final String file = "multiworld-report-" + System.currentTimeMillis() + "-" + UUID.randomUUID() + ".txt";
                    Files.writeString(directory.resolve(file), content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_REPORT_CREATED, Map.of("input", "reports/" + file));
                } catch (final IOException | RuntimeException exception) {
                    this.plugin.getLogger().log(Level.WARNING, "World command operation failed", exception);
                    this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_RESULT_OPERATION_FAILED);
                }
            });
        });
    }
}
