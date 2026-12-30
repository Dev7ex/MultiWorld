package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.user.WorldUser;
import com.dev7ex.multiworld.api.world.WorldContext;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Locale;

/**
 * @author Dev7ex
 * @since 30.12.2026
 */
public final class DefaultWorldStatisticsMenu extends AbstractWorldContextMenu {

    public DefaultWorldStatisticsMenu(@NotNull final WorldUser viewer, @NotNull final Component title,
                                   @NotNull final WorldInventoryMenu parent, @NotNull final WorldContext context) {
        super(viewer, title, parent, context, 5);
        this.clear(true);
    }

    @Override
    public void onUpdate() {
        this.clear(true);
        this.info(10, Material.PAPER, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_KEY_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_KEY_LORE, this.value(this.context.getKey()));
        this.info(12, Material.NAME_TAG, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_CREATOR_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_CREATOR_LORE, this.value(this.context.getCreatorName()));
        this.info(14, Material.CLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_REGISTERED_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_REGISTERED_LORE, this.value(this.plugin.getLocalizationManager().resolveDateTimeFormatter(super.getPlayer()).format(Instant.ofEpochMilli(this.context.getRegistrationTimestamp()).atZone(ZoneId.systemDefault()))));
        this.info(16, Material.BEACON, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_GENERATOR_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_GENERATOR_LORE, this.value(this.context.getGeneratorName()));
        this.info(19, Material.WHEAT_SEEDS, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SEED_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SEED_LORE, this.value(this.context.getSeed()));
        this.info(21, Material.CHEST, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_BACKUPS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_BACKUPS_LORE, this.value(this.plugin.getBackupRegistry().getBackupCount(this.context)));
        this.info(23, Material.BOOK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_DIRECTORY_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_DIRECTORY_LORE, this.value(this.context.getDirectory() == null ? "-" : this.context.getDirectory().getName()));
        this.info(25, Material.IRON_BLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SIZE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SIZE_LORE, this.value(this.text(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_LOADING)));
        this.readSize();
        if (this.context.isLoaded() && !this.plugin.getScheduler().isRegionized()) {
            this.snapshot(world -> new Counts(world.getLoadedChunks().length, world.getEntities().size(), world.getPlayers().size()), this::renderCounts);
        } else {
            this.info(31, Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_LIVE_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_LIVE_LORE, this.value(this.text(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_NOT_AVAILABLE)));
        }
    }

    private long sizeRequest;

    private void readSize() {
        final long request = ++this.sizeRequest;
        final var directory = this.context.getDirectory();
        if (directory == null) return;
        this.plugin.getScheduler().runTaskAsynchronously(() -> {
            try (final var files = Files.walk(directory.toPath())) {
                long size = 0;
                final var iterator = files.iterator();
                while (iterator.hasNext()) {
                    final var path = iterator.next();
                    if (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                        size = Math.addExact(size, Files.size(path));
                    }
                }
                final String formatted = String.format(Locale.ROOT, "%.2f MiB", size / 1048576.0);
                this.later(() -> {
                    if (this.visible() && request == this.sizeRequest) this.info(25, Material.IRON_BLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SIZE_NAME,
                            WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SIZE_LORE, this.value(formatted));
                });
            } catch (final IOException | RuntimeException exception) {
                this.later(() -> {
                    if (this.visible() && request == this.sizeRequest) this.info(25, Material.GRAY_DYE, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SIZE_NAME,
                            WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_SIZE_LORE, this.value(this.text(WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_COMMON_NOT_AVAILABLE)));
                });
            }
        });
    }

    private void renderCounts(final Counts counts) {
        this.info(28, Material.GRASS_BLOCK, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_CHUNKS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_CHUNKS_LORE, this.value(counts.chunks()));
        this.info(31, Material.ZOMBIE_HEAD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_ENTITIES_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_ENTITIES_LORE, this.value(counts.entities()));
        this.info(34, Material.PLAYER_HEAD, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_PLAYERS_NAME, WorldLocalizationEntry.INVENTORY_WORLD_MANAGEMENT_STATS_PLAYERS_LORE, this.value(counts.players()));
    }
    private record Counts(int chunks, int entities, int players) {}

}
