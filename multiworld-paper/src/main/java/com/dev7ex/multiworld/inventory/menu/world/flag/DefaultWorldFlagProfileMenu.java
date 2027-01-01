package com.dev7ex.multiworld.inventory.menu.world.flag;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.flag.WorldFlagProfileMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.util.PaginationUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import com.dev7ex.multiworld.inventory.menu.world.AbstractWorldContextMenu;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Paginated selection of administrator-defined JSON flag profiles.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class DefaultWorldFlagProfileMenu extends AbstractWorldContextMenu implements WorldFlagProfileMenu {

    private static final int PAGE_SIZE = 36;
    private static final MultiWorldPermission PERMISSION = MultiWorldPermission.GUI_WORLD_FLAG_PROFILES;

    private int page = 1;
    private String search = "";

    public DefaultWorldFlagProfileMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                       @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 6);
        this.clear(false);
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        if (!this.allowed(PERMISSION)) return;

        final List<WorldFlagProfile> profiles = this.plugin.getFlagManager().getProfileNames().stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).contains(this.search.toLowerCase(Locale.ROOT)))
                .flatMap(name -> this.plugin.getFlagManager().findProfile(name).stream())
                .toList();
        final int maximum = Math.max(1, PaginationUtil.getPageCount(profiles, PAGE_SIZE));
        this.page = Math.min(this.page, maximum);
        final var visibleEntries = PaginationUtil.splitPage(profiles, PAGE_SIZE, this.page);

        for (int slot = 0; slot < visibleEntries.size(); slot++) {
            final WorldFlagProfile profile = visibleEntries.get(slot);
            this.action(slot, Material.WRITTEN_BOOK, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_ITEM_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_ITEM_LORE, PERMISSION,
                    Map.of("%profile%", Component.text(profile.name()), "%count%", Component.text(profile.flags().values().size())),
                    () -> this.open(() -> new DefaultWorldFlagProfileInfoMenu(this.viewer,
                            this.title(WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_INFO_TITLE)
                                    .replaceText(builder -> builder.matchLiteral("%profile%").replacement(profile.name())),
                            this, this.context, profile)));
        }

        if (profiles.isEmpty()) {
            this.info(22, Material.MAP, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_EMPTY_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_EMPTY_LORE, Map.of());
        }
        this.fillSeparator(4);
        this.navigation(this.page, maximum, next -> {
            this.page = next;
            this.clickSound();
            this.onUpdate();
        });
        this.action(53, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_SEARCH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_SEARCH_LORE, PERMISSION,
                this.value(this.search.isBlank() ? "-" : this.search), () -> this.input(PERMISSION, this.search,
                        value -> value.length() <= 64, value -> {
                            this.search = value;
                            this.page = 1;
                            this.clickSound();
                            this.onUpdate();
                        }));
    }

    private void clickSound() {
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }
}
