package com.dev7ex.multiworld.example;

import com.dev7ex.multiworld.api.MultiWorldApi;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Demonstrates the registration of a custom world generator
 * through the public MultiWorld API.
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@RequiredArgsConstructor
public final class ExamplePlugin {

    @NonNull
    private final Plugin plugin;

    private MultiWorldApi multiWorldApi;

    public void onEnable() {
        this.multiWorldApi = Bukkit.getServicesManager().load(MultiWorldApi.class);

        if (this.multiWorldApi == null) {
            throw new IllegalStateException("MultiWorldAPI is not available");
        }

        this.multiWorldApi.getGeneratorRegistry()
                .register(new ExampleWorldGeneratorProvider(this.plugin));
    }

    public void onDisable() {
        if (this.multiWorldApi == null) {
            return;
        }

        this.multiWorldApi.getGeneratorRegistry()
                .unregisterByOwner(this.plugin.getName());
    }

}