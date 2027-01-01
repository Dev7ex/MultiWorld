package com.dev7ex.multiworld.inventory.menu.world.flag;

import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.flag.WorldFlagSelectMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.util.PaginationUtil;
import com.dev7ex.multiworld.api.util.OperationResult;
import com.dev7ex.multiworld.api.world.WorldContext;
import com.dev7ex.multiworld.api.world.flag.RuntimeWorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagCategory;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.api.world.flag.operation.WorldFlagOperation;
import com.dev7ex.multiworld.command.world.support.CommandFeedback;
import com.dev7ex.multiworld.inventory.menu.world.AbstractWorldContextMenu;
import com.dev7ex.multiworld.inventory.menu.world.DefaultWorldRuntimeMenu;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Level;

/** A paginated, registry-driven editor for online and offline worlds. */
public final class DefaultWorldFlagSelectMenu extends AbstractWorldContextMenu implements WorldFlagSelectMenu {

    private static final int PAGE_SIZE = 36;
    private static final MultiWorldPermission PERMISSION = MultiWorldPermission.GUI_WORLD_FLAGS;

    private final WorldFlagPresentation presentation = new WorldFlagPresentation(this.plugin);
    private final CommandFeedback feedback = new CommandFeedback(this.plugin);
    private int page = 1;
    private long revision;
    private boolean busy;
    private WorldFlagCategory category;
    private boolean localOnly;
    private String search = "";

    public DefaultWorldFlagSelectMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                      @Nullable final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 6);
        this.clear(false);
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        if (!this.allowed(PERMISSION)) return;
        final long request = ++this.revision;
        final List<WorldFlag<?>> flags = this.plugin.getFlagRegistry().getFlags().stream()
                .filter(flag -> this.category == null || flag.getCategory() == this.category)
                .filter(flag -> !this.localOnly || this.context.getFlags().contains(flag))
                .filter(flag -> this.matchesSearch(flag))
                .toList();
        final int maximum = Math.max(1, PaginationUtil.getPageCount(flags, PAGE_SIZE));
        this.page = Math.min(this.page, maximum);
        final int current = this.page;
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                if (!this.registered()) return;
                final List<Entry<?>> entries = PaginationUtil.splitPage(flags, PAGE_SIZE, current).stream()
                        .<Entry<?>>map(this::snapshot).toList();
                this.later(() -> {
                    if (this.visible() && this.allowed(PERMISSION) && request == this.revision) {
                        this.render(entries, current, maximum);
                    }
                });
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(Level.WARNING, "Cannot read world flags", exception);
                this.later(() -> this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED));
            }
        });
    }

    private <T> Entry<T> snapshot(final WorldFlag<T> flag) {
        try {
            return new Entry<>(flag, this.plugin.getFlagManager().getValue(this.context, flag), null);
        } catch (final IllegalArgumentException exception) {
            final boolean supported = !this.plugin.getScheduler().isRegionized()
                    || flag.getRuntime().map(RuntimeWorldFlag::supportsRegionized).orElse(true);
            return new Entry<>(flag, new WorldFlagValue<>(flag.getDefaultValue(), WorldFlagValue.Source.OVERRIDE, supported),
                    this.context.getFlags().values().getOrDefault(flag.getKey(), "-"));
        }
    }

    private void render(final List<Entry<?>> entries, final int current, final int maximum) {
        // Four rows of flags, separator row, fixed navigation row.
        for (int slot = 0; slot < entries.size(); slot++) {
            this.renderEntry(slot, entries.get(slot));
        }
        this.fillSeparator(4);
        if (entries.isEmpty()) {
            this.info(22, Material.MAP, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_EMPTY_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_FLAG_EMPTY_LORE, Map.of());
        }

        this.renderFilters();
        this.navigation(current, maximum, next -> {
            this.page = next;
            this.clickSound();
            this.onUpdate();
        });
        this.action(51, Material.BOOKSHELF, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_OPEN_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_OPEN_LORE, MultiWorldPermission.GUI_WORLD_FLAG_PROFILES, Map.of(),
                () -> this.open(() -> new DefaultWorldFlagProfileMenu(this.viewer,
                        this.title(WorldLocalizationEntry.INVENTORY_WORLD_FLAG_PROFILE_TITLE), this, this.context)));
        if (this.context.isLoaded()) {
            this.action(53, Material.COMPARATOR, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_RUNTIME_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_SETTINGS_RUNTIME_LORE, MultiWorldPermission.GUI_WORLD_RUNTIME,
                    Map.of(), () -> this.open(() -> new DefaultWorldRuntimeMenu(this.viewer,
                            this.title(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_RUNTIME_TITLE), this, this.context)));
        }
    }

    private boolean matchesSearch(@NotNull final WorldFlag<?> flag) {
        final String query = this.search.toLowerCase(Locale.ROOT);
        return flag.getKey().toString().contains(query)
                || flag.getDisplayName().toLowerCase(Locale.ROOT).contains(query);
    }

    private void renderFilters() {
        this.action(46, Material.BOOK, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_CATEGORY_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_CATEGORY_LORE, PERMISSION,
                Map.of("%value%", this.plugin.getLocalizationManager().resolveComponents(super.getPlayer(), "flags.category."
                        + (this.category == null ? "all" : this.category.name().toLowerCase(Locale.ROOT))).stream().findFirst().orElse(Component.empty())), () -> {
                    final WorldFlagCategory[] categories = WorldFlagCategory.values();
                    this.category = this.category == null ? categories[0]
                            : this.category.ordinal() + 1 == categories.length ? null : categories[this.category.ordinal() + 1];
                    this.refreshFilters();
                });
        this.action(47, Material.HOPPER, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_LOCAL_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_LOCAL_LORE, PERMISSION,
                Map.of("%value%", this.presentation.value(super.getPlayer(), this.localOnly)), () -> {
                    this.localOnly = !this.localOnly;
                    this.refreshFilters();
                });
        this.action(52, Material.COMPASS, WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_SEARCH_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_FLAG_FILTER_SEARCH_LORE, PERMISSION,
                Map.of("%value%", Component.text(this.search.isBlank() ? "-" : this.search)), () ->
                        this.input(PERMISSION, this.search, value -> value.length() <= 64, value -> {
                            this.search = value;
                            this.refreshFilters();
                        }));
    }

    private void refreshFilters() {
        this.page = 1;
        this.clickSound();
        this.onUpdate();
    }

    private <T> void renderEntry(final int slot, final Entry<T> entry) {
        final WorldFlag<T> flag = entry.flag();
        final var player = super.getPlayer();
        final Map<String, Component> values = Map.of(
                "%flag_name%", this.presentation.name(player, flag),
                "%flag_key%", Component.text(flag.getKey().toString()),
                "%description%", this.presentation.description(player, flag),
                "%value%", this.presentation.value(player, entry.invalid() == null ? entry.value().value() : entry.invalid()),
                "%source%", this.presentation.source(player, entry.value(), entry.invalid() != null),
                "%default%", this.presentation.value(player, flag.getDefaultValue()),
                "%action%", this.text(flag.getValues().isEmpty() ? WorldLocalizationEntry.INVENTORY_WORLD_FLAG_INPUT_ACTION
                        : WorldLocalizationEntry.INVENTORY_WORLD_FLAG_CYCLE_ACTION));
        final var item = this.item(flag.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_FLAG_ITEM_NAME,
                entry.value().supported() ? WorldLocalizationEntry.INVENTORY_WORLD_FLAG_ITEM_LORE
                        : WorldLocalizationEntry.INVENTORY_WORLD_FLAG_ITEM_UNSUPPORTED_LORE, values);
        super.setSlot(slot, new InventorySlot(item, event -> {
            final ClickType click = event.getClick();
            if (click != ClickType.LEFT && click != ClickType.RIGHT) return;
            this.later(() -> {
                if (this.visible() && this.allowed(PERMISSION) && !this.busy) this.edit(entry, click);
            });
        }));
    }

    private <T> void edit(final Entry<T> entry, final ClickType click) {
        final WorldFlag<T> flag = entry.flag();
        final var manager = this.plugin.getFlagManager();
        if (click == ClickType.RIGHT) {
            this.mutate(flag, () -> manager.reset(this.context, flag));
            return;
        }
        if (!entry.value().supported()) {
            this.message(WorldLocalizationEntry.COMMAND_RESULT_FLAG_UNSUPPORTED);
            return;
        }
        if (flag.getValues().isEmpty()) {
            final String initial = entry.invalid() == null ? String.valueOf(entry.value().value()) : entry.invalid();
            this.input(PERMISSION, initial, input -> {
                try {
                    flag.deserialize(input);
                    return true;
                } catch (final IllegalArgumentException exception) {
                    return false;
                }
            }, input -> this.mutate(flag, () -> manager.setFromString(this.context, flag, input)));
            return;
        }
        this.mutate(flag, () -> {
            // Read the latest value on the global thread, rather than toggling stale GUI state.
            final T next;
            if (entry.invalid() != null) {
                next = flag.getDefaultValue();
            } else {
                next = flag.getNextValue(manager.getValue(this.context, flag).value()).orElseGet(flag::getDefaultValue);
            }
            return manager.set(this.context, flag, next);
        });
    }

    private <T> void mutate(final WorldFlag<T> flag,
                            final Supplier<OperationResult<WorldFlagValue<T>, WorldFlagOperation>> operation) {
        if (!this.allowed(PERMISSION) || this.busy) return;
        this.busy = true;
        this.plugin.getScheduler().runGlobal(() -> {
            try {
                final var result = operation.get();
                this.later(() -> {
                    this.busy = false;
                    if (!this.visible() || !this.allowed(PERMISSION)) return;
                    result.ifSuccessOrElse(value -> {
                        this.clickSound();
                        this.onUpdate();
                    }, failure -> {
                        this.feedback.send(super.getPlayer(), WorldFlagPresentation.failure(failure), Map.of(
                                "%world_name%", this.context.getName(), "%flag%", flag.getKey().toString(), "%input%", flag.getKey().toString()));
                        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.BLOCK_NOTE_BLOCK_BASS).build());
                    });
                });
            } catch (final RuntimeException exception) {
                this.plugin.getLogger().log(Level.WARNING, "Cannot change world flag " + flag.getKey(), exception);
                this.later(() -> {
                    this.busy = false;
                    this.message(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED);
                });
            }
        });
    }

    private void clickSound() {
        super.getPlayer().playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }

    private record Entry<T>(WorldFlag<T> flag, WorldFlagValue<T> value, String invalid) {}
}
