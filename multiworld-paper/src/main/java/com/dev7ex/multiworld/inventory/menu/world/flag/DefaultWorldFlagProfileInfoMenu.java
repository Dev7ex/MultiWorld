package com.dev7ex.multiworld.inventory.menu.world.flag;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.flag.WorldFlagProfileInfoMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.util.PaginationUtil;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.profile.WorldFlagProfile;
import com.dev7ex.multiworld.inventory.menu.world.AbstractWorldContextMenu;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import com.dev7ex.multiworld.world.flag.WorldFlagProfileConfirmation;
import com.dev7ex.multiworld.world.flag.WorldFlagProfilePreview;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Read-only preview of an immutable profile. The profile is applied only after confirmation.
 *
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class DefaultWorldFlagProfileInfoMenu extends AbstractWorldContextMenu implements WorldFlagProfileInfoMenu {

    private static final int PAGE_SIZE = 36;
    private static final MultiWorldPermission PERMISSION = MultiWorldPermission.GUI_WORLD_FLAG_PROFILES;

    private final WorldFlagProfile profile;
    private final WorldFlagPresentation presentation = new WorldFlagPresentation(this.plugin);
    private final WorldFlagProfileConfirmation confirmation = new WorldFlagProfileConfirmation(this.plugin);
    private final WorldFlagProfilePreview preview = new WorldFlagProfilePreview(this.plugin);
    private int page = 1;

    public DefaultWorldFlagProfileInfoMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                           @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context,
                                           @NotNull final WorldFlagProfile profile) {
        super(viewer, title, parent, context, 6);
        this.profile = profile;
        this.clear(false);
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        if (!this.allowed(PERMISSION)) return;

        final var entries = this.preview.read(this.profile);
        final int maximum = Math.max(1, PaginationUtil.getPageCount(entries, PAGE_SIZE));
        this.page = Math.min(this.page, maximum);
        final var visibleEntries = PaginationUtil.splitPage(entries, PAGE_SIZE, this.page);
        for (int slot = 0; slot < visibleEntries.size(); slot++) {
            final var entry = visibleEntries.get(slot);
            this.renderEntry(slot, entry);
        }
        this.fillSeparator(4);
        this.navigation(this.page, maximum, next -> {
            this.page = next;
            super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
            this.onUpdate();
        });
        final Map<String, Component> placeholders = Map.of(
                "%profile%", Component.text(this.profile.name()),
                "%count%", Component.text(entries.size()),
                "%world_name%", Component.text(this.context.getName()));
        this.info(46, Material.BOOK, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_INFO_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_INFO_LORE, placeholders);

        // Validate every entry before showing the apply action, including those on other pages.
        final boolean valid = !entries.isEmpty() && entries.stream().allMatch(WorldFlagProfilePreview.Entry::isAvailable);
        final boolean current = this.plugin.getFlagManager().findProfile(this.profile.name()).filter(this.profile::equals).isPresent();
        if (valid && current && this.allowed(MultiWorldPermission.COMMAND_WORLD) && this.allowed(MultiWorldPermission.COMMAND_WORLD_CONFIRM)) {
            this.action(53, Material.LIME_DYE, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_APPLY_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_APPLY_LORE, PERMISSION, placeholders,
                    () -> this.confirmation.request(super.getPlayer(), this.context, this.profile, PERMISSION, () -> {
                        if (this.visible()) super.getPlayer().closeInventory(InventoryCloseEvent.Reason.PLUGIN);
                    }));
        } else {
            this.info(53, Material.BARRIER, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_DISABLED_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_DISABLED_LORE, placeholders);
        }
    }

    private void renderEntry(final int slot, final WorldFlagProfilePreview.Entry entry) {
        final WorldFlag<?> flag = entry.flag();
        final Material icon = flag == null ? Material.BARRIER : flag.getIcon();
        final Component name = flag == null ? Component.text(entry.key().toString()) : this.presentation.name(super.getPlayer(), flag);
        this.info(slot, icon, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_VALUE_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_VALUE_LORE, Map.of(
                        "%flag_name%", name, "%flag_key%", Component.text(entry.key().toString()),
                        "%value%", this.presentation.value(super.getPlayer(), entry.value()),
                        "%status%", this.text(this.presentation.profileStatus(entry.status()))));
    }
}
