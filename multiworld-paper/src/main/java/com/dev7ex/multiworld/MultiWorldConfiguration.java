package com.dev7ex.multiworld;

import com.dev7ex.multicommon.api.configuration.ConfigurationHolder;
import com.dev7ex.multicommon.api.configuration.ConfigurationProperties;
import com.dev7ex.multicommon.api.configuration.JsonConfiguration;
import com.dev7ex.multicommon.api.plugin.configuration.DefaultPluginConfiguration;
import com.dev7ex.multicommon.api.text.TextFormatter;
import com.dev7ex.multiworld.api.MultiWorldApiConfiguration;
import com.dev7ex.multiworld.api.world.flag.WorldFlags;
import com.dev7ex.multiworld.world.flag.WorldFlagJsonCodec;
import lombok.AccessLevel;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * @author Dev7ex
 * @since 20.12.2022
 */
@Getter(AccessLevel.PUBLIC)
@ConfigurationProperties(fileName = "config.json", provider = JsonConfiguration.class)
public class MultiWorldConfiguration extends DefaultPluginConfiguration implements MultiWorldApiConfiguration {

    private volatile WorldFlags flagDefaults = WorldFlags.EMPTY;

    public MultiWorldConfiguration(@NotNull final ConfigurationHolder configurationHolder) {
        super(configurationHolder);
    }

    @Override
    public void loadFile() {
        super.loadFile();

        final WorldFlags defaults = WorldFlagJsonCodec.read(super.getFileConfiguration().get("world.flags.defaults"));
        WorldFlagJsonCodec.validateBuiltins(defaults);
        this.flagDefaults = defaults;
    }

    @NotNull
    @Override
    public Component getPrefix() {
        return TextFormatter.parse(super.getFileConfiguration().getString("prefix"));
    }

}
