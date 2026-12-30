package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldEditor;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldSpawnLimitMenu extends AbstractWorldContextMenu {

    public DefaultWorldSpawnLimitMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 4);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        if (this.plugin.getScheduler().isRegionized()) {
            this.info(13, Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_FOLIA_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_FOLIA_LORE, Map.of());
            return;
        }
        this.snapshot(world -> Arrays.stream(SpawnCategory.values()).filter(category -> category != SpawnCategory.MISC)
                .map(category -> new Entry(category, world.getSpawnLimit(category), world.getTicksPerSpawns(category))).toList(), this::render);
    }

    private void render(final List<Entry> entries) {
        final MultiWorldPermission permission = MultiWorldPermission.GUI_WORLD_RUNTIME;
        for (int index = 0; index < Math.min(entries.size(), 18); index++) {
            final Entry entry = entries.get(index);
            final int slot = 9 + index;
            if (!this.allowed(permission)) return;
            super.setSlot(slot, new InventorySlot(this.item(Material.HOPPER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_LIMITS_ENTRY_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SPAWN_LIMITS_ENTRY_LORE, Map.of("%category%", Component.text(entry.category().name()),
                            "%value%", Component.text(entry.limit()), "%ticks%", Component.text(entry.ticks()))), event -> {
                final boolean ticks = event.getClick() == ClickType.RIGHT;
                if (!ticks && event.getClick() != ClickType.LEFT) return;
                this.later(() -> this.input(permission, String.valueOf(ticks ? entry.ticks() : entry.limit()),
                        DefaultWorldSpawnLimitMenu::validNumber, value -> this.change(permission, world -> {
                            final WorldEditor editor = WorldEditor.of(world);
                            if (ticks) editor.ticksPerSpawn(entry.category(), Integer.parseInt(value));
                            else editor.spawnLimit(entry.category(), Integer.parseInt(value));
                        })));
            }));
        }
    }

    private static boolean validNumber(final String value) {
        try { return Integer.parseInt(value) >= 0; }
        catch (final NumberFormatException exception) { return false; }
    }

    private record Entry(SpawnCategory category, int limit, long ticks) {}

}
