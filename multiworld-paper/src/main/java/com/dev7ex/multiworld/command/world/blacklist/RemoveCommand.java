package com.dev7ex.multiworld.command.world.blacklist;

import com.dev7ex.multicommon.api.command.PaperCommandProperties;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.command.world.access.AbstractWorldAccessCommand;
import org.jetbrains.annotations.NotNull;

/** @author Dev7ex */
@PaperCommandProperties(name = "remove", permission = "multiworld.command.world.blacklist.remove")
public class RemoveCommand extends AbstractWorldAccessCommand {

    public RemoveCommand(@NotNull final MultiWorldPlugin plugin) {
        super(plugin, false, Action.REMOVE, WorldLocalizationEntry.COMMAND_WORLD_BLACKLIST_REMOVE_USAGE);
    }
}
