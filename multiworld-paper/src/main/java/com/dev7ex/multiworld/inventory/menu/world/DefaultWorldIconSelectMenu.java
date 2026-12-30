package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.WorldProperty;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldIconSelectMenu extends AbstractWorldContextMenu {
    private static final int PAGE_SIZE = 45;
    private String query = "";
    private int page = 1;

    public DefaultWorldIconSelectMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                     @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 6);
        this.onUpdate();
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        final List<Material> items = Arrays.stream(Material.values()).filter(material -> !material.isLegacy() && material.isItem() && !material.isAir())
                .filter(material -> material.name().contains(this.query.toUpperCase(Locale.ROOT)))
                .sorted(Comparator.comparing(Material::name)).toList();
        final int maximum = Math.max(1, (items.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.min(this.page, maximum);
        final int start = (this.page - 1) * PAGE_SIZE;
        for (int index = start; index < Math.min(start + PAGE_SIZE, items.size()); index++) {
            final Material material = items.get(index);
            this.action(index - start, material, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ICON_ITEM_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ICON_ITEM_LORE,
                    MultiWorldPermission.GUI_WORLD_APPEARANCE, this.value(material.name()),
                    () -> this.persist(MultiWorldPermission.GUI_WORLD_APPEARANCE, WorldProperty.ICON, material, this.context::setIcon));
        }
        this.navigation(this.page, maximum, next -> { this.page = next; this.onUpdate(); });
        this.action(53, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ICON_SEARCH_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_ICON_SEARCH_LORE,
                MultiWorldPermission.GUI_WORLD_APPEARANCE, this.value(this.query.isEmpty() ? "-" : this.query),
                () -> this.input(MultiWorldPermission.GUI_WORLD_APPEARANCE, this.query, input -> input.length() <= 64,
                        input -> { this.query = input; this.page = 1; this.onUpdate(); }));
    }
}
