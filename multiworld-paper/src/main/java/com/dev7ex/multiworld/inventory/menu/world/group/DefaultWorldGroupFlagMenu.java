package com.dev7ex.multiworld.inventory.menu.world.group;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.flag.WorldFlag;
import com.dev7ex.multiworld.api.world.flag.WorldFlagValue;
import com.dev7ex.multiworld.api.world.group.WorldGroup;
import com.dev7ex.multiworld.world.flag.WorldFlagPresentation;
import net.kyori.adventure.text.Component;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * @author Dev7ex
 * @since 01.01.2027
 */
public final class DefaultWorldGroupFlagMenu extends AbstractWorldGroupMenu {

    private static final int PAGE_SIZE = 36;
    private static final MultiWorldPermission PERMISSION = MultiWorldPermission.COMMAND_WORLD_GROUP_FLAG;

    private final int groupId;
    private final WorldFlagPresentation presentation = new WorldFlagPresentation(this.plugin);
    private int page = 1;

    public DefaultWorldGroupFlagMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                     @NotNull final WorldInventoryMenu parent, @NotNull final WorldGroup group) {
        super(viewer, title, parent);
        this.groupId = group.getId();
    }

    @Override
    public void onUpdate() {
        this.clear(false);
        if (!this.allowed(PERMISSION) || !this.plugin.getGroupRegistry().isRegistered(this.groupId)) {
            return;
        }
        final List<WorldFlag<?>> flags = this.plugin.getFlagRegistry().getFlags();
        final int maximum = Math.max(1, (flags.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.min(this.page, maximum);
        final int start = (this.page - 1) * PAGE_SIZE;
        for (int index = start; index < Math.min(start + PAGE_SIZE, flags.size()); index++) {
            this.render(index - start, flags.get(index));
        }
        this.navigation(this.page, maximum, next -> {
            this.page = next;
            this.onUpdate();
        });
    }

    private <T> void render(final int slot, @NotNull final WorldFlag<T> flag) {
        final WorldFlagValue<T> value;
        try {
            value = this.plugin.getFlagManager().getGroupValue(this.groupId, flag);
        } catch (final IllegalArgumentException exception) {
            this.render(slot, flag, new WorldFlagValue<>(flag.getDefaultValue(), WorldFlagValue.Source.OVERRIDE, true), true);
            return;
        }
        this.render(slot, flag, value, false);
    }

    private <T> void render(final int slot, @NotNull final WorldFlag<T> flag, @NotNull final WorldFlagValue<T> value,
                            final boolean invalid) {
        final var player = super.getPlayer();
        final Map<String, Component> placeholders = Map.of(
                "%flag_name%", this.presentation.name(player, flag),
                "%flag_key%", Component.text(flag.getKey().toString()),
                "%description%", this.presentation.description(player, flag),
                "%value%", this.presentation.value(player, value.value()),
                "%source%", this.presentation.source(player, value, invalid),
                "%default%", this.presentation.value(player, flag.getDefaultValue()),
                "%action%", this.text(flag.getValues().isEmpty() ? WorldLocalizationEntry.INVENTORY_WORLD_FLAG_INPUT_ACTION
                        : WorldLocalizationEntry.INVENTORY_WORLD_FLAG_CYCLE_ACTION));
        this.action(slot, flag.getIcon(), WorldLocalizationEntry.INVENTORY_WORLD_FLAG_ITEM_NAME,
                value.supported() ? WorldLocalizationEntry.INVENTORY_WORLD_FLAG_ITEM_LORE
                        : WorldLocalizationEntry.INVENTORY_WORLD_FLAG_ITEM_UNSUPPORTED_LORE, placeholders, event -> {
                    if (event.getClick() == ClickType.RIGHT) {
                        this.change(flag, null);
                    } else if (event.getClick() == ClickType.LEFT && value.supported()) {
                        if (flag.getValues().isEmpty()) {
                            this.input(PERMISSION, flag.serialize(value.value()), input -> {
                                try {
                                    flag.deserialize(input);
                                    return true;
                                } catch (final IllegalArgumentException exception) {
                                    return false;
                                }
                            }, input -> this.change(flag, flag.deserialize(input)));
                        } else {
                            this.mutate(PERMISSION, () -> {
                                final T next = invalid ? flag.getDefaultValue() : flag.getNextValue(
                                        this.plugin.getFlagManager().getGroupValue(this.groupId, flag).value()).orElseThrow();
                                return this.result(this.plugin.getFlagManager().setGroupFlag(this.groupId, flag, next));
                            }, this::onUpdate);
                        }
                    }
                });
    }

    private <T> void change(@NotNull final WorldFlag<T> flag, final T value) {
        this.mutate(PERMISSION, () -> this.result(value == null
                ? this.plugin.getFlagManager().resetGroupFlag(this.groupId, flag)
                : this.plugin.getFlagManager().setGroupFlag(this.groupId, flag, value)), this::onUpdate);
    }

    private WorldLocalizationEntry result(final com.dev7ex.multiworld.api.util.OperationResult<?, ?> result) {
        return result.isSuccess() ? WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_SUCCESS
                : WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_FAILED;
    }

}
