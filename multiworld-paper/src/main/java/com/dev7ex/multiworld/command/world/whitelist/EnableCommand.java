package com.dev7ex.multiworld.command.world.whitelist;

import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.command.world.access.AbstractWorldAccessCommand;
import org.jetbrains.annotations.NotNull;

/** @author Dev7ex */
@PaperCommandProperties(name = "enable", permission = "multiworld.command.world.whitelist.enable")
public class EnableCommand extends AbstractWorldAccessCommand {

    public EnableCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin, true, Action.ENABLE, WorldLocalizationEntry.COMMAND_WORLD_WHITELIST_ENABLE_USAGE);
    }
}
