package kr.newgodwar.gui;

import kr.newgodwar.NewGodWarPlugin;
import kr.newgodwar.game.GameManager;
import kr.newgodwar.game.GodTeam;
import kr.newgodwar.game.KilltimeMode;
import kr.newgodwar.util.BukkitCompat;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Difficulty;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SettingsGui implements Listener {

    private static final int SIZE = 54;
    private static final int BACK_SLOT = 49;
    private static final int HOME_SLOT = 45;
    private static final int HELP_SLOT = 47;
    private static final int TEAM_PREV_SLOT = 21;
    private static final int TEAM_NEXT_SLOT = 23;
    private static final int TEAM_ADD_SLOT = 24;
    private static final int CLOSE_SLOT = 53;
    private static final int[] TEAM_LIST_SLOTS = new int[] {10, 11, 12, 13, 14, 15, 16};
    private static final int TEAMS_PER_PAGE = TEAM_LIST_SLOTS.length;
    private static final int REWARDS_PER_PAGE = 21;
    private static final ChatColor[] TEAM_COLORS = new ChatColor[] {
        ChatColor.RED,
        ChatColor.BLUE,
        ChatColor.GREEN,
        ChatColor.YELLOW,
        ChatColor.AQUA,
        ChatColor.GOLD,
        ChatColor.LIGHT_PURPLE,
        ChatColor.WHITE,
        ChatColor.GRAY,
        ChatColor.DARK_RED,
        ChatColor.DARK_BLUE,
        ChatColor.DARK_GREEN,
        ChatColor.DARK_AQUA,
        ChatColor.DARK_PURPLE,
        ChatColor.DARK_GRAY,
        ChatColor.BLACK
    };
    private static final Set<String> TRUE_DEFAULT_TOGGLES = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
        "core.protect-diamond-from-explosion",
        "core.forbid-diamond-pickaxe",
        "core.require-empty-hand",
        "game.ability-roll-message",
        "game.allow-mid-join",
        "game.auto-balance-teams",
        "game.clear-inventory",
        "game.fast-start",
        "game.give-skyblock-items",
        "game.ignore-bed",
        "game.remove-entities",
        "game.reveal-abilities-on-end",
        "game.select-right",
        "gambling.enabled",
        "gamerules.enabled",
        "gamerules.restore-on-stop",
        "scoreboard.enabled",
        "scoreboard.team-prefixes",
        "ui.resource-pack.enabled",
        "gamerules.rules.doImmediateRespawn",
        "gamerules.rules.naturalRegeneration",
        "world.autosave",
        "world.reset-game-world-on-stop"
    )));

    private final NewGodWarPlugin plugin;
    private final GameManager gameManager;
    private final StarterItemsGui starterItemsGui;
    private final Set<UUID> openViewers = new HashSet<UUID>();
    private final Set<UUID> refreshingViewers = new HashSet<UUID>();
    private final Map<UUID, SettingsView> openViews = new HashMap<UUID, SettingsView>();
    private final Map<UUID, Integer> teamPages = new HashMap<UUID, Integer>();
    private final Map<UUID, Integer> rewardPages = new HashMap<UUID, Integer>();
    private final Map<UUID, String> selectedTeamIds = new HashMap<UUID, String>();
    private final Map<UUID, String> pendingTeamRenameIds = new ConcurrentHashMap<UUID, String>();

    public SettingsGui(NewGodWarPlugin plugin, GameManager gameManager, StarterItemsGui starterItemsGui) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.starterItemsGui = starterItemsGui;
    }

    public void open(Player player) {
        openPage(player, SettingsPage.MAIN, null);
    }

    public void openWorld(Player player) {
        openPage(player, SettingsPage.WORLD, null);
    }

    public void openPage(Player player, SettingsPage page, GodTeam team) {
        if (!player.hasPermission("newgodwar.admin")) {
            plugin.messages().send(player, "&cKamu tidak punya izin.");
            return;
        }
        UUID uuid = player.getUniqueId();
        // A direct navigation cancels a pending chat rename and any previous team selection.
        pendingTeamRenameIds.remove(uuid);
        selectedTeamIds.remove(uuid);
        teamPages.remove(uuid);
        rewardPages.remove(uuid);
        if (page == SettingsPage.ITEMS) {
            starterItemsGui.open(player);
            return;
        }
        if (page == SettingsPage.TEAM && team != null) selectedTeamIds.put(uuid, team.id());
        open(player, page == SettingsPage.TEAM && team != null ? SettingsView.TEAM_DETAIL : page.view);
    }

    private void open(Player player, SettingsView view) {
        Inventory inventory = Bukkit.createInventory(player, SIZE, GuiTheme.title(player, plugin, view.title, SIZE));
        fill(inventory, view, player);
        // Closing the previous inventory fires synchronously; preserve destination state during it.
        boolean alreadyRefreshing = !refreshingViewers.add(player.getUniqueId());
        try {
            player.openInventory(inventory);
        } finally {
            if (!alreadyRefreshing) refreshingViewers.remove(player.getUniqueId());
        }
        openViewers.add(player.getUniqueId());
        openViews.put(player.getUniqueId(), view);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player) || !isSettingsInventory(event)) {
            return;
        }
        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        if (!player.hasPermission("newgodwar.admin")) {
            player.closeInventory();
            plugin.messages().send(player, "&cKamu tidak punya izin.");
            return;
        }

        SettingsView view = viewOf(event.getView().getTitle());
        if (view != currentView(player)) return;
        handle(player, view, event.getRawSlot(), event.getClick());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (isSettingsInventory(event)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        final UUID uuid = event.getPlayer().getUniqueId();
        final String teamId = pendingTeamRenameIds.remove(uuid);
        if (teamId == null) {
            return;
        }
        event.setCancelled(true);
        final Player player = event.getPlayer();
        final String name = event.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin, () -> finishTeamRename(player, teamId, name));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // A rename prompt must not capture the first chat message after reconnecting.
        UUID uuid = event.getPlayer().getUniqueId();
        pendingTeamRenameIds.remove(uuid);
        refreshingViewers.remove(uuid);
        openViewers.remove(uuid);
        openViews.remove(uuid);
        teamPages.remove(uuid);
        rewardPages.remove(uuid);
        selectedTeamIds.remove(uuid);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (refreshingViewers.contains(uuid)) {
            return;
        }
        openViewers.remove(uuid);
        openViews.remove(uuid);
        teamPages.remove(uuid);
        rewardPages.remove(uuid);
        selectedTeamIds.remove(uuid);
    }

    private boolean isSettingsInventory(InventoryClickEvent event) {
        return event.getView() != null
            && openViewers.contains(event.getWhoClicked().getUniqueId())
            && viewOf(event.getView().getTitle()) != null;
    }

    private boolean isSettingsInventory(InventoryDragEvent event) {
        return event.getView() != null
            && openViewers.contains(event.getWhoClicked().getUniqueId())
            && viewOf(event.getView().getTitle()) != null;
    }

    private SettingsView viewOf(String title) {
        for (SettingsView view : SettingsView.values()) {
            if (GuiTitle.matches(view.title, title, SIZE)) {
                return view;
            }
        }
        return null;
    }

    private void handle(Player player, SettingsView view, int slot, ClickType click) {
        if (slot == CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == BACK_SLOT && view != SettingsView.MAIN) {
            switchView(player, backView(view));
            reopen(player, currentView(player));
            return;
        }
        if (slot == HOME_SLOT) {
            switchView(player, SettingsView.MAIN);
            reopen(player, SettingsView.MAIN);
            return;
        }
        if (slot == (view == SettingsView.MAIN ? 46 : HELP_SLOT)) {
            plugin.messages().send(player, "&bLokasi pengaturan: &f" + breadcrumb(view));
            plugin.messages().send(player, "&7" + pageGuide(view));
            plugin.messages().send(player, "&e/gw gui &7diikuti game, combat, team, world, core, rules, display, gambling, atau items akan langsung membukanya.");
            return;
        }

        slot = ChestLayout.logicalSlot(view, slot);
        if (slot < 0) return;

        if (view == SettingsView.STOP_CONFIRM) {
            if (slot == 10 && click == ClickType.LEFT) {
                // Consume this confirmation before executing; duplicate clicks cannot stop twice.
                switchView(player, SettingsView.GAME);
                gameManager.stop(true);
                plugin.messages().send(player, "&aGame telah diakhiri.");
            } else if (slot == 16) {
                switchView(player, SettingsView.GAME);
            }
        } else if (view == SettingsView.MAIN) {
            handleMain(player, slot);
        } else if (view == SettingsView.GAME) {
            handleGame(player, slot, click);
        } else if (view == SettingsView.TEAM) {
            handleTeam(player, slot, click);
        } else if (view == SettingsView.TEAM_DETAIL) {
            handleTeamDetail(player, slot, click);
        } else if (view == SettingsView.WORLD) {
            handleWorld(player, slot, click);
        } else if (view == SettingsView.WORLD_CORE) {
            handleWorldCore(player, slot, click);
        } else if (view == SettingsView.WORLD_RULES) {
            handleWorldRules(player, slot);
        } else if (view == SettingsView.PICKAXE_UNLOCK) {
            handlePickaxeUnlock(slot, click);
        } else if (view == SettingsView.DISPLAY) {
            handleDisplay(player, slot, click);
        } else if (view == SettingsView.COMBAT) {
            handleCombat(player, slot, click);
        } else if (view == SettingsView.GAMBLING) {
            handleGambling(player, slot, click);
        } else if (view == SettingsView.GAMBLING_NORMAL) {
            handleRewardChance(player, "gambling.rewards.normal", slot, click);
        }

        reopen(player, currentView(player));
    }

    private void handleMain(Player player, int slot) {
        if (slot == 4) {
            switchView(player, SettingsView.TEAM);
        } else if (slot == 10) {
            switchView(player, SettingsView.GAME);
        } else if (slot == 11) {
            switchView(player, SettingsView.TEAM);
        } else if (slot == 12) {
            switchView(player, SettingsView.WORLD);
        } else if (slot == 13) {
            switchView(player, SettingsView.WORLD_CORE);
        } else if (slot == 14) {
            switchView(player, SettingsView.COMBAT);
        } else if (slot == 15) {
            switchView(player, SettingsView.DISPLAY);
        } else if (slot == 16) {
            switchView(player, SettingsView.GAMBLING);
        } else if (slot == 17) {
            switchView(player, SettingsView.WORLD_RULES);
        } else if (slot == 23) {
            player.closeInventory();
            starterItemsGui.open(player);
        } else if (slot == 24) {
            plugin.reloadConfig();
            plugin.removeLegacyTajjaGamblingRewards();
            gameManager.reloadSettings();
            plugin.messages().send(player, "&aKonfigurasi dimuat ulang.");
        }
    }

    private void handleTeam(Player player, int slot, ClickType click) {
        if (slot == TEAM_PREV_SLOT) {
            changeTeamPage(player, -1);
        } else if (slot == TEAM_NEXT_SLOT) {
            changeTeamPage(player, 1);
        } else if (slot == TEAM_ADD_SLOT) {
            GodTeam created = GodTeam.create(plugin.getConfig(), null);
            plugin.saveConfig();
            gameManager.reloadSettings();
            setTeamPage(player, lastTeamPage());
            plugin.messages().send(player, "&a" + gameManager.teamColoredName(created) + " – tim berhasil ditambahkan.");
        } else if (isTeamListSlot(slot)) {
            GodTeam team = teamAt(player, slot);
            if (team == null) {
                return;
            }
            selectedTeamIds.put(player.getUniqueId(), team.id());
            switchView(player, SettingsView.TEAM_DETAIL);
        }
    }

    private void handleTeamDetail(Player player, int slot, ClickType click) {
        GodTeam team = selectedTeam(player);
        if (team == null) {
            switchView(player, SettingsView.TEAM);
            return;
        }
        if (slot == 10) {
            if (click == ClickType.SHIFT_RIGHT) {
                removeTeam(player, team);
                switchView(player, SettingsView.TEAM);
                return;
            }
            cycleTeamColor(team, click == ClickType.RIGHT ? -1 : 1);
            gameManager.refreshAllPlayerDisplays();
            plugin.messages().send(player, "&a" + gameManager.teamColoredName(team) + " – warna tim berhasil diubah.");
        } else if (slot == 12) {
            gameManager.setSpawn(team, player.getLocation());
            plugin.messages().send(player, "&aLokasi saat ini didaftarkan sebagai spawn tim " + gameManager.teamColoredName(team) + ".");
        } else if (slot == 13) {
            startTeamRename(player, team);
        } else if (slot == 14) {
            setTempleFromTarget(player, team);
        } else if (slot == 16) {
            toggleTeamEnabled(player, team);
        }
    }

    private void handleGame(Player player, int slot, ClickType click) {
        if (slot == 4) {
            switchView(player, SettingsView.TEAM);
        } else if (slot == 0) {
            changeInt("game.min-players", -1, 1, 100);
        } else if (slot == 2) {
            changeInt("game.min-players", 1, 1, 100);
        } else if (slot == 5) {
            changeInt("game.ability-reroll-count", -1, 0, 100);
        } else if (slot == 7) {
            changeInt("game.ability-reroll-count", 1, 0, 100);
        } else if (slot == 9) {
            toggle("game.clear-inventory");
        } else if (slot == 10) {
            if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                player.closeInventory();
                starterItemsGui.open(player);
            } else {
                toggle("game.give-skyblock-items");
            }
        } else if (slot == 11) {
            toggle("game.fast-start");
        } else if (slot == 12) {
            toggle("game.select-right");
        } else if (slot == 13) {
            toggle("game.auto-balance-teams");
        } else if (slot == 14) {
            toggle("game.allow-mid-join");
            gameManager.refreshAllPlayerDisplays();
        } else if (slot == 15) {
            changeInt("game.skip-ready-countdown-seconds", -1, 0, 600);
        } else if (slot == 17) {
            changeInt("game.skip-ready-countdown-seconds", 1, 0, 600);
        } else if (slot == 18) {
            try {
                gameManager.start();
            } catch (IllegalStateException ex) {
                plugin.messages().send(player, "&c" + ex.getMessage());
            }
        } else if (slot == 19) {
            toggle("game.reveal-abilities-on-end");
        } else if (slot == 20) {
            switchView(player, SettingsView.STOP_CONFIRM);
        } else if (slot == 21) {
            gameManager.autoBalance();
            plugin.messages().send(player, "&aPemain online ditempatkan ke tim secara otomatis.");
        } else if (slot == 22) {
            toggle("game.remove-entities");
        }
    }

    private void handleWorld(Player player, int slot, ClickType click) {
        if (slot == 1) {
            toggle("world.autosave");
        } else if (slot == 2) {
            toggle("world.spawn-animals");
        } else if (slot == 3) {
            toggle("world.spawn-monsters");
        } else if (slot == 5) {
            changeWorldStartTime(click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT ? -6000 : -1000);
        } else if (slot == 6) {
            plugin.getConfig().set("world.start-time", (int) (player.getWorld().getTime() % 24000L));
            plugin.saveConfig();
            plugin.messages().send(player, "&aWaktu mulai game disimpan sesuai waktu world saat ini.");
        } else if (slot == 7) {
            changeWorldStartTime(click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT ? 6000 : 1000);
        } else if (slot == 9) {
            cycleWorldDifficulty(-1);
        } else if (slot == 10) {
            cycleWorldDifficulty(click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT ? -1 : 1);
        } else if (slot == 11) {
            cycleWorldDifficulty(1);
        } else if (slot == 13) {
            toggle("world.reset-game-world-on-stop");
        } else if (slot == 15) {
            setGameWorldToCurrent(player);
        } else if (slot == 16) {
            plugin.getConfig().set("world.game-world", "");
            plugin.saveConfig();
            plugin.messages().send(player, "&aPenetapan world game telah dilepas.");
        } else if (slot == 18) {
            player.closeInventory();
            player.performCommand("godwar world list");
        } else if (slot == 19) {
            player.closeInventory();
            player.performCommand("godwar world help");
        }
    }

    private void handleWorldCore(Player player, int slot, ClickType click) {
        if (slot == 10) {
            toggle("core.protect-diamond-from-explosion");
        } else if (slot == 11) {
            toggle("core.forbid-diamond-pickaxe");
        } else if (slot == 12) {
            toggle("core.require-empty-hand");
        } else if (slot == 18) {
            switchView(player, SettingsView.PICKAXE_UNLOCK);
        }
    }

    private void handleWorldRules(Player player, int slot) {
        String path = null;
        if (slot == 0) path = "gamerules.enabled";
        else if (slot == 1) path = "gamerules.restore-on-stop";
        else if (slot == 3) path = "gamerules.rules.locatorBar";
        else if (slot == 10) path = "gamerules.rules.keepInventory";
        else if (slot == 11) path = "gamerules.rules.doImmediateRespawn";
        else if (slot == 12) path = "gamerules.rules.naturalRegeneration";
        else if (slot == 13) path = "gamerules.rules.doDaylightCycle";
        else if (slot == 14) path = "gamerules.rules.doWeatherCycle";
        else if (slot == 15) {
            boolean enabled = !plugin.getConfig().getBoolean("gamerules.rules.doFireTick", false);
            plugin.getConfig().set("gamerules.rules.doFireTick", enabled);
            plugin.getConfig().set("gamerules.rules.fire_spread_radius_around_player", enabled ? 128 : 0);
            plugin.saveConfig();
        } else if (slot == 2) {
            if (plugin.getConfig().getBoolean("gamerules.enabled", true)) player.performCommand("godwar gamerule apply");
            else plugin.messages().send(player, "&eAktifkan dulu opsi penerapan gamerule.");
        }
        if (path != null) toggle(path);
    }

    private void handlePickaxeUnlock(int slot, ClickType click) {
        if (slot == 10) {
            changePickaxeUnlockSeconds("core.pickaxe-unlock.wooden-seconds", click);
        } else if (slot == 11) {
            changePickaxeUnlockSeconds("core.pickaxe-unlock.stone-seconds", click);
        } else if (slot == 12) {
            changePickaxeUnlockSeconds("core.pickaxe-unlock.iron-seconds", click);
        } else if (slot == 13) {
            changePickaxeUnlockSeconds("core.pickaxe-unlock.diamond-seconds", click);
        } else if (slot == 16) {
            changePickaxeUnlockSeconds("core.explosion-unlock-seconds", click);
        }
    }

    private void handleDisplay(Player player, int slot, ClickType click) {
        if (slot == 0) {
            toggle("ui.resource-pack.enabled");
        } else if (slot == 2) {
            toggle("abilities.effects.enabled");
        } else if (slot == 3) {
            toggle("abilities.effects.particles");
        } else if (slot == 10) {
            toggle("scoreboard.enabled");
            gameManager.refreshAllPlayerDisplays();
        } else if (slot == 11) {
            toggle("scoreboard.team-prefixes");
            gameManager.refreshAllPlayerDisplays();
        } else if (slot == 12) {
            toggle("game.ability-roll-message");
        } else if (slot == 13) {
            toggle("abilities.messages.enabled");
        } else if (slot == 14) {
            toggle("abilities.effects.sounds");
        } else if (slot == 15) {
            toggle("abilities.messages.success");
        } else if (slot == 16) {
            toggle("abilities.messages.failure");
        } else if (slot == 17) {
            toggle("abilities.messages.timer");
        } else if (slot == 18) {
            toggle("game.killtime-bossbar");
            gameManager.refreshGameTimerBar();
        } else if (slot == 19) {
            toggle("abilities.effects.objects");
        } else if (slot == 20) {
            toggle("abilities.effects.animations");
        } else if (slot == 21) {
            toggle("abilities.effects.action-bar");
        } else if (slot == 22) {
            toggle("abilities.messages.compact");
        }
    }

    private void handleCombat(Player player, int slot, ClickType click) {
        if (slot == 10) {
            toggle("game.friendly-fire");
            gameManager.reloadSettings();
        } else if (slot == 11) {
            toggle("game.ignore-bed");
        } else if (slot == 12) {
            cycleEliminatedPlayerAction(click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT ? -1 : 1);
        } else if (slot == 14) {
            if (click == ClickType.RIGHT) changeUrfCooldownPercent(5);
            else if (click == ClickType.SHIFT_RIGHT) changeUrfCooldownPercent(-5);
            else toggle("game.urf.enabled");
            gameManager.refreshAllPlayerDisplays();
        } else if (slot == 19) {
            changeKilltimeSeconds(click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT ? -60 : -10);
        } else if (slot == 21) {
            changeKilltimeSeconds(click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT ? 60 : 10);
        } else if (slot == 22) {
            cycleKilltimeMode();
        } else if (slot == 23) {
            switchView(player, SettingsView.WORLD_RULES);
        }
    }

    private void handleGambling(Player player, int slot, ClickType click) {
        if (slot == 10) {
            toggle("gambling.enabled");
            gameManager.refreshAllPlayerDisplays();
        } else if (slot == 12) {
            changeInt("gambling.cost.cobblestone", -1, 1, 2304);
        } else if (slot == 14) {
            changeInt("gambling.cost.cobblestone", 1, 1, 2304);
        } else if (slot == 15) {
            switchView(player, SettingsView.GAMBLING_NORMAL);
        } else if (slot == 17) {
            plugin.reloadConfig();
            plugin.removeLegacyTajjaGamblingRewards();
            plugin.messages().send(player, "&aPengaturan hadiah judi dimuat ulang.");
        }
    }

    private void handleRewardChance(Player player, String path, int slot, ClickType click) {
        int size = plugin.getConfig().getMapList(path).size();
        int page = rewardPage(player, size);
        if (slot == 22 || slot == 23) {
            int pages = rewardPageCount(size);
            rewardPages.put(player.getUniqueId(), (page + (slot == 22 ? pages - 1 : 1)) % pages);
            return;
        }
        if (slot < 0 || slot >= REWARDS_PER_PAGE) {
            return;
        }
        int index = page * REWARDS_PER_PAGE + slot;
        if (index >= size) {
            if (isRewardItemClick(click)) {
                addRewardItemFromHand(player, path);
            } else {
                plugin.messages().send(player, "&eSlot hadiah kosong. Pegang item lalu tekan Q atau klik tengah untuk menambahkan.");
            }
            return;
        }
        if (isRewardItemClick(click)) {
            changeRewardItemFromHand(player, path, index);
            return;
        }
        int delta = 0;
        if (click == ClickType.LEFT) {
            delta = 1;
        } else if (click == ClickType.RIGHT) {
            delta = -1;
        } else if (click == ClickType.SHIFT_LEFT) {
            delta = 5;
        } else if (click == ClickType.SHIFT_RIGHT) {
            delta = -5;
        }
        if (delta != 0) {
            changeRewardChance(path, index, delta);
        }
    }

    private SettingsView currentView(Player player) {
        SettingsView view = openViews.get(player.getUniqueId());
        return view == null ? SettingsView.MAIN : view;
    }

    private void switchView(Player player, SettingsView view) {
        openViews.put(player.getUniqueId(), view);
    }

    private SettingsView backView(SettingsView view) {
        if (view == SettingsView.STOP_CONFIRM) return SettingsView.GAME;
        if (view == SettingsView.GAMBLING_NORMAL) {
            return SettingsView.GAMBLING;
        }
        if (view == SettingsView.PICKAXE_UNLOCK) {
            return SettingsView.WORLD_CORE;
        }
        if (view == SettingsView.TEAM_DETAIL) {
            return SettingsView.TEAM;
        }
        return SettingsView.MAIN;
    }

    private void reopen(final Player player, final SettingsView view) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            final UUID uuid = player.getUniqueId();
            if (player.isOnline() && openViewers.contains(uuid) && currentView(player) == view) {
                refreshingViewers.add(uuid);
                open(player, view);
                Bukkit.getScheduler().runTask(plugin, () -> refreshingViewers.remove(uuid));
            }
        });
    }

    private void fill(Inventory inventory, SettingsView view, Player player) {
        GuiTheme.frame(inventory);
        Inventory content = Bukkit.createInventory(null, 27);
        if (view == SettingsView.STOP_CONFIRM) {
            content.setItem(10, item("REDSTONE_BLOCK", "REDSTONE_BLOCK", 1, (short) 0,
                ChatColor.RED + "Akhiri Game", ChatColor.GRAY + "Klik kiri untuk mengakhiri game.",
                ChatColor.GRAY + "Kemampuan dan catatan progres akan dibersihkan."));
            content.setItem(16, item("EMERALD_BLOCK", "EMERALD_BLOCK", 1, (short) 0,
                ChatColor.GREEN + "Lanjutkan Game", ChatColor.GRAY + "Game tetap berjalan meski jendela ditutup."));
        } else if (view == SettingsView.MAIN) {
            fillMain(content);
        } else if (view == SettingsView.GAME) {
            fillGame(content);
        } else if (view == SettingsView.TEAM) {
            fillTeam(content, player);
        } else if (view == SettingsView.TEAM_DETAIL) {
            fillTeamDetail(content, player);
        } else if (view == SettingsView.WORLD) {
            fillWorld(content, player);
        } else if (view == SettingsView.WORLD_CORE) {
            fillWorldCore(content);
        } else if (view == SettingsView.WORLD_RULES) {
            fillWorldRules(content);
        } else if (view == SettingsView.PICKAXE_UNLOCK) {
            fillPickaxeUnlock(content);
        } else if (view == SettingsView.DISPLAY) {
            fillDisplay(content);
        } else if (view == SettingsView.COMBAT) {
            fillCombat(content);
        } else if (view == SettingsView.GAMBLING) {
            fillGambling(content);
        } else if (view == SettingsView.GAMBLING_NORMAL) {
            fillRewardChance(content, "gambling.rewards.normal", "judi", player);
        }
        applyControlIcons(content, view);
        int[] slots = ChestLayout.settings(view);
        for (int logical = 0; logical < content.getSize(); logical++) {
            ItemStack entry = content.getItem(logical);
            if (entry == null) continue;
            if (slots[logical] < 0) throw new IllegalStateException("Unmapped GUI control: " + view + "/" + logical);
            inventory.setItem(slots[logical], entry);
        }
        String shortcut = null;
        for (SettingsPage page : SettingsPage.values()) {
            if (page.view == view) shortcut = "/gw gui " + page.id();
        }
        if (view == SettingsView.TEAM_DETAIL && selectedTeam(player) != null) shortcut = "/gw gui team " + selectedTeam(player).id();
        inventory.setItem(4, GuiTheme.icon(GuiTheme.item("BOOK", "BOOK", (short) 0,
            ChatColor.AQUA + "" + ChatColor.BOLD + breadcrumb(view),
            ChatColor.GRAY + pageGuide(view),
            ChatColor.GRAY + "Perubahan tersimpan otomatis. Cek deskripsi tiap opsi untuk kapan berlakunya.",
            ChatColor.YELLOW + (shortcut == null ? "Arahkan kursor ke opsi yang ingin diubah." : "Buka langsung: " + shortcut)), GuiIcon.SETTINGS));
        inventory.setItem(HOME_SLOT, GuiTheme.icon(GuiTheme.item("COMPASS", "COMPASS", (short) 0,
            ChatColor.AQUA + "Beranda Pengaturan", ChatColor.GRAY + "Buka 8 kategori pengaturan dan item awal"), GuiIcon.HOME));
        int helpSlot = view == SettingsView.MAIN ? 46 : HELP_SLOT;
        inventory.setItem(helpSlot, GuiTheme.icon(GuiTheme.item("BOOK", "BOOK", (short) 0,
            ChatColor.YELLOW + "Di mana pengaturan ini?", ChatColor.GRAY + pageGuide(view),
            ChatColor.GRAY + "Klik: panduan lokasi pengaturan di chat"), GuiIcon.HELP));
        if (view != SettingsView.MAIN) {
            inventory.setItem(BACK_SLOT, backItem());
        }
        inventory.setItem(CLOSE_SLOT, closeItem());
        GuiTheme.painted(player, inventory, plugin, 4, HOME_SLOT, helpSlot, CLOSE_SLOT);
        if (view == SettingsView.MAIN) {
            GuiTheme.painted(player, inventory, plugin, 48, 50);
            GuiTheme.captioned(player, inventory, plugin, 10, 12, 14, 16, 28, 30, 32, 34);
        } else {
            GuiTheme.painted(player, inventory, plugin, BACK_SLOT);
        }
        GuiTheme.present(player, inventory, plugin);
    }

    private String breadcrumb(SettingsView view) {
        if (view == SettingsView.MAIN) return "Beranda Pengaturan";
        String title = ChatColor.stripColor(view.title).replace("Pengaturan ", "");
        SettingsView parent = backView(view);
        return "Pengaturan > " + (parent == SettingsView.MAIN ? "" : ChatColor.stripColor(parent.title).replace("Pengaturan ", "") + " > ") + title;
    }

    private void applyControlIcons(Inventory content, SettingsView view) {
        switch (view) {
            case STOP_CONFIRM:
                iconSlots(content, GuiIcon.STOP, 10);
                iconSlots(content, GuiIcon.CANCEL, 16);
                break;
            case GAME:
                iconSlots(content, GuiIcon.MINUS, 0, 5, 15);
                iconSlots(content, GuiIcon.PLUS, 2, 7, 17);
                iconSlots(content, GuiIcon.INFO, 4);
                iconSlots(content, GuiIcon.PLAY, 18);
                iconSlots(content, GuiIcon.STOP, 20);
                iconSlots(content, GuiIcon.TEAM, 21);
                break;
            case TEAM:
                iconSlots(content, GuiIcon.PREVIOUS, TEAM_PREV_SLOT);
                iconSlots(content, GuiIcon.NEXT, TEAM_NEXT_SLOT);
                iconSlots(content, GuiIcon.PLUS, TEAM_ADD_SLOT);
                break;
            case WORLD:
                iconSlots(content, GuiIcon.MINUS, 5);
                iconSlots(content, GuiIcon.PLUS, 7);
                iconSlots(content, GuiIcon.PREVIOUS, 9);
                iconSlots(content, GuiIcon.NEXT, 11);
                iconSlots(content, GuiIcon.MAP, 18);
                iconSlots(content, GuiIcon.HELP, 19);
                break;
            case WORLD_CORE:
                iconSlots(content, GuiIcon.CORE, 18);
                break;
            case COMBAT:
                iconSlots(content, GuiIcon.MINUS, 19);
                iconSlots(content, GuiIcon.PLUS, 21);
                break;
            case GAMBLING:
                iconSlots(content, plugin.getConfig().getBoolean("gambling.enabled", true) ? GuiIcon.TOGGLE_ON : GuiIcon.TOGGLE_OFF, 10);
                iconSlots(content, GuiIcon.MINUS, 12);
                iconSlots(content, GuiIcon.COIN, 13);
                iconSlots(content, GuiIcon.PLUS, 14);
                iconSlots(content, GuiIcon.REWARDS, 15);
                iconSlots(content, GuiIcon.REFRESH, 17);
                break;
            default: break;
        }
    }

    private void iconSlots(Inventory inventory, GuiIcon icon, int... slots) {
        for (int slot : slots) inventory.setItem(slot, GuiTheme.icon(inventory.getItem(slot), icon));
    }

    private String pageGuide(SettingsView view) {
        switch (view) {
            case MAIN: return "Mulai di Jalannya Game · aturan tempur di Tempur/Respawn · tekstur di Tampilan/Efek";
            case GAME: return "Persiapan dan pemberian item awal · URF dan kill time ada di Tempur/Respawn.";
            case COMBAT: return "Atur URF, kill time, team kill, respawn, dan eliminasi di sini.";
            case TEAM: case TEAM_DETAIL: return "Pilih tim, lalu daftarkan nama, warna, spawn, dan jantung.";
            case WORLD: return "Pilih world, reset, waktu, kesulitan, spawn alami · aturan detail ada di Gamerule World";
            case WORLD_CORE: case PICKAXE_UNLOCK: return "Syarat penghancuran jantung dan waktu proteksi · pendaftaran lokasi jantung ada di pengaturan tim";
            case WORLD_RULES: return "Item saat mati, regenerasi alami, waktu, cuaca · tekan Terapkan Sekarang setelah mengubah.";
            case DISPLAY: return "Tekstur menu, efek kemampuan, pesan chat · URF dan kill time ada di Tempur/Respawn";
            case GAMBLING: case GAMBLING_NORMAL: return "Atur status judi, harga, hadiah, dan peluang di sini.";
            case STOP_CONFIRM: return "Konfirmasi terakhir sebelum mengakhiri game.";
            default: return "Arahkan kursor ke opsi untuk melihat penjelasan dan cara pakainya.";
        }
    }

    private ItemStack readinessItem() {
        ArrayList<String> lines = new ArrayList<String>();
        for (String line : gameManager.startChecklist()) lines.add(ChatColor.GRAY + line);
        lines.add("");
        lines.add(ChatColor.YELLOW + "Klik: daftarkan spawn dan jantung tim");
        return GuiTheme.item("BOOK", "BOOK", (short) 0, ChatColor.AQUA + "Persiapan Awal",
            lines.toArray(new String[0]));
    }

    private void fillMain(Inventory inventory) {
        inventory.setItem(4, readinessItem());
        inventory.setItem(10, categoryItem(GuiIcon.GAME, "EMERALD_BLOCK", "Jalannya Game",
            ChatColor.GRAY + "Syarat mulai, pemberian item, mulai/akhiri",
            ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(11, categoryItem(GuiIcon.TEAM, "WHITE_WOOL", "Tim / Registrasi",
            ChatColor.GRAY + "Pembagian tim, warna, spawn, jantung",
            ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(12, categoryItem(GuiIcon.WORLD, "GRASS_BLOCK", "world",
            ChatColor.GRAY + "Waktu mulai, kesulitan, world game",
            ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(13, categoryItem(GuiIcon.CORE, "DIAMOND_BLOCK", "Proteksi Jantung",
            ChatColor.GRAY + "Syarat hancur, waktu proteksi pickaxe·ledakan",
            ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(14, categoryItem(GuiIcon.COMBAT, "IRON_SWORD", "Tempur / Respawn",
            ChatColor.GRAY + "URF, kill time, team kill, respawn·eliminasi", ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(15, categoryItem(GuiIcon.DISPLAY, "ITEM_FRAME", "Tampilan / Efek",
            ChatColor.GRAY + "Tekstur menu, pesan, efek kemampuan",
            ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(16, categoryItem(GuiIcon.GAMBLING, "GOLD_INGOT", "judi",
            ChatColor.GRAY + "Judi aktif, harga, pengaturan hadiah",
            ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(17, categoryItem(GuiIcon.WORLD, "COMMAND_BLOCK", "Gamerule World",
            ChatColor.GRAY + "Item saat mati, waktu·cuaca, tampilan koordinat", ChatColor.DARK_GRAY + "Klik untuk membuka"));
        inventory.setItem(23, categoryItem(GuiIcon.ITEMS, "CHEST", "Edit Item Awal",
            ChatColor.GRAY + "Masukkan item yang dibagikan saat game dimulai.", ChatColor.YELLOW + "Buka langsung: /gw gui items"));
        inventory.setItem(24, GuiTheme.icon(item("BOOK", "BOOK", 1, (short) 0,
            ChatColor.YELLOW + "Muat ulang konfigurasi",
            ChatColor.GRAY + "Tekan jika kamu mengedit config.yml secara manual."), GuiIcon.REFRESH));
    }

    private void fillGame(Inventory inventory) {
        inventory.setItem(4, readinessItem());
        FileConfiguration config = plugin.getConfig();
        inventory.setItem(0, item("REDSTONE_TORCH", "REDSTONE_TORCH_ON", 1, (short) 0,
            ChatColor.RED + "Min. Pemain -1",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.min-players", 2)));
        inventory.setItem(1, item("PLAYER_HEAD", "SKULL_ITEM", config.getInt("game.min-players", 2), (short) 3,
            ChatColor.YELLOW + "Min. Pemain untuk Mulai",
            ChatColor.GRAY + "Peserta: " + ChatColor.YELLOW + participantCount()));
        inventory.setItem(2, item("TORCH", "TORCH", 1, (short) 0,
            ChatColor.GREEN + "Min. Pemain +1",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.min-players", 2)));
        inventory.setItem(5, item("REDSTONE_TORCH", "REDSTONE_TORCH_ON", 1, (short) 0,
            ChatColor.RED + "Reroll -1",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.ability-reroll-count", 1) + " kali"));
        inventory.setItem(6, item("NETHER_STAR", "NETHER_STAR", Math.max(1, config.getInt("game.ability-reroll-count", 1)), (short) 0,
            ChatColor.YELLOW + "Jumlah Reroll Kemampuan",
            ChatColor.GRAY + "Jumlah pemakaian /gw no",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.ability-reroll-count", 1) + " kali"));
        inventory.setItem(7, item("TORCH", "TORCH", 1, (short) 0,
            ChatColor.GREEN + "Reroll +1",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.ability-reroll-count", 1) + " kali"));

        inventory.setItem(9, toggleItem("game.clear-inventory", "Kosongkan inventori saat mulai", "CHEST"));
        inventory.setItem(10, toggleItem("game.give-skyblock-items", "Beri item awal", "ICE",
            ChatColor.GRAY + "Klik kanan: buka item awal"));
        inventory.setItem(11, toggleItem("game.fast-start", "Mulai cepat", "SUGAR"));
        inventory.setItem(12, toggleItem("game.select-right", "Kesempatan reroll kemampuan", "NETHER_STAR"));
        inventory.setItem(13, toggleItem("game.auto-balance-teams", "Tim otomatis saat mulai", "COMPASS"));
        inventory.setItem(14, toggleItem("game.allow-mid-join", "Izinkan join di tengah", "ENDER_PEARL"));
        inventory.setItem(15, item("REDSTONE_TORCH", "REDSTONE_TORCH_ON", 1, (short) 0,
            ChatColor.RED + "Jeda Mulai -1 detik",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.skip-ready-countdown-seconds", 5) + " detik"));
        inventory.setItem(16, item("WATCH", "WATCH", Math.max(1, config.getInt("game.skip-ready-countdown-seconds", 5)), (short) 0,
            ChatColor.YELLOW + "Jeda setelah kemampuan dikonfirmasi",
            ChatColor.GRAY + "Jika semua sudah konfirmasi, game mulai setelah waktu ini.",
            ChatColor.GRAY + "Waktu yang sama berlaku untuk /gw skip.",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.skip-ready-countdown-seconds", 5) + " detik"));
        inventory.setItem(17, item("TORCH", "TORCH", 1, (short) 0,
            ChatColor.GREEN + "Jeda Mulai +1 detik",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + config.getInt("game.skip-ready-countdown-seconds", 5) + " detik"));

        inventory.setItem(18, item("EMERALD_BLOCK", "EMERALD_BLOCK", 1, (short) 0,
            ChatColor.GREEN + "Mulai game",
            ChatColor.GRAY + "/gw start"));
        inventory.setItem(19, toggleItem("game.reveal-abilities-on-end", "Ungkap kemampuan setelah game", "ENCHANTED_BOOK"));
        inventory.setItem(20, item("REDSTONE_BLOCK", "REDSTONE_BLOCK", 1, (short) 0,
            ChatColor.RED + "Akhiri game",
            ChatColor.GRAY + "Klik untuk membuka layar konfirmasi pengakhiran."));
        inventory.setItem(21, item("COMPASS", "COMPASS", 1, (short) 0,
            ChatColor.AQUA + "Tim Otomatis",
            ChatColor.GRAY + "/gw autoteam"));
        inventory.setItem(22, toggleItem("game.remove-entities", "Bersihkan entitas saat mulai", "ROTTEN_FLESH",
            ChatColor.GRAY + "Diterapkan di tahap persiapan game."));
    }

    private void fillTeam(Inventory inventory, Player player) {
        GodTeam[] teams = GodTeam.values();
        int page = clampedTeamPage(player, teams.length);
        int start = page * TEAMS_PER_PAGE;
        int end = Math.min(teams.length, start + TEAMS_PER_PAGE);
        String pageText = (page + 1) + "/" + (lastTeamPage() + 1);
        String rangeText = teams.length == 0 ? "Tidak ada tim" : (start + 1) + "-" + end + "/" + teams.length;
        for (int i = start; i < end; i++) {
            GodTeam team = teams[i];
            inventory.setItem(TEAM_LIST_SLOTS[i - start], teamListItem(team));
        }
        inventory.setItem(TEAM_PREV_SLOT, item("ARROW", "ARROW", 1, (short) 0,
            ChatColor.AQUA + "Halaman Tim Sebelumnya",
            ChatColor.GRAY + "Halaman sekarang: " + ChatColor.YELLOW + pageText,
            ChatColor.GRAY + "Tim ditampilkan: " + ChatColor.WHITE + rangeText,
            ChatColor.DARK_GRAY + "Dari halaman pertama, pindah ke halaman terakhir"));
        inventory.setItem(TEAM_NEXT_SLOT, item("ARROW", "ARROW", 1, (short) 0,
            ChatColor.AQUA + "Halaman Tim Berikutnya",
            ChatColor.GRAY + "Halaman sekarang: " + ChatColor.YELLOW + pageText,
            ChatColor.GRAY + "Tim ditampilkan: " + ChatColor.WHITE + rangeText,
            ChatColor.DARK_GRAY + "Dari halaman terakhir, pindah ke halaman pertama"));
        inventory.setItem(TEAM_ADD_SLOT, item("EMERALD", "EMERALD", 1, (short) 0,
            ChatColor.GREEN + "Tambah Tim",
            ChatColor.GRAY + "Buat tim baru. Nama dan warna juga bisa diubah."));
    }

    private void fillTeamDetail(Inventory inventory, Player player) {
        GodTeam team = selectedTeam(player);
        if (team == null) {
            inventory.setItem(13, item("BARRIER", "BARRIER", 1, (short) 0,
                ChatColor.RED + "Tidak ada tim terpilih",
                ChatColor.GRAY + "Kembali lalu pilih tim lagi."));
            return;
        }
        inventory.setItem(4, teamSummaryItem(team));
        inventory.setItem(10, teamColorItem(team));
        inventory.setItem(12, teamSpawnItem(team));
        inventory.setItem(13, teamNameItem(team));
        inventory.setItem(14, teamTempleItem(team));
        inventory.setItem(16, teamEnabledItem(team));
    }

    private void fillWorld(Inventory inventory, Player player) {
        FileConfiguration config = plugin.getConfig();
        inventory.setItem(0, sectionItem("Pengaturan Awal World", (short) 3,
            ChatColor.GRAY + "Berlaku ke semua world saat game mulai"));
        inventory.setItem(1, toggleItem("world.autosave", "Simpan otomatis server", "BOOK"));
        inventory.setItem(2, toggleItem("world.spawn-animals", "Spawn hewan", "WHEAT"));
        inventory.setItem(3, toggleItem("world.spawn-monsters", "Spawn monster", "BONE"));

        inventory.setItem(5, item("REDSTONE_TORCH", "REDSTONE_TORCH_ON", 1, (short) 0,
            ChatColor.RED + "Waktu Mulai -1000",
            ChatColor.GRAY + "Shift klik: -6000",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + worldTimeText(config.getInt("world.start-time", 6000))));
        inventory.setItem(6, worldStartTimeItem(player));
        inventory.setItem(7, item("TORCH", "TORCH", 1, (short) 0,
            ChatColor.GREEN + "Waktu Mulai +1000",
            ChatColor.GRAY + "Shift klik: +6000",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + worldTimeText(config.getInt("world.start-time", 6000))));

        inventory.setItem(9, item("ARROW", "ARROW", 1, (short) 0,
            ChatColor.AQUA + "Kesulitan Sebelumnya",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + configuredWorldDifficulty().name()));
        inventory.setItem(10, worldDifficultyItem());
        inventory.setItem(11, item("ARROW", "ARROW", 1, (short) 0,
            ChatColor.AQUA + "Kesulitan Berikutnya",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + configuredWorldDifficulty().name()));

        inventory.setItem(13, toggleItem("world.reset-game-world-on-stop", "Reset otomatis world game", "ENDER_CHEST",
            ChatColor.GRAY + "Saat game berakhir, world dikembalikan ke kondisi sebelum mulai."));
        inventory.setItem(15, gameWorldSetItem(player));
        inventory.setItem(16, gameWorldClearItem());
        inventory.setItem(18, item("MAP", "MAP", 1, (short) 0,
            ChatColor.YELLOW + "Lihat Daftar World",
            ChatColor.GRAY + "Cek world yang tersedia dan lobby."));
        inventory.setItem(19, item("PAPER", "PAPER", 1, (short) 0,
            ChatColor.YELLOW + "Bantuan World",
            ChatColor.GRAY + "Cek perintah buat, backup, dan hapus world."));
    }

    private void fillWorldCore(Inventory inventory) {
        inventory.setItem(9, GuiTheme.icon(sectionItem("Syarat Jantung Hancur", (short) 11,
            ChatColor.GRAY + "Tim tereliminasi jika Jantung Diamond timmu hancur.",
            ChatColor.GRAY + "Pendaftaran spawn dan lokasi jantung ada di Pengaturan > Tim"), GuiIcon.CORE));
        inventory.setItem(10, toggleItem("core.protect-diamond-from-explosion", "Proteksi ledakan Core", "DIAMOND_BLOCK"));
        inventory.setItem(11, toggleItem("core.forbid-diamond-pickaxe", "Larang Diamond Pickaxe", "DIAMOND_PICKAXE"));
        inventory.setItem(12, toggleItem("core.require-empty-hand", "Hancurkan Core dengan tangan kosong", "BARRIER"));

        inventory.setItem(18, coreProtectionMenuItem());
    }

    private void fillWorldRules(Inventory inventory) {
        inventory.setItem(0, toggleItem("gamerules.enabled", "Aktifkan penerapan gamerule", "COMMAND_BLOCK",
            ChatColor.GRAY + "Diperlukan untuk penerapan otomatis saat mulai dan Terapkan Sekarang."));
        inventory.setItem(1, toggleItem("gamerules.restore-on-stop", "Pulihkan gamerule lama saat berhenti", "REDSTONE_COMPARATOR"));
        inventory.setItem(2, GuiTheme.icon(item("EMERALD_BLOCK", "EMERALD_BLOCK", 1, (short) 0,
            ChatColor.GREEN + "Terapkan ke Semua World Sekarang", ChatColor.GRAY + "Menerapkan gamerule tersimpan ke semua world.",
            ChatColor.YELLOW + "/gw gamerule apply"), GuiIcon.CONFIRM));
        inventory.setItem(3, toggleItem("gamerules.rules.locatorBar", "Bar lokasi pemain", "COMPASS",
            ChatColor.GRAY + "Menampilkan lokasi di dekat bar XP pada server yang mendukung."));
        inventory.setItem(10, toggleItem("gamerules.rules.keepInventory", "Simpan item saat mati", "CHEST"));
        inventory.setItem(11, toggleItem("gamerules.rules.doImmediateRespawn", "Respawn instan tanpa layar kematian", "TOTEM_OF_UNDYING"));
        inventory.setItem(12, toggleItem("gamerules.rules.naturalRegeneration", "Regenerasi HP lewat lapar", "GOLDEN_APPLE"));
        inventory.setItem(13, toggleItem("gamerules.rules.doDaylightCycle", "Siklus siang-malam", "CLOCK"));
        inventory.setItem(14, toggleItem("gamerules.rules.doWeatherCycle", "Perubahan cuaca otomatis", "WATER_BUCKET"));
        inventory.setItem(15, toggleItem("gamerules.rules.doFireTick", "Api menyebar", "FLINT_AND_STEEL",
            ChatColor.GRAY + "Juga mengubah jangkauan api menyebar di server terbaru."));
        inventory.setItem(18, GuiTheme.heading("Kapan berlaku?",
            "Perubahan tersimpan otomatis. Terapkan sekarang atau saat game berikutnya mulai."));
    }

    private void fillPickaxeUnlock(Inventory inventory) {
        inventory.setItem(4, sectionItem("Pengaturan Proteksi Core", (short) 6,
            ChatColor.GRAY + "Kapan proteksi core dibuka setelah game mulai"));
        inventory.setItem(10, pickaxeUnlockItem("WOODEN_PICKAXE", "WOOD_PICKAXE", "Wooden Pickaxe", "core.pickaxe-unlock.wooden-seconds"));
        inventory.setItem(11, pickaxeUnlockItem("STONE_PICKAXE", "STONE_PICKAXE", "Stone Pickaxe", "core.pickaxe-unlock.stone-seconds"));
        inventory.setItem(12, pickaxeUnlockItem("IRON_PICKAXE", "IRON_PICKAXE", "Iron Pickaxe", "core.pickaxe-unlock.iron-seconds"));
        inventory.setItem(13, pickaxeUnlockItem("DIAMOND_PICKAXE", "DIAMOND_PICKAXE", "Diamond Pickaxe", "core.pickaxe-unlock.diamond-seconds"));
        inventory.setItem(16, explosionUnlockItem());
    }

    private void fillDisplay(Inventory inventory) {
        boolean packConfigured = plugin.getConfig().getBoolean("abilities.effects.resource-pack.enabled", true);
        inventory.setItem(0, toggleItem("ui.resource-pack.enabled", "Latar / Ikon Menu", "PAINTING",
            ChatColor.GRAY + "Berlaku di menu pemain yang menerima pack."));
        inventory.setItem(1, GuiTheme.icon(item("BOOK", "BOOK", 1, (short) 0,
            ChatColor.AQUA + "Panduan Texture Pack",
            ChatColor.GRAY + "Alamat pack: " + (packConfigured ? ChatColor.GREEN + "Sudah diatur" : ChatColor.YELLOW + "Belum diatur"),
            ChatColor.GRAY + "config.yml > abilities.effects.resource-pack",
            ChatColor.GRAY + "url: auto menghubungkan pack sesuai versi dari GitHub.",
            ChatColor.GRAY + "Jika pack ditolak, ikon bawaan ditampilkan."), GuiIcon.HELP));
        inventory.setItem(2, toggleItem("abilities.effects.enabled", "Efek visual·suara kemampuan", "FIREWORK_ROCKET"));
        inventory.setItem(3, toggleItem("abilities.effects.particles", "Partikel kemampuan", "BLAZE_POWDER"));
        inventory.setItem(10, toggleItem("scoreboard.enabled", "Aktifkan info scoreboard", "ITEM_FRAME"));
        inventory.setItem(11, toggleItem("scoreboard.team-prefixes", "Tampilkan tim di depan nama", "NAME_TAG"));
        inventory.setItem(12, toggleItem("game.ability-roll-message", "Info pembagian kemampuan", "PAPER"));
        inventory.setItem(13, toggleItem("abilities.messages.enabled", "Pesan info kemampuan", "BOOK"));
        inventory.setItem(14, toggleItem("abilities.effects.sounds", "Suara efek kemampuan", "NOTE_BLOCK"));
        inventory.setItem(15, toggleItem("abilities.messages.success", "Pesan kemampuan berhasil", "INK_SACK"));
        inventory.setItem(16, toggleItem("abilities.messages.failure", "Pesan kemampuan gagal/terbatas", "REDSTONE"));
        inventory.setItem(17, toggleItem("abilities.messages.timer", "Chat timer kemampuan", "WATCH"));
        inventory.setItem(18, toggleItem("game.killtime-bossbar", "Bossbar kill time", "WATCH"));
        inventory.setItem(19, toggleItem("abilities.effects.objects", "Objek 3D kemampuan", "ARMOR_STAND"));
        inventory.setItem(20, toggleItem("abilities.effects.animations", "Gerakan objek kemampuan", "FEATHER"));
        inventory.setItem(21, toggleItem("abilities.effects.action-bar", "Info action bar kemampuan", "PAPER"));
        inventory.setItem(22, toggleItem("abilities.messages.compact", "Info tempur ringkas", "FEATHER",
            ChatColor.GRAY + "Pengisian, mode, buff penting, serta awal dan akhir efek tetap ditampilkan.",
            ChatColor.GRAY + "Hanya pemicu berulang, pasif, dan hitung mundur per detik yang dilewati."));
    }

    private void fillCombat(Inventory inventory) {
        FileConfiguration config = plugin.getConfig();
        inventory.setItem(10, toggleItem("game.friendly-fire", "Izinkan team kill", "IRON_SWORD"));
        inventory.setItem(11, toggleItem("game.ignore-bed", "Respawn di spawn tim, bukan kasur", "BED"));
        inventory.setItem(12, eliminatedPlayerActionItem(config));
        inventory.setItem(14, GuiTheme.icon(urfItem(), GuiIcon.COMBAT));
        inventory.setItem(19, item("REDSTONE_TORCH", "REDSTONE_TORCH_ON", 1, (short) 0,
            ChatColor.RED + "Kill Time -10 detik",
            ChatColor.GRAY + "Shift klik: -60 detik",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + durationText(config.getInt("game.killtime-seconds", 300))));
        inventory.setItem(20, killtimeSecondsItem(config));
        inventory.setItem(21, item("TORCH", "TORCH", 1, (short) 0,
            ChatColor.GREEN + "Kill Time +10 detik",
            ChatColor.GRAY + "Shift klik: +60 detik",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + durationText(config.getInt("game.killtime-seconds", 300))));
        inventory.setItem(22, killtimeModeItem());
        inventory.setItem(23, categoryItem(GuiIcon.WORLD, "COMMAND_BLOCK", "Item saat mati·respawn instan",
            ChatColor.GRAY + "Bisa diubah di Gamerule World.", ChatColor.YELLOW + "Klik: buka Gamerule World"));
    }

    private void fillGambling(Inventory inventory) {
        FileConfiguration config = plugin.getConfig();
        int cost = Math.max(1, config.getInt("gambling.cost.cobblestone", 32));
        inventory.setItem(10, gamblingItem(config));
        inventory.setItem(12, item("REDSTONE_TORCH", "REDSTONE_TORCH_ON", 1, (short) 0,
            ChatColor.RED + "Harga Judi -1",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + "Cobblestone " + cost + " buah"));
        inventory.setItem(13, item("COBBLESTONE", "COBBLESTONE", 1, (short) 0,
            ChatColor.YELLOW + "Harga sekali tarik",
            ChatColor.GRAY + "Cobblestone " + ChatColor.WHITE + cost + " buah",
            ChatColor.GRAY + "Ubah dengan tombol − / + di kedua sisi."));
        inventory.setItem(14, item("TORCH", "TORCH", 1, (short) 0,
            ChatColor.GREEN + "Harga Judi +1",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + "Cobblestone " + cost + " buah"));
        inventory.setItem(15, item("DIAMOND", "DIAMOND", 1, (short) 0,
            ChatColor.AQUA + "Edit Hadiah / Peluang",
            ChatColor.GRAY + "Hadiah: " + ChatColor.WHITE + config.getMapList("gambling.rewards.normal").size() + " buah",
            ChatColor.GRAY + "Klik: ubah peluang dan item tiap hadiah"));
        inventory.setItem(17, item("BOOK", "BOOK", 1, (short) 0,
            ChatColor.YELLOW + "Muat Ulang Pengaturan Hadiah",
            ChatColor.GRAY + "Tekan jika kamu mengedit config.yml secara manual."));
    }

    private void fillRewardChance(Inventory inventory, String path, String title, Player player) {
        List<Map<?, ?>> rewards = plugin.getConfig().getMapList(path);
        int total = totalChance(path);
        int page = rewardPage(player, rewards.size());
        int start = page * REWARDS_PER_PAGE;
        int limit = Math.min(REWARDS_PER_PAGE, rewards.size() - start);
        for (int i = 0; i < limit; i++) {
            inventory.setItem(i, rewardItem(path, rewards.get(start + i), start + i, total));
        }
        if (limit < REWARDS_PER_PAGE) {
            inventory.setItem(limit, GuiTheme.icon(addRewardItem(rewards.size()), GuiIcon.PLUS));
        }
        inventory.setItem(21, GuiTheme.icon(item("PAPER", "PAPER", 1, (short) 0,
            ChatColor.YELLOW + title + " Edit Hadiah · " + (page + 1) + "/" + rewardPageCount(rewards.size()),
            ChatColor.GRAY + "Makin tinggi bobot, makin sering keluar.",
            ChatColor.GRAY + "Peluang = bobot hadiah / total bobot",
            ChatColor.GRAY + "Total bobot: " + ChatColor.WHITE + total,
            ChatColor.GRAY + "Ubah pesan kemenangan:",
            ChatColor.YELLOW + "/gw gamblereward " + rewardType(path) + " <nomor> message <pesan>"), GuiIcon.INFO));
        inventory.setItem(22, GuiTheme.icon(item("ARROW", "ARROW", 1, (short) 0,
            ChatColor.AQUA + "Halaman Hadiah Sebelumnya", ChatColor.GRAY + "Halaman " + (page + 1) + "/" + rewardPageCount(rewards.size())), GuiIcon.PREVIOUS));
        inventory.setItem(23, GuiTheme.icon(item("ARROW", "ARROW", 1, (short) 0,
            ChatColor.AQUA + "Halaman Hadiah Berikutnya", ChatColor.GRAY + "Di halaman terakhir kamu bisa menambah hadiah."), GuiIcon.NEXT));
    }

    private int rewardPageCount(int size) {
        // Keep one extra slot for adding a reward, including when a page is full.
        return Math.max(1, size / REWARDS_PER_PAGE + 1);
    }

    private int rewardPage(Player player, int size) {
        Integer value = rewardPages.get(player.getUniqueId());
        return value == null ? 0 : Math.max(0, Math.min(rewardPageCount(size) - 1, value));
    }

    private ItemStack urfItem() {
        boolean enabled = plugin.getConfig().getBoolean("game.urf.enabled", false);
        ChatColor color = enabled ? ChatColor.GREEN : ChatColor.RED;
        int percent = plugin.abilities().urfCooldownPercent();
        return item("BLAZE_POWDER", "BLAZE_POWDER", 1, (short) 0,
            color + "Mode URF: " + (enabled ? "aktif" : "mati"),
            ChatColor.GRAY + "Pengurangan cooldown kemampuan: " + ChatColor.YELLOW + percent + "%",
            ChatColor.GRAY + "Klik kiri: aktifkan/nonaktifkan URF",
            ChatColor.GRAY + "Klik kanan: pengurangan +5%",
            ChatColor.GRAY + "Shift+klik kanan: pengurangan -5%");
    }

    private ItemStack killtimeSecondsItem(FileConfiguration config) {
        int seconds = Math.max(0, config.getInt("game.killtime-seconds", 300));
        return item("WATCH", "WATCH", Math.max(1, Math.min(64, seconds <= 0 ? 1 : seconds / 10)), (short) 0,
            ChatColor.YELLOW + "Durasi Proteksi Kill Time",
            ChatColor.GRAY + "Setelah mulai, " + gameManager.killtimeMode().displayName() + " berlangsung selama durasi ini",
            ChatColor.GRAY + "Saat ini: " + ChatColor.YELLOW + durationText(seconds),
            ChatColor.GRAY + "Tombol kiri/kanan: per 10 detik",
            ChatColor.GRAY + "Shift klik: per 60 detik");
    }

    private ItemStack killtimeModeItem() {
        KilltimeMode mode = gameManager.killtimeMode();
        return item(mode == KilltimeMode.CORE_ONLY ? "DIAMOND_BLOCK" : "IRON_SWORD", "IRON_SWORD", 1, (short) 0,
            ChatColor.YELLOW + "Mode kill time: " + ChatColor.WHITE + mode.displayName(),
            ChatColor.GRAY + (mode == KilltimeMode.CORE_ONLY
                ? "Bertarung boleh, hanya jantung yang dilindungi." : "Pemain tidak bisa saling memberi damage."),
            ChatColor.AQUA + "Klik: ganti mode proteksi");
    }

    private ItemStack gamblingItem(FileConfiguration config) {
        boolean enabled = config.getBoolean("gambling.enabled", true);
        ChatColor color = enabled ? ChatColor.GREEN : ChatColor.RED;
        int cost = Math.max(1, config.getInt("gambling.cost.cobblestone", 32));
        int rewards = config.getMapList("gambling.rewards.normal").size();
        return item("GOLD_INGOT", "GOLD_INGOT", 1, (short) 0,
            color + "Judi diizinkan: " + (enabled ? "aktif" : "mati"),
            ChatColor.GRAY + "Harga: " + ChatColor.YELLOW + "Cobblestone " + cost + " buah",
            ChatColor.GRAY + "Hadiah: " + ChatColor.WHITE + rewards + " buah",
            ChatColor.YELLOW + "Klik: " + (enabled ? "matikan" : "nyalakan"));
    }

    private ItemStack eliminatedPlayerActionItem(FileConfiguration config) {
        String action = normalizedEliminatedPlayerAction(config);
        return item(eliminatedPlayerActionIcon(action), "ENDER_PEARL", 1, (short) 0,
            ChatColor.YELLOW + "Setelah tereliminasi: " + ChatColor.WHITE + eliminatedPlayerActionLabel(action),
            ChatColor.GRAY + ("kick".equals(action) ? "Pemain tereliminasi dikeluarkan dari server."
                : "midjoin".equals(action) ? "Jika tersisa 2 tim atau lebih, dipindah ke tim lain."
                : "none".equals(action) ? "Tim, lokasi, dan mode game dibiarkan." : "Diubah ke mode spectator."),
            ChatColor.YELLOW + "Klik kiri: berikutnya · klik kanan: sebelumnya");
    }

    private String eliminatedPlayerActionIcon(String action) {
        if ("kick".equals(action)) {
            return "BARRIER";
        }
        if ("midjoin".equals(action)) {
            return "ENDER_PEARL";
        }
        if ("none".equals(action)) {
            return "PAPER";
        }
        return "SPYGLASS";
    }

    private ItemStack teamListItem(GodTeam team) {
        ChatColor color = gameManager.teamColor(team);
        boolean enabled = gameManager.isTeamEnabled(team);
        boolean spawnConfigured = (gameManager.spawns().get(team) != null && gameManager.spawns().get(team).toLocation() != null);
        boolean templeConfigured = (gameManager.temples().get(team) != null && gameManager.temples().get(team).toLocation() != null);
        ChatColor enabledColor = enabled ? ChatColor.GREEN : ChatColor.RED;
        ChatColor spawnColor = spawnConfigured ? ChatColor.GREEN : ChatColor.RED;
        ChatColor templeColor = templeConfigured ? ChatColor.GREEN : ChatColor.RED;
        ChatColor titleColor = enabled ? color : ChatColor.DARK_GRAY;
        return item(teamWoolMaterial(team), "WOOL", 1, teamWoolData(team),
            titleColor + gameManager.teamDisplayName(team) + ChatColor.YELLOW + " ",
            ChatColor.GRAY + "Status ikut: " + enabledColor + (enabled ? "Aktif" : "Nonaktif"),
            ChatColor.GRAY + "Anggota: " + ChatColor.WHITE + teamMemberCount(team) + " orang",
            ChatColor.GRAY + "Spawn: " + spawnColor + (spawnConfigured ? "Sudah diatur" : "Perlu didaftarkan atau world dimuat")
                + ChatColor.GRAY + " / Jantung: " + templeColor + (templeConfigured ? "Sudah diatur" : "Perlu didaftarkan atau world dimuat"),
            ChatColor.DARK_GRAY + "Klik untuk membuka pengaturan tim");
    }

    private ItemStack teamSummaryItem(GodTeam team) {
        ChatColor color = gameManager.teamColor(team);
        boolean enabled = gameManager.isTeamEnabled(team);
        boolean spawnConfigured = (gameManager.spawns().get(team) != null && gameManager.spawns().get(team).toLocation() != null);
        boolean templeConfigured = (gameManager.temples().get(team) != null && gameManager.temples().get(team).toLocation() != null);
        ChatColor enabledColor = enabled ? ChatColor.GREEN : ChatColor.RED;
        ChatColor spawnColor = spawnConfigured ? ChatColor.GREEN : ChatColor.RED;
        ChatColor templeColor = templeConfigured ? ChatColor.GREEN : ChatColor.RED;
        ChatColor titleColor = enabled ? color : ChatColor.DARK_GRAY;
        return item(teamWoolMaterial(team), "WOOL", 1, teamWoolData(team),
            titleColor + gameManager.teamDisplayName(team) + ChatColor.YELLOW + " · Info Dasar Tim",
            ChatColor.GRAY + "Status ikut: " + enabledColor + (enabled ? "Aktif" : "Nonaktif"),
            ChatColor.GRAY + "Anggota: " + ChatColor.WHITE + teamMemberCount(team) + " orang",
            ChatColor.GRAY + "Spawn: " + spawnColor + (spawnConfigured ? "Sudah diatur" : "Perlu didaftarkan atau world dimuat")
                + ChatColor.GRAY + " / Jantung: " + templeColor + (templeConfigured ? "Sudah diatur" : "Perlu didaftarkan atau world dimuat"),
            ChatColor.GRAY + "Warna saat ini: " + color + colorLabel(color));
    }

    private ItemStack teamColorItem(GodTeam team) {
        ChatColor color = gameManager.teamColor(team);
        boolean enabled = gameManager.isTeamEnabled(team);
        ChatColor titleColor = enabled ? color : ChatColor.DARK_GRAY;
        return item(teamWoolMaterial(team), "WOOL", 1, teamWoolData(team),
            titleColor + gameManager.teamDisplayName(team) + ChatColor.YELLOW + " · Warna Tim",
            ChatColor.GRAY + "Warna saat ini: " + color + colorLabel(color),
            ChatColor.GRAY + "Klik kiri: warna berikutnya",
            ChatColor.GRAY + "Klik kanan: warna sebelumnya",
            ChatColor.RED + "Shift+klik kanan: hapus tim kustom tanpa anggota");
    }

    private ItemStack teamNameItem(GodTeam team) {
        return item("NAME_TAG", "NAME_TAG", 1, (short) 0,
            ChatColor.YELLOW + gameManager.teamDisplayName(team) + ChatColor.GOLD + " · Nama Tim",
            ChatColor.GRAY + "Klik, lalu ketik nama baru di chat.",
            ChatColor.GRAY + "Untuk kembali, ketik " + ChatColor.WHITE + "batal" + ChatColor.GRAY + ".");
    }

    private ItemStack teamSpawnItem(GodTeam team) {
        boolean configured = (gameManager.spawns().get(team) != null && gameManager.spawns().get(team).toLocation() != null);
        boolean enabled = gameManager.isTeamEnabled(team);
        ChatColor stateColor = configured ? ChatColor.GREEN : ChatColor.RED;
        ChatColor titleColor = enabled ? stateColor : ChatColor.DARK_GRAY;
        ChatColor enabledColor = enabled ? ChatColor.GREEN : ChatColor.RED;
        return item("BED", "BED", 1, (short) 0,
            titleColor + gameManager.teamDisplayName(team) + " · Spawn Tim",
            ChatColor.GRAY + "Status: " + stateColor + (configured ? "Sudah diatur" : "Perlu didaftarkan atau world dimuat"),
            ChatColor.YELLOW + "Klik: daftarkan posisimu sebagai spawn");
    }

    private ItemStack teamTempleItem(GodTeam team) {
        boolean configured = (gameManager.temples().get(team) != null && gameManager.temples().get(team).toLocation() != null);
        boolean enabled = gameManager.isTeamEnabled(team);
        ChatColor stateColor = configured ? ChatColor.GREEN : ChatColor.RED;
        ChatColor titleColor = enabled ? stateColor : ChatColor.DARK_GRAY;
        ChatColor enabledColor = enabled ? ChatColor.GREEN : ChatColor.RED;
        return item("DIAMOND_BLOCK", "DIAMOND_BLOCK", 1, (short) 0,
            titleColor + gameManager.teamDisplayName(team) + " · Jantung Diamond Tim",
            ChatColor.GRAY + "Status: " + stateColor + (configured ? "Sudah diatur" : "Perlu didaftarkan atau world dimuat"),
            ChatColor.YELLOW + "Klik: daftarkan blok diamond yang kamu lihat sebagai jantung");
    }

    private ItemStack teamEnabledItem(GodTeam team) {
        boolean enabled = gameManager.isTeamEnabled(team);
        ChatColor stateColor = enabled ? ChatColor.GREEN : ChatColor.RED;
        return item(enabled ? "LIME_DYE" : "GRAY_DYE", enabled ? "INK_SACK" : "INK_SACK", 1, enabled ? (short) 10 : (short) 8,
            stateColor + gameManager.teamDisplayName(team) + " · Tim " + (enabled ? "Aktif" : "Nonaktif"),
            ChatColor.GRAY + "Anggota saat ini: " + ChatColor.WHITE + teamMemberCount(team) + " orang",
            ChatColor.GRAY + "Jika dimatikan, tim dikeluarkan dari pembagian otomatis dan keikutsertaan game.",
            ChatColor.RED + "Anggota yang sudah ditugaskan juga keluar dari tim.",
            ChatColor.YELLOW + "Klik: " + (enabled ? "Nonaktifkan keikutsertaan" : "Aktifkan keikutsertaan"));
    }

    private ItemStack toggleItem(String path, String title, String icon) {
        return toggleItem(path, title, icon, new String[0]);
    }

    private ItemStack toggleItem(String path, String title, String icon, String... extraLore) {
        boolean enabled = plugin.getConfig().getBoolean(path, defaultToggleValue(path));
        ChatColor color = enabled ? ChatColor.GREEN : ChatColor.RED;
        List<String> lore = new ArrayList<String>();
        lore.add(ChatColor.GRAY + "Saat ini: " + color + (enabled ? "aktif" : "mati"));
        if (extraLore != null) {
            lore.addAll(Arrays.asList(extraLore));
        }
        lore.add(ChatColor.YELLOW + "Klik → " + (enabled ? "matikan" : "nyalakan"));
        return GuiTheme.icon(item(icon, icon, 1, (short) 0,
            ChatColor.WHITE + title,
            lore.toArray(new String[lore.size()])), enabled ? GuiIcon.TOGGLE_ON : GuiIcon.TOGGLE_OFF);
    }

    private ItemStack categoryItem(GuiIcon model, String icon, String title, String... lore) {
        return GuiTheme.icon(item(icon, icon, 1, (short) 0, ChatColor.AQUA + "" + ChatColor.BOLD + title, lore), model);
    }

    private ItemStack sectionItem(String title, short damage, String... lore) {
        return item("LIGHT_BLUE_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", 1, damage,
            ChatColor.AQUA + "■ " + title, lore);
    }

    private ItemStack backItem() {
        return GuiTheme.icon(item("ARROW", "ARROW", 1, (short) 0,
            ChatColor.AQUA + "Kembali",
            ChatColor.GRAY + "Kembali ke layar pengaturan sebelumnya."), GuiIcon.BACK);
    }

    private ItemStack closeItem() {
        return GuiTheme.close();
    }

    private void toggle(String path) {
        FileConfiguration config = plugin.getConfig();
        config.set(path, !config.getBoolean(path, defaultToggleValue(path)));
        plugin.saveConfig();
    }

    private void cycleEliminatedPlayerAction(int delta) {
        String[] actions = new String[] {"spectator", "kick", "midjoin", "none"};
        String current = normalizedEliminatedPlayerAction(plugin.getConfig());
        int index = 0;
        for (int i = 0; i < actions.length; i++) {
            if (actions[i].equals(current)) {
                index = i;
                break;
            }
        }
        int next = (index + delta) % actions.length;
        if (next < 0) {
            next += actions.length;
        }
        plugin.getConfig().set("game.eliminated-player-action", actions[next]);
        plugin.saveConfig();
    }

    private String normalizedEliminatedPlayerAction(FileConfiguration config) {
        String action = config.getString("game.eliminated-player-action", "spectator");
        if (action == null) {
            return "spectator";
        }
        action = action.toLowerCase().trim();
        if ("kick".equals(action) || "midjoin".equals(action) || "none".equals(action) || "spectator".equals(action)) {
            return action;
        }
        return "spectator";
    }

    private String eliminatedPlayerActionLabel(String action) {
        if ("kick".equals(action)) {
            return "Kick";
        }
        if ("midjoin".equals(action)) {
            return "Auto join di tengah";
        }
        if ("none".equals(action)) {
            return "Biarkan saja";
        }
        return "tonton";
    }

    private boolean defaultToggleValue(String path) {
        return path != null && (path.startsWith("abilities.messages.") || path.startsWith("abilities.effects.")
            || TRUE_DEFAULT_TOGGLES.contains(path));
    }

    private void changeInt(String path, int delta, int min, int max) {
        FileConfiguration config = plugin.getConfig();
        int value = config.getInt(path, min);
        value = Math.max(min, Math.min(max, value + delta));
        config.set(path, value);
        plugin.saveConfig();
    }

    private void changeKilltimeSeconds(int delta) {
        changeInt("game.killtime-seconds", delta, 0, 7200);
        gameManager.refreshGameTimerBar();
        gameManager.refreshAllPlayerDisplays();
    }

    private void cycleKilltimeMode() {
        KilltimeMode current = gameManager.killtimeMode();
        KilltimeMode next = current == KilltimeMode.PLAYER_COMBAT ? KilltimeMode.CORE_ONLY : KilltimeMode.PLAYER_COMBAT;
        plugin.getConfig().set("game.killtime-mode", next.configValue());
        plugin.saveConfig();
        gameManager.refreshGameTimerBar();
        gameManager.refreshAllPlayerDisplays();
    }

    private void changeWorldStartTime(int delta) {
        FileConfiguration config = plugin.getConfig();
        int current = config.getInt("world.start-time", 6000);
        int next = (current + delta) % 24000;
        if (next < 0) {
            next += 24000;
        }
        config.set("world.start-time", next);
        plugin.saveConfig();
    }

    private void cycleWorldDifficulty(int delta) {
        Difficulty[] difficulties = new Difficulty[] {
            Difficulty.PEACEFUL,
            Difficulty.EASY,
            Difficulty.NORMAL,
            Difficulty.HARD
        };
        Difficulty current = configuredWorldDifficulty();
        int index = 1;
        for (int i = 0; i < difficulties.length; i++) {
            if (difficulties[i] == current) {
                index = i;
                break;
            }
        }
        int next = (index + delta) % difficulties.length;
        if (next < 0) {
            next += difficulties.length;
        }
        plugin.getConfig().set("world.difficulty", difficulties[next].name());
        plugin.saveConfig();
    }

    private Difficulty configuredWorldDifficulty() {
        String value = plugin.getConfig().getString("world.difficulty", "EASY");
        if (value != null) {
            try {
                return Difficulty.valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                return Difficulty.EASY;
            }
        }
        return Difficulty.EASY;
    }

    private void setGameWorldToCurrent(Player player) {
        World world = player.getWorld();
        org.bukkit.Location lobby = gameManager.lobbyLocation();
        if (lobby != null && lobby.getWorld() != null && lobby.getWorld().equals(world)) {
            plugin.messages().send(player, "&cLobby tidak bisa ditetapkan sebagai world game.");
            return;
        }
        plugin.getConfig().set("world.game-world", world.getName());
        plugin.saveConfig();
        gameManager.reloadSettings();
        plugin.messages().send(player, "&aWorld saat ini ditetapkan sebagai world game: &f" + world.getName());
    }

    private void changePickaxeUnlockSeconds(String path, ClickType click) {
        int delta = 0;
        if (click == ClickType.LEFT) {
            delta = 60;
        } else if (click == ClickType.RIGHT) {
            delta = -60;
        } else if (click == ClickType.SHIFT_LEFT) {
            delta = 300;
        } else if (click == ClickType.SHIFT_RIGHT) {
            delta = -300;
        } else if (click == ClickType.MIDDLE) {
            plugin.getConfig().set(path, -1);
            plugin.saveConfig();
            return;
        }
        if (delta != 0) {
            FileConfiguration config = plugin.getConfig();
            int current = config.getInt(path, -1);
            int value = current < 0 && delta > 0 ? delta : current + delta;
            config.set(path, Math.max(-1, Math.min(7200, value)));
            plugin.saveConfig();
        }
    }

    private ItemStack pickaxeUnlockItem(String modernMaterial, String legacyMaterial, String title, String path) {
        int seconds = plugin.getConfig().getInt(path, -1);
        ChatColor color = seconds < 0 ? ChatColor.RED : ChatColor.GREEN;
        return item(modernMaterial, legacyMaterial, 1, (short) 0,
            color + title + " · Waktu izin: " + pickaxeUnlockText(seconds),
            ChatColor.GRAY + "Waktu yang harus ditunggu sejak game mulai.",
            ChatColor.GRAY + "Klik kiri +1 menit / klik kanan -1 menit",
            ChatColor.GRAY + "Tahan Shift untuk ubah per 5 menit.",
            ChatColor.GRAY + "Klik tengah: proteksi terus");
    }

    private ItemStack explosionUnlockItem() {
        int seconds = plugin.getConfig().getInt("core.explosion-unlock-seconds", -1);
        ChatColor color = seconds < 0 ? ChatColor.RED : ChatColor.GREEN;
        return item("TNT", "TNT", 1, (short) 0,
            color + "Waktu izin ledakan Core: " + pickaxeUnlockText(seconds),
            ChatColor.GRAY + "Waktu untuk melepas proteksi ledakan setelah mulai.",
            ChatColor.GRAY + "Berlaku saat proteksi ledakan aktif.",
            ChatColor.GRAY + "Klik kiri +1 menit / klik kanan -1 menit",
            ChatColor.GRAY + "Tahan Shift untuk ubah per 5 menit.",
            ChatColor.GRAY + "Klik tengah: proteksi terus");
    }

    private ItemStack coreProtectionMenuItem() {
        return item("DIAMOND_BLOCK", "DIAMOND_BLOCK", 1, (short) 0,
            ChatColor.YELLOW + "Pengaturan Proteksi Core",
            ChatColor.GRAY + "Tentukan kapan jantung bisa dihancurkan dengan pickaxe dan ledakan.",
            ChatColor.YELLOW + "Klik: atur waktu proteksi");
    }

    private String pickaxeUnlockText(int seconds) {
        if (seconds < 0) {
            return "Tidak dilepas";
        }
        if (seconds == 0) {
            return "Langsung";
        }
        return durationText(seconds);
    }

    private String durationText(int seconds) {
        if (seconds < 0) {
            return "Tidak dilepas";
        }
        if (seconds == 0) {
            return "0 detik";
        }
        int minutes = seconds / 60;
        int remain = seconds % 60;
        if (minutes <= 0) {
            return remain + " detik";
        }
        if (remain == 0) {
            return minutes + "menit";
        }
        return minutes + " menit " + remain + " detik";
    }

    private ItemStack worldStartTimeItem(Player player) {
        int time = plugin.getConfig().getInt("world.start-time", 6000);
        return item("WATCH", "WATCH", Math.max(1, Math.min(64, time / 1000 + 1)), (short) 0,
            ChatColor.YELLOW + "Waktu World Saat Game Mulai",
            ChatColor.GRAY + "Pengaturan saat ini: " + ChatColor.WHITE + worldTimeText(time),
            ChatColor.GRAY + "Klik: simpan sebagai waktu world saat ini",
            ChatColor.GRAY + "Waktu world saat ini: " + ChatColor.AQUA + worldTimeText((int) (player.getWorld().getTime() % 24000L)));
    }

    private ItemStack worldDifficultyItem() {
        Difficulty difficulty = configuredWorldDifficulty();
        return item(difficultyMaterial(difficulty), "IRON_SWORD", 1, (short) 0,
            ChatColor.YELLOW + "Kesulitan saat mulai: " + ChatColor.WHITE + difficulty.name(),
            ChatColor.GRAY + "Klik kiri: kesulitan berikutnya",
            ChatColor.GRAY + "Klik kanan: kesulitan sebelumnya",
            ChatColor.GRAY + "Diterapkan ke semua world saat game mulai.");
    }

    private ItemStack gameWorldSetItem(Player player) {
        String configured = plugin.getConfig().getString("world.game-world", "");
        String current = configured == null || configured.trim().length() == 0 ? "Belum diatur" : configured;
        boolean currentWorldSelected = player.getWorld().getName().equalsIgnoreCase(current);
        ChatColor color = currentWorldSelected ? ChatColor.GREEN : ChatColor.YELLOW;
        return item("COMPASS", "COMPASS", 1, (short) 0,
            color + "Tetapkan World Ini sebagai World Game",
            ChatColor.GRAY + "Lokasi saat ini: " + ChatColor.WHITE + player.getWorld().getName(),
            ChatColor.GRAY + "World game yang ditetapkan: " + ChatColor.AQUA + current,
            ChatColor.GRAY + "Jika reset otomatis aktif, world ini dipulihkan setelah game berakhir.");
    }

    private ItemStack gameWorldClearItem() {
        String configured = plugin.getConfig().getString("world.game-world", "");
        boolean empty = configured == null || configured.trim().length() == 0;
        return item("BARRIER", "BARRIER", 1, (short) 0,
            (empty ? ChatColor.RED : ChatColor.YELLOW) + "Lepas Penetapan World Game",
            ChatColor.GRAY + "Saat ini: " + ChatColor.WHITE + (empty ? "Belum diatur" : configured),
            ChatColor.GRAY + "Jika dilepas, reset otomatis world juga berhenti.");
    }

    private String difficultyMaterial(Difficulty difficulty) {
        if (difficulty == Difficulty.PEACEFUL) {
            return "POPPY";
        }
        if (difficulty == Difficulty.NORMAL) {
            return "IRON_SWORD";
        }
        if (difficulty == Difficulty.HARD) {
            return "NETHERITE_SWORD";
        }
        return "STONE_SWORD";
    }

    private String worldTimeText(int time) {
        int normalized = time % 24000;
        if (normalized < 0) {
            normalized += 24000;
        }
        String phase;
        if (normalized < 6000) {
            phase = "Pagi";
        } else if (normalized < 12000) {
            phase = "Siang";
        } else if (normalized < 18000) {
            phase = "Sore";
        } else {
            phase = "Malam";
        }
        return normalized + " tick (" + phase + ")";
    }

    private void changeRewardChance(String path, int index, int delta) {
        FileConfiguration config = plugin.getConfig();
        List<Map<?, ?>> source = config.getMapList(path);
        if (index < 0 || index >= source.size()) {
            return;
        }
        List<Map<String, Object>> updated = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < source.size(); i++) {
            Map<String, Object> copied = copyReward(source.get(i));
            if (i == index) {
                int current = intValue(copied.get("chance"), 0);
                copied.put("chance", Math.max(0, current + delta));
            }
            updated.add(copied);
        }
        config.set(path, updated);
        plugin.saveConfig();
    }

    private void changeRewardItemFromHand(Player player, String path, int index) {
        ItemStack item = player.getItemInHand();
        if (item == null || item.getType() == Material.AIR || item.getAmount() <= 0) {
            plugin.messages().send(player, "&cKamu tidak memegang item.");
            return;
        }
        changeRewardItem(path, index, item);
        plugin.messages().send(player, "&aItem hadiah judi #" + (index + 1) + " diganti dengan item di tanganmu.");
    }

    private void addRewardItemFromHand(Player player, String path) {
        ItemStack item = player.getItemInHand();
        if (item == null || item.getType() == Material.AIR || item.getAmount() <= 0) {
            plugin.messages().send(player, "&cKamu tidak memegang item.");
            return;
        }
        int index = addRewardItem(path, item);
        plugin.messages().send(player, "&aItem hadiah judi #" + (index + 1) + " ditambahkan dari item di tanganmu.");
    }

    private void changeRewardItem(String path, int index, ItemStack item) {
        FileConfiguration config = plugin.getConfig();
        List<Map<?, ?>> source = config.getMapList(path);
        if (index < 0 || index >= source.size()) {
            return;
        }
        List<Map<String, Object>> updated = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < source.size(); i++) {
            Map<String, Object> copied = copyReward(source.get(i));
            if (i == index) {
                ItemStack saved = item.clone();
                copied.put("item", saved);
                copied.put("material", saved.getType().name());
                copied.put("amount", saved.getAmount());
                copied.remove("legacy-material");
            }
            updated.add(copied);
        }
        config.set(path, updated);
        plugin.saveConfig();
    }

    private int addRewardItem(String path, ItemStack item) {
        FileConfiguration config = plugin.getConfig();
        List<Map<?, ?>> source = config.getMapList(path);
        List<Map<String, Object>> updated = new ArrayList<Map<String, Object>>();
        for (Map<?, ?> reward : source) {
            updated.add(copyReward(reward));
        }
        ItemStack saved = item.clone();
        Map<String, Object> reward = new LinkedHashMap<String, Object>();
        reward.put("chance", 1);
        reward.put("item", saved);
        reward.put("material", saved.getType().name());
        reward.put("amount", saved.getAmount());
        reward.put("message", "&aKamu menang hadiah judi!");
        updated.add(reward);
        config.set(path, updated);
        plugin.saveConfig();
        return updated.size() - 1;
    }

    private boolean isRewardItemClick(ClickType click) {
        return click == ClickType.MIDDLE || click == ClickType.DROP || click == ClickType.CONTROL_DROP;
    }

    private Map<String, Object> copyReward(Map<?, ?> source) {
        Map<String, Object> copied = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (entry.getKey() != null) {
                copied.put(entry.getKey().toString(), entry.getValue());
            }
        }
        return copied;
    }

    private void changeUrfCooldownPercent(int delta) {
        plugin.abilities().setUrfCooldownPercent(plugin.abilities().urfCooldownPercent() + delta);
    }

    private GodTeam teamAt(Player player, int slot) {
        int slotIndex = teamListSlotIndex(slot);
        if (slotIndex < 0) {
            return null;
        }
        int index = currentTeamPage(player) * TEAMS_PER_PAGE + slotIndex;
        GodTeam[] teams = GodTeam.values();
        return index >= 0 && index < teams.length ? teams[index] : null;
    }

    private GodTeam selectedTeam(Player player) {
        return GodTeam.parse(selectedTeamIds.get(player.getUniqueId()));
    }

    private boolean isTeamListSlot(int slot) {
        return teamListSlotIndex(slot) >= 0;
    }

    private int teamListSlotIndex(int slot) {
        for (int i = 0; i < TEAM_LIST_SLOTS.length; i++) {
            if (TEAM_LIST_SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private void changeTeamPage(Player player, int delta) {
        setTeamPage(player, currentTeamPage(player) + delta);
    }

    private void setTeamPage(Player player, int page) {
        int max = lastTeamPage();
        int next = page;
        if (next < 0) {
            next = max;
        } else if (next > max) {
            next = 0;
        }
        teamPages.put(player.getUniqueId(), next);
    }

    private int currentTeamPage(Player player) {
        Integer page = teamPages.get(player.getUniqueId());
        return page == null ? 0 : Math.max(0, Math.min(lastTeamPage(), page.intValue()));
    }

    private int clampedTeamPage(Player player, int teamCount) {
        int max = Math.max(0, (Math.max(1, teamCount) - 1) / TEAMS_PER_PAGE);
        int page = currentTeamPage(player);
        if (page > max) {
            page = max;
            teamPages.put(player.getUniqueId(), page);
        }
        return page;
    }

    private int lastTeamPage() {
        return Math.max(0, (Math.max(1, GodTeam.values().length) - 1) / TEAMS_PER_PAGE);
    }

    private void removeTeam(Player player, GodTeam team) {
        if (teamMemberCount(team) > 0) {
            plugin.messages().send(player, "&cTim yang masih punya anggota tidak bisa dihapus. Lepaskan dulu pembagian timnya.");
            return;
        }
        if (!GodTeam.remove(plugin.getConfig(), team)) {
            plugin.messages().send(player, "&cTim bawaan tidak bisa dihapus, dan minimal harus tersisa 2 tim.");
            return;
        }
        plugin.getConfig().set("spawns." + team.id(), null);
        plugin.getConfig().set("temples." + team.id(), null);
        plugin.saveConfig();
        gameManager.reloadSettings();
        setTeamPage(player, currentTeamPage(player));
        plugin.messages().send(player, "&a" + team.defaultDisplayName() + " – tim berhasil dihapus.");
    }

    private void startTeamRename(Player player, GodTeam team) {
        UUID uuid = player.getUniqueId();
        pendingTeamRenameIds.put(uuid, team.id());
        openViewers.remove(uuid);
        openViews.remove(uuid);
        teamPages.remove(uuid);
        player.closeInventory();
        plugin.messages().send(player, "&eKetik nama tim baru di chat. Untuk membatalkan, ketik &fbatal&e.");
    }

    private void finishTeamRename(Player player, String teamId, String name) {
        GodTeam team = GodTeam.parse(teamId);
        if (team == null) {
            plugin.messages().send(player, "&cTim tidak ditemukan, jadi perubahan nama dibatalkan.");
            return;
        }
        if (("\ucde8\uc18c".equalsIgnoreCase(name) || "batal".equalsIgnoreCase(name)) || "cancel".equalsIgnoreCase(name)) {
            plugin.messages().send(player, "&ePerubahan nama tim dibatalkan.");
        } else if (name.length() == 0 || name.length() > 16) {
            plugin.messages().send(player, "&cNama tim harus 1~16 karakter.");
        } else {
            plugin.getConfig().set("teams." + team.id() + ".display-name", name);
            plugin.saveConfig();
            gameManager.reloadSettings();
            gameManager.refreshAllPlayerDisplays();
            plugin.messages().send(player, "&aNama tim diubah menjadi &f" + name + "&a.");
        }
        if (player.isOnline()) {
            selectedTeamIds.put(player.getUniqueId(), team.id());
            open(player, SettingsView.TEAM_DETAIL);
        }
    }

    private void toggleTeamEnabled(Player player, GodTeam team) {
        boolean enabled = gameManager.isTeamEnabled(team);
        if (enabled && gameManager.activeTeams().size() <= 2) {
            plugin.messages().send(player, "&cMinimal harus ada 2 tim aktif.");
            return;
        }
        int members = teamMemberCount(team);
        plugin.getConfig().set("teams." + team.id() + ".enabled", !enabled);
        plugin.saveConfig();
        gameManager.reloadSettings();
        if (enabled && members > 0) {
            plugin.messages().send(player, "&a" + gameManager.teamColoredName(team) + " – tim dinonaktifkan. "
                + "&eAnggota yang sebelumnya ditugaskan: " + members + " orang dikeluarkan dari tim.");
        } else {
            plugin.messages().send(player, "&a" + gameManager.teamColoredName(team) + " – tim berhasil "
                + (!enabled ? "diaktifkan" : "dinonaktifkan") + ".");
        }
    }

    private int teamMemberCount(GodTeam team) {
        int count = 0;
        for (GodTeam assigned : gameManager.teamAssignments().values()) {
            if (team.equals(assigned)) {
                count++;
            }
        }
        return count;
    }

    private void cycleTeamColor(GodTeam team, int direction) {
        ChatColor current = gameManager.teamColor(team);
        int currentIndex = 0;
        for (int i = 0; i < TEAM_COLORS.length; i++) {
            if (TEAM_COLORS[i] == current) {
                currentIndex = i;
                break;
            }
        }
        int nextIndex = (currentIndex + direction) % TEAM_COLORS.length;
        if (nextIndex < 0) {
            nextIndex += TEAM_COLORS.length;
        }
        plugin.getConfig().set("teams." + team.id() + ".color", TEAM_COLORS[nextIndex].name());
        plugin.saveConfig();
    }

    private void setTempleFromTarget(Player player, GodTeam team) {
        Block block = BukkitCompat.getTargetBlock(player, 8);
        if (block == null || block.getType() != Material.DIAMOND_BLOCK) {
            plugin.messages().send(player, "&cBlok yang kamu lihat harus Diamond Block.");
            return;
        }
        if (gameManager.setTemple(team, block)) {
            plugin.messages().send(player, "&a" + gameManager.teamColoredName(team) + " - Jantung Diamond tim berhasil didaftarkan.");
        } else {
            plugin.messages().send(player, "&cBlok ini sudah terdaftar sebagai jantung tim lain. Pilih Diamond Block lain.");
        }
    }

    private String colorLabel(ChatColor color) {
        if (color == ChatColor.RED) return "Merah";
        if (color == ChatColor.BLUE) return "Biru";
        if (color == ChatColor.GREEN) return "Hijau";
        if (color == ChatColor.YELLOW) return "Kuning";
        if (color == ChatColor.AQUA) return "Biru Muda";
        if (color == ChatColor.GOLD) return "Emas";
        if (color == ChatColor.LIGHT_PURPLE) return "Pink";
        if (color == ChatColor.WHITE) return "Putih";
        if (color == ChatColor.GRAY) return "Abu-abu";
        if (color == ChatColor.DARK_RED) return "Merah Tua";
        if (color == ChatColor.DARK_BLUE) return "Biru Tua";
        if (color == ChatColor.DARK_GREEN) return "Hijau Tua";
        if (color == ChatColor.DARK_AQUA) return "Toska";
        if (color == ChatColor.DARK_PURPLE) return "Ungu";
        if (color == ChatColor.DARK_GRAY) return "Abu-abu Tua";
        if (color == ChatColor.BLACK) return "Hitam";
        return color.name();
    }

    private String teamWoolMaterial(GodTeam team) {
        return woolMaterial(gameManager.teamColor(team));
    }

    private short teamWoolData(GodTeam team) {
        return woolData(gameManager.teamColor(team));
    }

    private String woolMaterial(ChatColor color) {
        if (color == ChatColor.RED) return "RED_WOOL";
        if (color == ChatColor.BLUE) return "BLUE_WOOL";
        if (color == ChatColor.GREEN) return "GREEN_WOOL";
        if (color == ChatColor.YELLOW) return "YELLOW_WOOL";
        if (color == ChatColor.AQUA) return "LIGHT_BLUE_WOOL";
        if (color == ChatColor.GOLD) return "ORANGE_WOOL";
        if (color == ChatColor.LIGHT_PURPLE) return "PINK_WOOL";
        if (color == ChatColor.GRAY) return "LIGHT_GRAY_WOOL";
        if (color == ChatColor.DARK_RED) return "RED_WOOL";
        if (color == ChatColor.DARK_BLUE) return "BLUE_WOOL";
        if (color == ChatColor.DARK_GREEN) return "GREEN_WOOL";
        if (color == ChatColor.DARK_AQUA) return "CYAN_WOOL";
        if (color == ChatColor.DARK_PURPLE) return "PURPLE_WOOL";
        if (color == ChatColor.DARK_GRAY) return "GRAY_WOOL";
        if (color == ChatColor.BLACK) return "BLACK_WOOL";
        return "WHITE_WOOL";
    }

    private short woolData(ChatColor color) {
        if (color == ChatColor.RED) return 14;
        if (color == ChatColor.BLUE) return 11;
        if (color == ChatColor.GREEN) return 13;
        if (color == ChatColor.YELLOW) return 4;
        if (color == ChatColor.AQUA) return 3;
        if (color == ChatColor.GOLD) return 1;
        if (color == ChatColor.LIGHT_PURPLE) return 6;
        if (color == ChatColor.GRAY) return 8;
        if (color == ChatColor.DARK_RED) return 14;
        if (color == ChatColor.DARK_BLUE) return 11;
        if (color == ChatColor.DARK_GREEN) return 13;
        if (color == ChatColor.DARK_AQUA) return 9;
        if (color == ChatColor.DARK_PURPLE) return 10;
        if (color == ChatColor.DARK_GRAY) return 7;
        if (color == ChatColor.BLACK) return 15;
        return 0;
    }

    private int participantCount() {
        int count = 0;
        for (Player player : BukkitCompat.onlinePlayers()) {
            if (gameManager.teamOf(player) != null && !gameManager.isObserver(player)) {
                count++;
            }
        }
        return count;
    }

    private ItemStack item(String modernMaterial, String legacyMaterial, int amount, short damage, String name, String... lore) {
        Material material = material(modernMaterial, legacyMaterial);
        ItemStack stack = new ItemStack(material, Math.max(1, Math.min(64, amount)), damage);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES, org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
            if (lore != null && lore.length > 0) {
                meta.setLore(GuiText.wrap(Arrays.asList(lore)));
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack rewardItem(String path, Map<?, ?> reward, int index, int totalChance) {
        ItemStack preview = rewardStack(reward);
        int amount = reward.get("item") instanceof ItemStack ? Math.max(1, preview.getAmount())
            : Math.max(1, intValue(reward.get("amount"), 1));
        int chance = Math.max(0, intValue(reward.get("chance"), 0));
        int percent = totalChance <= 0 ? 0 : (int) Math.round((chance * 100.0D) / totalChance);
        return displayItem(preview, amount,
            ChatColor.YELLOW + rewardName(reward, index),
            ChatColor.GRAY + "Peluang menang: sekitar " + ChatColor.AQUA + percent + "%" + ChatColor.GRAY + " · bobot " + chance,
            ChatColor.GRAY + "Jumlah: " + ChatColor.WHITE + amount + " buah",
            ChatColor.GRAY + "Klik kiri +1 / klik kanan -1",
            ChatColor.GRAY + "Tahan Shift untuk ubah per 5.",
            ChatColor.GRAY + "Q/klik tengah: ganti dengan item di tangan");
    }

    private ItemStack addRewardItem(int index) {
        return item("CHEST", "CHEST", 1, (short) 0,
            ChatColor.GREEN + "Tambah Hadiah #" + (index + 1),
            ChatColor.GRAY + "Pegang item, lalu tekan Q di slot ini",
            ChatColor.GRAY + "atau klik tengah untuk menambah hadiah baru",
            ChatColor.GRAY + "Bobot peluang default: " + ChatColor.WHITE + "1");
    }

    private String rewardType(String path) {
        return "normal";
    }

    private ItemStack rewardStack(Map<?, ?> reward) {
        Object configuredItem = reward.get("item");
        if (configuredItem instanceof ItemStack) {
            ItemStack stack = ((ItemStack) configuredItem).clone();
            return stack.getType() == Material.AIR ? new ItemStack(Material.CHEST) : stack;
        }
        String modern = stringValue(reward.get("material"), "CHEST");
        String legacy = stringValue(reward.get("legacy-material"), modern);
        return new ItemStack(material(modern, legacy));
    }

    private ItemStack displayItem(ItemStack base, int amount, String name, String... lore) {
        ItemStack stack = base == null ? new ItemStack(Material.CHEST) : base.clone();
        stack.setAmount(Math.max(1, Math.min(64, amount)));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES, org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
            if (lore != null && lore.length > 0) {
                meta.setLore(GuiText.wrap(Arrays.asList(lore)));
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private String rewardName(Map<?, ?> reward, int index) {
        Object message = reward.get("message");
        if (message != null && message.toString().trim().length() > 0) {
            return trim(ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', message.toString())), 22);
        }
        Object messages = reward.get("messages");
        if (messages instanceof Iterable<?>) {
            for (Object line : (Iterable<?>) messages) {
                if (line != null && line.toString().trim().length() > 0) {
                    return trim(ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', line.toString())), 22);
                }
            }
        }
        return "Hadiah " + (index + 1);
    }

    private int totalChance(String path) {
        int total = 0;
        for (Map<?, ?> reward : plugin.getConfig().getMapList(path)) {
            total += Math.max(0, intValue(reward.get("chance"), 0));
        }
        return total;
    }

    private int intValue(Object value, int fallback) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(value.toString());
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    private String stringValue(Object value, String fallback) {
        return value == null ? fallback : value.toString();
    }

    private String trim(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private Material material(String modernName, String legacyName) {
        // Old configuration/control names must remain recognizable without the optional pack.
        if ("WATCH".equals(modernName)) modernName = "CLOCK";
        if ("BED".equals(modernName)) modernName = "RED_BED";
        if ("REDSTONE_COMPARATOR".equals(modernName)) modernName = "COMPARATOR";
        if ("INK_SACK".equals(modernName)) modernName = "INK_SAC";
        Material modern = Material.matchMaterial(modernName);
        if (modern != null) {
            return modern;
        }
        if ("GRASS_BLOCK".equals(legacyName)) legacyName = "GRASS";
        if ("COMMAND_BLOCK".equals(legacyName)) legacyName = "COMMAND";
        if ("WHITE_WOOL".equals(legacyName)) legacyName = "WOOL";
        if ("FIREWORK_ROCKET".equals(legacyName)) legacyName = "FIREWORK";
        if ("TOTEM_OF_UNDYING".equals(legacyName)) legacyName = "TOTEM";
        if ("CLOCK".equals(legacyName)) legacyName = "WATCH";
        Material legacy = Material.matchMaterial(legacyName);
        if (legacy != null) {
            return legacy;
        }
        return Material.STONE;
    }

}
