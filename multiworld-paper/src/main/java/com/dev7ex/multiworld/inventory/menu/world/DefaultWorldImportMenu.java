package com.dev7ex.multiworld.inventory.menu.world;

import com.dev7ex.multicommon.api.inventory.itemstack.ItemStackBuilder;
import com.dev7ex.multicommon.api.inventory.slot.EmptyInventorySlot;
import com.dev7ex.multicommon.api.inventory.slot.InventorySlot;
import com.dev7ex.multiworld.MultiWorldPlugin;
import com.dev7ex.multiworld.api.inventory.menu.WorldInventoryMenu;
import com.dev7ex.multiworld.api.inventory.menu.world.WorldImportMenu;
import com.dev7ex.multiworld.api.localization.WorldLocalizationEntry;
import com.dev7ex.multiworld.api.localization.WorldLocalizationManager;
import com.dev7ex.multiworld.api.permission.MultiWorldPermission;
import com.dev7ex.multiworld.api.world.WorldEnvironment;
import io.papermc.paper.registry.keys.SoundEventKeys;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Discovers existing world directories without loading worlds or parsing NBT on
 * the player's server thread. Imports are delegated to the existing command.
 *
 * @author Dev7ex
 * @since 19.06.2025
 */
public final class DefaultWorldImportMenu extends WorldInventoryMenu implements WorldImportMenu {

    private static final int ROWS = 6;
    private static final int AMOUNT_PER_PAGE = 36;
    private static final int BACK_SLOT = 45;
    private static final int PREVIOUS_SLOT = 48;
    private static final int OVERVIEW_SLOT = 49;
    private static final int NEXT_SLOT = 50;
    private static final int STATUS_SLOT = 13;
    private static final String WORLD_NAME = "%world_name%";

    private final MultiWorldPlugin plugin = MultiWorldPlugin.getInstance();
    private final WorldLocalizationManager localizationManager = this.plugin.getLocalizationManager();
    private final Component titleTemplate;
    private final WorldInventoryMenu parent;
    private final int page;

    private volatile List<Directory> directories = List.of();
    private boolean loading;
    private boolean failed;
    private boolean scanned;

    public DefaultWorldImportMenu(@NotNull final Player player, @NotNull final Component title,
                                  @Nullable final WorldInventoryMenu parent, final int page) {
        this(player, title, parent, Math.max(1, page), null);
    }

    private DefaultWorldImportMenu(@NotNull final Player player, @NotNull final Component title,
                                   @Nullable final WorldInventoryMenu parent, final int page,
                                   @Nullable final List<Directory> directories) {
        super(player, title.replaceText(builder -> builder.matchLiteral("%current_page%")
                .replacement(String.valueOf(page))), DefaultWorldImportMenu.ROWS);
        this.titleTemplate = title;
        this.parent = parent;
        this.page = page;
        if (directories != null) {
            this.directories = List.copyOf(directories);
            this.scanned = true;
        }
        this.render(player);
    }

    @Override
    public void onClick(@NotNull final InventoryClickEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onDrag(@NotNull final InventoryDragEvent event) {
        event.setCancelled(true);
    }

    @Override
    public void onOpen(@NotNull final InventoryOpenEvent event) {
        this.playClick(super.getPlayer());
        if (!this.scanned) {
            // Opening an inventory from its open event must be deferred.
            this.schedule(super.getPlayer(), this::refresh);
        } else {
            this.render(super.getPlayer());
        }
    }

    @Override
    public void onClose(@NotNull final InventoryCloseEvent event) {
        if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            this.openParent();
        }
    }

    @Override
    public void onUpdate() {
        this.render(super.getPlayer());
    }

    @NotNull
    @Override
    public List<Path> getWorldDirectories() {
        return this.directories.stream().map(Directory::path).toList();
    }

    private void refresh() {
        final Player player = super.getPlayer();
        if (this.loading || !this.hasPermission(player)) {
            return;
        }

        this.loading = true;
        this.failed = false;
        this.render(player);

        final Path container = Bukkit.getWorldContainer().toPath();
        final Set<String> registered = this.plugin.getWorldRegistry().getWorlds().stream()
                .map(world -> world.getName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());

        this.plugin.getScheduler().supplyAsync(() -> DefaultWorldImportMenu.scan(container, registered))
                .whenComplete((result, error) -> this.plugin.getScheduler().runOnEntity(player, () -> {
                    this.loading = false;
                    this.scanned = true;
                    if (error != null) {
                        this.failed = true;
                        this.plugin.getLogger().log(Level.WARNING, "Could not scan world directories", error);
                    } else {
                        // Do not display worlds registered while the scan was running.
                        this.directories = result.stream()
                                .filter(directory -> !this.isRegistered(directory.name()))
                                .toList();
                    }
                    if (player.getOpenInventory().getTopInventory() != this.getInventory()) {
                        this.scanned = false;
                        return;
                    }
                    if (!this.failed && this.page > this.maximalPages()) {
                        this.openPage(this.maximalPages());
                        return;
                    }
                    this.render(player);
                }));
    }

    @NotNull
    private static List<Directory> scan(@NotNull final Path container, @NotNull final Set<String> registered) {
        final List<Directory> result = new ArrayList<>();
        try (final var folders = Files.list(container)) {
            folders.filter(path -> Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> !registered.contains(path.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .filter(path -> Files.isRegularFile(path.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS))
                    .forEach(path -> {
                        try {
                            result.add(new Directory(path, Files.getLastModifiedTime(
                                    path.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS).toMillis()));
                        } catch (final IOException exception) {
                            // Individual inaccessible or concurrently removed folders are skipped.
                        }
                    });
        } catch (final IOException exception) {
            throw new CompletionException(exception);
        }
        result.sort(Comparator.comparing(Directory::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Directory::name));
        return List.copyOf(result);
    }

    private void render(@NotNull final Player player) {
        this.populateDirectories(player);
        this.populateNavigationBar(player);
    }

    @Override
    public void populateDirectories(@NotNull final Player player) {
        for (int slot = 0; slot < DefaultWorldImportMenu.AMOUNT_PER_PAGE; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        if (this.loading || !this.scanned) {
            super.setSlot(DefaultWorldImportMenu.STATUS_SLOT, this.item(Material.CLOCK,
                    WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_LOADING_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_LOADING_LORE, Map.of()));
            return;
        }

        if (this.failed || this.directories.isEmpty()) {
            super.setSlot(DefaultWorldImportMenu.STATUS_SLOT, new InventorySlot(this.item(Material.BARRIER,
                    this.failed ? WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_FAILED_NAME
                            : WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_EMPTY_NAME,
                    this.failed ? WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_FAILED_LORE
                            : WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_EMPTY_LORE, Map.of()),
                    event -> this.schedule(player, this::refresh)));
            return;
        }

        final int start = (Math.min(this.page, this.maximalPages()) - 1) * DefaultWorldImportMenu.AMOUNT_PER_PAGE;
        final int end = Math.min(start + DefaultWorldImportMenu.AMOUNT_PER_PAGE, this.directories.size());
        for (int index = start; index < end; index++) {
            final Directory directory = this.directories.get(index);
            final Map<String, Component> replacements = Map.of(
                    DefaultWorldImportMenu.WORLD_NAME, Component.text(directory.name()),
                    "%last_modified%", Component.text(this.localizationManager.resolveDateTimeFormatter(player)
                            .format(Instant.ofEpochMilli(directory.modified()).atZone(ZoneId.systemDefault())))
            );

            final boolean supported = directory.isCommandSafe();
            final ItemStack item = this.item(supported ? Material.CHEST : Material.BARRIER,
                    WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_DIRECTORY_NAME,
                    supported ? WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_DIRECTORY_LORE
                            : WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_UNSUPPORTED_LORE, replacements);
            if (supported) {
                super.setSlot(index - start, new InventorySlot(item, event -> {
                    if (event.getClick() == ClickType.LEFT) {
                        this.schedule(player, () -> {
                            if (this.hasPermission(player) && this.checkRegistered(directory)) {
                                player.openInventory(new EnvironmentMenu(player, this, directory).getInventory());
                            }
                        });
                    } else if (event.getClick() == ClickType.RIGHT) {
                        this.schedule(player, () -> this.importDirectory(player, directory, null, true));
                    }
                }));
            } else {
                super.setSlot(index - start, item);
            }
        }
    }

    @Override
    public void populateNavigationBar(@NotNull final Player player) {
        final ItemStack separator = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
        for (int slot = DefaultWorldImportMenu.AMOUNT_PER_PAGE; slot < DefaultWorldImportMenu.BACK_SLOT; slot++) {
            super.setSlot(slot, separator.clone());
        }
        for (int slot = DefaultWorldImportMenu.BACK_SLOT; slot < DefaultWorldImportMenu.ROWS * 9; slot++) {
            super.setSlot(slot, new EmptyInventorySlot());
        }

        super.setSlot(DefaultWorldImportMenu.BACK_SLOT, new InventorySlot(this.item(Material.SLIME_BALL,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE, Map.of()), event -> this.openParent()));
        super.registerNavigationSlot(DefaultWorldImportMenu.BACK_SLOT);

        this.pageButton(DefaultWorldImportMenu.PREVIOUS_SLOT, true);
        this.pageButton(DefaultWorldImportMenu.NEXT_SLOT, false);
        super.setSlot(DefaultWorldImportMenu.OVERVIEW_SLOT, new InventorySlot(this.item(Material.PAPER,
                WorldLocalizationEntry.ITEM_NAVIGATION_OVERVIEW_NAME,
                WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_OVERVIEW_LORE, Map.of(
                        "%current_page%", Component.text(this.page),
                        "%maximal_pages%", Component.text(this.maximalPages()),
                        "%directory_count%", Component.text(this.directories.size())
                )), event -> this.schedule(player, this::refresh)));
    }

    private void pageButton(final int slot, final boolean previous) {
        final boolean available = !this.loading && !this.failed && this.scanned
                && (previous ? this.page > 1 : this.page < this.maximalPages());
        final ItemStack item = this.item(Material.ARROW,
                previous
                        ? (available ? WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_NAME : WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_NAME)
                        : (available ? WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_NAME : WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_NAME),
                previous
                        ? (available ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_PREVIOUS_LORE : WorldLocalizationEntry.ITEM_NAVIGATION_PREVIOUS_DISABLED_LORE)
                        : (available ? WorldLocalizationEntry.INVENTORY_WORLD_MAIN_ADMIN_ITEM_NEXT_LORE : WorldLocalizationEntry.ITEM_NAVIGATION_NEXT_DISABLED_LORE),
                Map.of());
        if (available) {
            super.setSlot(slot, new InventorySlot(item, event -> {
                if (!event.isLeftClick() && !event.isRightClick()) {
                    return;
                }
                final boolean shift = event.isShiftClick();
                this.schedule(super.getPlayer(), () -> this.openPage(shift
                        ? (previous ? 1 : this.maximalPages()) : this.page + (previous ? -1 : 1)));
            }));
        } else {
            super.setSlot(slot, item);
        }
    }

    private int maximalPages() {
        return Math.max(1, (this.directories.size() + DefaultWorldImportMenu.AMOUNT_PER_PAGE - 1) / DefaultWorldImportMenu.AMOUNT_PER_PAGE);
    }

    private void openPage(final int target) {
        final Player player = super.getPlayer();
        final int resolvedPage = Math.max(1, Math.min(target, this.maximalPages()));
        player.openInventory(new DefaultWorldImportMenu(player, this.titleTemplate, this.parent,
                resolvedPage, this.directories).getInventory());
    }

    private void openParent() {
        final Player player = super.getPlayer();
        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (!player.isOnline() || !DefaultWorldImportMenu.canReturn(player, this)) {
                return;
            }
            if (this.parent == null) {
                player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
            } else {
                player.openInventory(this.parent.getInventory());
            }
        });
    }

    private static boolean canReturn(@NotNull final Player player, @NotNull final WorldInventoryMenu menu) {
        final InventoryType type = player.getOpenInventory().getTopInventory().getType();
        return player.getOpenInventory().getTopInventory() == menu.getInventory()
                || type == InventoryType.CRAFTING || type == InventoryType.CREATIVE;
    }

    private boolean isRegistered(@NotNull final String name) {
        return this.plugin.getWorldRegistry().getWorlds().stream()
                .anyMatch(world -> world.getName().equalsIgnoreCase(name));
    }

    private boolean checkRegistered(@NotNull final Directory directory) {
        if (!this.isRegistered(directory.name())) {
            return true;
        }
        super.getPlayer().sendMessage(this.text(WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ALREADY_REGISTERED)
                .replaceText(builder -> builder.matchLiteral(DefaultWorldImportMenu.WORLD_NAME).replacement(directory.name())));
        return false;
    }

    private boolean hasPermission(@NotNull final Player player) {
        if (MultiWorldPermission.COMMAND_WORLD_IMPORT.isGrantedTo(player)) {
            return true;
        }
        player.sendMessage(this.text(WorldLocalizationEntry.MESSAGE_NO_PERMISSION));
        return false;
    }

    private void importDirectory(@NotNull final Player player, @NotNull final Directory directory,
                                 @Nullable final WorldEnvironment environment, final boolean suggest) {
        if (!this.hasPermission(player) || !this.checkRegistered(directory) || !directory.isCommandSafe()) {
            return;
        }

        final String command = "world import " + directory.name() + " "
                + (environment == null ? "" : environment.name());
        player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
        if (suggest || environment == null) {
            player.sendMessage(this.text(WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_COMMAND_PROMPT)
                    .replaceText(builder -> builder.matchLiteral(DefaultWorldImportMenu.WORLD_NAME).replacement(directory.name()))
                    .clickEvent(ClickEvent.suggestCommand("/" + command + (environment == null ? "" : " "))));
        } else {
            // The import command remains responsible for path, existence, options and lifecycle validation.
            player.performCommand(command);
        }
    }

    private void schedule(@NotNull final Player player, @NotNull final Runnable action) {
        this.plugin.getScheduler().runOnEntity(player, () -> {
            if (!this.isDismissalRequested() && player.isOnline() && player.getOpenInventory().getTopInventory() == this.getInventory()) {
                action.run();
            }
        });
    }

    @NotNull
    private Component text(@NotNull final WorldLocalizationEntry entry) {
        return this.localizationManager.resolveComponent(super.getPlayer(), entry);
    }

    @NotNull
    private ItemStack item(@NotNull final Material material, @NotNull final WorldLocalizationEntry name,
                           @NotNull final WorldLocalizationEntry lore, @NotNull final Map<String, Component> replacements) {
        return new ItemStackBuilder(material).editMeta(ItemMeta.class, meta -> {
            meta.displayName(this.replace(this.text(name), replacements));
            meta.lore(this.localizationManager.resolveItemLore(super.getPlayer(), lore).stream()
                    .map(line -> this.replace(line, replacements)).toList());
        }).build();
    }

    @NotNull
    private Component replace(@NotNull final Component component, @NotNull final Map<String, Component> replacements) {
        Component result = component;
        for (final var replacement : replacements.entrySet()) {
            result = result.replaceText(builder -> builder.matchLiteral(replacement.getKey())
                    .replacement(replacement.getValue()));
        }
        return result.decoration(TextDecoration.ITALIC, false);
    }

    private void playClick(@NotNull final Player player) {
        player.playSound(Sound.sound().type(SoundEventKeys.UI_BUTTON_CLICK).build());
    }

    private record Directory(Path path, long modified) {

        private String name() {
            return this.path.getFileName().toString();
        }

        private boolean isCommandSafe() {
            return this.name().matches("[\\p{L}\\p{N}_][\\p{L}\\p{N}_.-]*");
        }
    }

    /**
     * The choice is explicit; directory names do not reliably identify an environment.
     */
    private static final class EnvironmentMenu extends WorldInventoryMenu {

        private final DefaultWorldImportMenu parent;
        private final Directory directory;

        private EnvironmentMenu(@NotNull final Player player, @NotNull final DefaultWorldImportMenu parent,
                                @NotNull final Directory directory) {
            super(player, parent.text(WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ENVIRONMENT_TITLE), 3);
            this.parent = parent;
            this.directory = directory;
            this.onUpdate();
        }

        @Override
        public void onClick(@NotNull final InventoryClickEvent event) {
            event.setCancelled(true);
        }

        @Override
        public void onDrag(@NotNull final InventoryDragEvent event) {
            event.setCancelled(true);
        }

        @Override
        public void onOpen(@NotNull final InventoryOpenEvent event) {
            this.parent.playClick(super.getPlayer());
        }

        @Override
        public void onClose(@NotNull final InventoryCloseEvent event) {
            if (event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
                this.back();
            }
        }

        @Override
        public void onUpdate() {
            final ItemStack glass = new ItemStackBuilder(Material.BLACK_STAINED_GLASS_PANE)
                    .editMeta(ItemMeta.class, meta -> meta.setHideTooltip(true)).build();
            for (int slot = 0; slot < 27; slot++) {
                if (slot < 9 || slot >= 18 || slot % 9 == 0 || slot % 9 == 8) {
                    super.setSlot(slot, glass.clone());
                }
            }

            super.setSlot(4, this.parent.item(Material.CHEST,
                    WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ITEM_DIRECTORY_NAME,
                    WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ENVIRONMENT_INFO_LORE,
                    Map.of(DefaultWorldImportMenu.WORLD_NAME, Component.text(this.directory.name()))));
            this.environment(11, Material.GRASS_BLOCK, WorldEnvironment.NORMAL,
                    WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_OVERWORLD_NAME);
            this.environment(13, Material.NETHERRACK, WorldEnvironment.NETHER,
                    WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_NETHER_NAME);
            this.environment(15, Material.END_STONE, WorldEnvironment.THE_END,
                    WorldLocalizationEntry.INVENTORY_WORLD_ENVIRONMENT_SELECT_ITEM_THE_END_NAME);
            super.setSlot(22, new InventorySlot(this.parent.item(Material.SLIME_BALL,
                    WorldLocalizationEntry.ITEM_NAVIGATION_BACK_NAME,
                    WorldLocalizationEntry.ITEM_NAVIGATION_BACK_LORE, Map.of()), event -> this.back()));
            super.registerNavigationSlot(22);
        }

        private void environment(final int slot, @NotNull final Material material,
                                 @NotNull final WorldEnvironment environment,
                                 @NotNull final WorldLocalizationEntry name) {
            super.setSlot(slot, new InventorySlot(this.parent.item(material, name,
                    WorldLocalizationEntry.INVENTORY_WORLD_IMPORT_ENVIRONMENT_OPTION_LORE, Map.of()), event -> {
                if (event.getClick() != ClickType.LEFT
                        && event.getClick() != ClickType.RIGHT) {
                    return;
                }
                final boolean suggest = event.isRightClick();
                final Player player = super.getPlayer();
                this.parent.plugin.getScheduler().runOnEntity(player, () -> {
                    if (!this.isDismissalRequested() && player.isOnline() && player.getOpenInventory().getTopInventory() == this.getInventory()) {
                        this.parent.importDirectory(player, this.directory, environment, suggest);
                    }
                });
            }));
        }

        private void back() {
            final Player player = super.getPlayer();
            this.parent.plugin.getScheduler().runOnEntity(player, () -> {
                if (player.isOnline() && DefaultWorldImportMenu.canReturn(player, this)) {
                    player.openInventory(this.parent.getInventory());
                }
            });
        }
    }
}
