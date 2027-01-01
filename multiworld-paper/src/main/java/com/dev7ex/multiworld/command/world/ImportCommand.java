package com.dev7ex.multiworld.command.world;

import com.dev7ex.multicommon.api.command.PaperCommand;
import com.dev7ex.multicommon.api.command.PaperCommandArgument;
import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multicommon.api.command.completer.ArgumentTabCompleter;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import com.dev7ex.multiworld.api.world.WorldType;
import com.dev7ex.multiworld.world.WorldTransferService;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

@PaperCommandProperties(name = "import", permission = "multiworld.command.world.import")
public class ImportCommand extends PaperCommand implements ArgumentTabCompleter {

    private final MultiWorldPlugin plugin;
    private final WorldLocalizationManager localizationManager;
    private final WorldTransferService transfers;

    public ImportCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin);
        this.plugin = plugin;
        this.localizationManager = plugin.getLocalizationManager();
        this.transfers = new WorldTransferService(plugin);
    }

    @Override
    public void execute(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length < 3 || (arguments.length - 3) % 2 != 0) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_IMPORT_USAGE);
            return;
        }
        try {
            final WorldEnvironment environment = WorldEnvironment.valueOf(arguments[2].asString().toUpperCase(Locale.ROOT));
            Long seed = null;
            WorldType type = WorldType.NORMAL;
            final java.util.Set<String> used = new java.util.HashSet<>();
            for (int index = 3; index < arguments.length; index += 2) {
                final String option = arguments[index].asString().toLowerCase(Locale.ROOT);
                final String value = arguments[index + 1].asString();
                if (!used.add(option)) throw new IllegalArgumentException("Duplicate option");
                switch (option) {
                    case "--seed" -> seed = Long.parseLong(value);
                    case "--world-type" -> type = WorldType.valueOf(value.toUpperCase(Locale.ROOT));
                    default -> throw new IllegalArgumentException("Unknown option");
                }
            }
            this.transfers.importWorld(sender, arguments[1].asString(), environment, seed, type);
        } catch (final IllegalArgumentException exception) {
            this.localizationManager.sendMessage(sender, WorldLocalizationEntry.COMMAND_WORLD_IMPORT_USAGE);
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull final CommandSender sender, @NotNull final PaperCommandArgument[] arguments) {
        if (arguments.length == 2) {
            final java.io.File[] folders = org.bukkit.Bukkit.getWorldContainer().listFiles(file ->
                    file.isDirectory() && !java.nio.file.Files.isSymbolicLink(file.toPath())
                            && new java.io.File(file, "level.dat").isFile());
            if (folders == null) return List.of();
            return java.util.Arrays.stream(folders).map(java.io.File::getName)
                    .filter(name -> this.plugin.getWorldRegistry().find(name).isEmpty())
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[1].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        if (arguments.length == 3) return WorldEnvironment.names().stream()
                .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[2].asString()))
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        if (arguments.length >= 4 && arguments.length % 2 == 0) {
            final java.util.Set<String> used = new java.util.HashSet<>();
            for (int i = 3; i < arguments.length - 1; i += 2) used.add(arguments[i].asString());
            return List.of("--seed", "--world-type").stream().filter(option -> !used.contains(option))
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[arguments.length - 1].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        if (arguments.length >= 5 && arguments[arguments.length - 2].asString().equalsIgnoreCase("--world-type")) {
            return java.util.Arrays.stream(WorldType.values()).map(Enum::name)
                    .filter(suggestion -> StringUtil.startsWithIgnoreCase(suggestion, arguments[arguments.length - 1].asString()))
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
        return List.of();
    }
}
