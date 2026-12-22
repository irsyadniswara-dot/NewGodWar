package kr.newgodwar.gui;

import kr.newgodwar.NewGodWarPlugin;
import kr.newgodwar.ability.AbilityManager;
import kr.newgodwar.ability.api.AbilityDefinition;
import kr.newgodwar.ability.api.AbilityGrade;
import kr.newgodwar.util.InventoryItems;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AbilityGui implements Listener {

    private static final String CURRENT_TITLE = ChatColor.BLACK + "Info Kemampuan";
    private static final String DETAIL_TITLE = ChatColor.BLACK + "Detail Kemampuan";
    private static final String LIST_TITLE = ChatColor.BLACK + "Daftar Kemampuan";
    private static final int CURRENT_SIZE = 45;
    private static final int LIST_SIZE = 54;
    private static final int LIST_PAGE_SIZE = ChestLayout.CATALOG.length;
    private static final int CURRENT_CLOSE_SLOT = 40;
    private static final int LIST_PREVIOUS_SLOT = 48;
    private static final int LIST_PAGE_SLOT = 49;
    private static final int LIST_NEXT_SLOT = 50;
    private static final int LIST_CLOSE_SLOT = 53;

    private final NewGodWarPlugin plugin;
    private final AbilityManager abilityManager;
    private final Set<UUID> openViewers = new HashSet<UUID>();
    private final Map<UUID, Integer> listPages = new HashMap<UUID, Integer>();
    private final Map<UUID, String> listQueries = new HashMap<UUID, String>();

    private final Map<UUID, SearchRequest> searches = new ConcurrentHashMap<UUID, SearchRequest>();
    private final Map<UUID, UUID> currentTargets = new HashMap<UUID, UUID>();
    private final Set<UUID> navigating = new HashSet<UUID>();

    private static final class SearchRequest {
        final int page;
        final String query;
        SearchRequest(int page, String query) { this.page = page; this.query = query; }
    }

    public AbilityGui(NewGodWarPlugin plugin, AbilityManager abilityManager) {
        this.plugin = plugin;
        this.abilityManager = abilityManager;
    }

    public void open(Player viewer, Player target) {
        openCurrent(viewer, target);
    }

    public void openCurrent(Player viewer, Player target) {
        Player shown = target == null ? viewer : target;
        if (!viewer.equals(shown) && !viewer.hasPermission("newgodwar.admin")
            && (plugin.game().teamOf(viewer) == null || !plugin.game().teamOf(viewer).equals(plugin.game().teamOf(shown)))) {
            viewer.closeInventory();
            plugin.messages().send(viewer, "&cKamu hanya bisa melihat kemampuan satu tim denganmu.");
            return;
        }
        searches.remove(viewer.getUniqueId());
        Inventory inventory = Bukkit.createInventory(viewer, CURRENT_SIZE, GuiTheme.title(viewer, plugin, CURRENT_TITLE, CURRENT_SIZE));
        fillCurrent(inventory, viewer, target);
        GuiTheme.painted(viewer, inventory, plugin, 4, 36, CURRENT_CLOSE_SLOT, 44);
        GuiTheme.present(viewer, inventory, plugin);
        viewer.openInventory(inventory);
        openViewers.add(viewer.getUniqueId());
        currentTargets.put(viewer.getUniqueId(), (target == null ? viewer : target).getUniqueId());
    }

    public void openList(Player viewer) {
        openList(viewer, null);
    }

    public void openList(Player viewer, String query) {
        openList(viewer, 1, query);
    }

    private void openList(Player viewer, int page) {
        openList(viewer, page, listQuery(viewer));
    }

    private void openList(Player viewer, int page, String query) {
        searches.remove(viewer.getUniqueId());
        Inventory inventory = Bukkit.createInventory(viewer, LIST_SIZE, GuiTheme.title(viewer, plugin, LIST_TITLE, LIST_SIZE));
        int currentPage = fillList(inventory, viewer, page, query);
        GuiTheme.painted(viewer, inventory, plugin, 4, 47, LIST_CLOSE_SLOT);
        GuiTheme.paintedInfo(viewer, inventory, plugin, 45);
        GuiTheme.present(viewer, inventory, plugin);
        viewer.openInventory(inventory);
        openViewers.add(viewer.getUniqueId());
        listPages.put(viewer.getUniqueId(), currentPage);
        setListQuery(viewer, query);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player) || !isAbilityInventory(event)) {
            return;
        }
        event.setCancelled(true);

        final Player player = (Player) event.getWhoClicked();
        final int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getView().getTopInventory().getSize()) return;
        final String title = event.getView().getTitle();
        final Inventory clickedInventory = event.getView().getTopInventory();
        final boolean rightClick = event.isRightClick(), leftClick = event.isLeftClick();
        // Inventory transitions must happen after the click transaction completes.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !openViewers.contains(player.getUniqueId())
                || player.getOpenInventory().getTopInventory() != clickedInventory) return;
            if ((GuiTitle.matches(LIST_TITLE, title, LIST_SIZE) && slot == LIST_CLOSE_SLOT)
                || (!GuiTitle.matches(LIST_TITLE, title, LIST_SIZE) && slot == CURRENT_CLOSE_SLOT)) {
                player.closeInventory();
                return;
            }

            if (GuiTitle.matches(CURRENT_TITLE, title, CURRENT_SIZE)) {
                if (slot == 36) openList(player);
                if (slot == 44) {
                    UUID targetId = currentTargets.get(player.getUniqueId());
                    Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
                    if (target != null) openCurrent(player, target);
                }
                return;
            }
            if (GuiTitle.matches(DETAIL_TITLE, title, CURRENT_SIZE)) {
                if (slot == 36) openList(player, listPage(player));
                return;
            }
            if (slot == 47) { beginSearch(player); return; }
            if (slot == 46) { openList(player); return; }
            if (slot == LIST_PREVIOUS_SLOT) { openList(player, listPage(player) - 1); return; }
            if (slot == LIST_NEXT_SLOT) { openList(player, listPage(player) + 1); return; }
            AbilityDefinition ability = abilityAtSlot(slot, player);
            if (ability == null) return;
            if (rightClick && player.hasPermission("newgodwar.admin")) {
                abilityManager.toggleBlacklisted(ability.id());
                plugin.messages().send(player, "&a" + ability.name() + ": "
                    + (abilityManager.isBlacklisted(ability) ? "Tidak ikut pengacakan" : "Ikut pengacakan"));
                openList(player, listPage(player));
            } else if (leftClick) {
                openDetail(player, ability);
            }
        });
    }

    private void beginSearch(Player player) {
        SearchRequest request = new SearchRequest(listPage(player), listQuery(player));
        player.closeInventory();
        searches.put(player.getUniqueId(), request);
        plugin.messages().send(player, "&eKetik nama atau ciri kemampuan di chat. Ketik &fbatal&e untuk kembali. (60 detik)");
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (searches.remove(player.getUniqueId(), request) && player.isOnline()) {
                plugin.messages().send(player, "&eWaktu pencarian habis. Cari lagi di Katalog.");
            }
        }, 1200L);
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        SearchRequest request = searches.remove(event.getPlayer().getUniqueId());
        if (request == null) return;
        event.setCancelled(true);
        final String query = event.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!event.getPlayer().isOnline()) return;
            if (("\ucde8\uc18c".equals(query) || "batal".equals(query))) openList(event.getPlayer(), request.page, request.query);
            else openList(event.getPlayer(), query.length() > 64 ? query.substring(0, 64) : query);
        });
    }

    @EventHandler
    public void onOpen(org.bukkit.event.inventory.InventoryOpenEvent event) {
        searches.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        searches.remove(id);
        openViewers.remove(id);
        listPages.remove(id);
        listQueries.remove(id);
        currentTargets.remove(id);
        navigating.remove(id);
    }

    private void openDetail(Player player, AbilityDefinition ability) {
        Inventory inventory = Bukkit.createInventory(player, CURRENT_SIZE, GuiTheme.title(player, plugin, DETAIL_TITLE, CURRENT_SIZE));
        GuiTheme.frame(inventory);
        inventory.setItem(4, GuiTheme.heading(ability.name(), "Katalog menampilkan biaya dasar dan cooldown."));
        inventory.setItem(22, currentAbilityItem(ability));
        if (hasSkill(ability.normalSkill())) inventory.setItem(20, skillItem("LIGHT_BLUE_STAINED_GLASS", (short) 3,
            ChatColor.AQUA + "Kemampuan Biasa", ability.normalSkill(), ability.normalStoneCost(), ability.normalCooldown(), ""));
        if (hasSkill(ability.advancedSkill())) inventory.setItem(24, skillItem("RED_STAINED_GLASS", (short) 14,
            ChatColor.RED + "Kemampuan Lanjutan", ability.advancedSkill(), ability.advancedStoneCost(), ability.advancedCooldown(), ""));
        if (hasSkill(ability.passiveSkill())) inventory.setItem(30, passiveItem(ability));
        inventory.setItem(32, item("PAPER", "PAPER", 1, (short) 0,
            ChatColor.GOLD + "" + ChatColor.BOLD + "Detail",
            ChatColor.GRAY + "ID: " + ChatColor.WHITE + ability.id(),
            ChatColor.GRAY + "Pembuat: " + ChatColor.WHITE + ability.author(),
            ChatColor.GRAY + "Pengacakan: " + (abilityManager.isBlacklisted(ability) ? ChatColor.RED + "Dikecualikan"
                : abilityManager.isEnabled(ability) ? ChatColor.GREEN + "Termasuk" : ChatColor.RED + "Nonaktif")));
        inventory.setItem(36, GuiTheme.item("ARROW", "ARROW", (short) 0, ChatColor.YELLOW + "Kembali ke Katalog",
            ChatColor.GRAY + "Kembali ke daftar tadi."));
        inventory.setItem(CURRENT_CLOSE_SLOT, closeItem());
        inventory.setItem(4, GuiTheme.icon(inventory.getItem(4), GuiIcon.ABILITY));
        inventory.setItem(36, GuiTheme.icon(inventory.getItem(36), GuiIcon.BACK));
        GuiTheme.painted(player, inventory, plugin, 4, 36, CURRENT_CLOSE_SLOT);
        GuiTheme.present(player, inventory, plugin);
        navigating.add(player.getUniqueId());
        try { player.openInventory(inventory); }
        finally { navigating.remove(player.getUniqueId()); }
        openViewers.add(player.getUniqueId());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (isAbilityInventory(event)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (navigating.contains(event.getPlayer().getUniqueId())) return;
        currentTargets.remove(event.getPlayer().getUniqueId());
        openViewers.remove(event.getPlayer().getUniqueId());
        listPages.remove(event.getPlayer().getUniqueId());
        listQueries.remove(event.getPlayer().getUniqueId());
    }

    private boolean isAbilityInventory(InventoryClickEvent event) {
        return openViewers.contains(event.getWhoClicked().getUniqueId())
            && event.getView() != null
            && (GuiTitle.matches(CURRENT_TITLE, event.getView().getTitle(), CURRENT_SIZE) || GuiTitle.matches(DETAIL_TITLE, event.getView().getTitle(), CURRENT_SIZE) || GuiTitle.matches(LIST_TITLE, event.getView().getTitle(), LIST_SIZE));
    }

    private boolean isAbilityInventory(InventoryDragEvent event) {
        return openViewers.contains(event.getWhoClicked().getUniqueId())
            && event.getView() != null
            && (GuiTitle.matches(CURRENT_TITLE, event.getView().getTitle(), CURRENT_SIZE) || GuiTitle.matches(DETAIL_TITLE, event.getView().getTitle(), CURRENT_SIZE) || GuiTitle.matches(LIST_TITLE, event.getView().getTitle(), LIST_SIZE));
    }

    private void fillCurrent(Inventory inventory, Player viewer, Player target) {
        GuiTheme.frame(inventory);

        Player shown = target == null ? viewer : target;
        AbilityDefinition current = abilityManager.get(shown);
        inventory.setItem(4, item("KNOWLEDGE_BOOK", "BOOK", 1, (short) 0,
            ChatColor.YELLOW + "" + ChatColor.BOLD + shown.getName() + " · Info Kemampuan",
            ChatColor.GRAY + "Buka lagi dengan /a."));

        if (current == null) {
            inventory.setItem(22, noAbilityItem(shown));
        } else {
            if (hasSkill(current.normalSkill())) {
                inventory.setItem(20, currentSkillItem(shown, current, 1));
            }
            inventory.setItem(22, currentAbilityItem(current));
            if (hasSkill(current.advancedSkill())) {
                inventory.setItem(24, currentSkillItem(shown, current, 2));
            }
            if (hasSkill(current.passiveSkill())) inventory.setItem(30, passiveItem(current));
            inventory.setItem(32, item("PAPER", "PAPER", 1, (short) 0,
                ChatColor.GOLD + "" + ChatColor.BOLD + "Detail",
                ChatColor.GRAY + "ID: " + ChatColor.WHITE + current.id(),
                ChatColor.GRAY + "Pembuat: " + ChatColor.WHITE + current.author(),
                ChatColor.GRAY + "Timer: " + currentTimerText(shown)));
        }

        inventory.setItem(36, GuiTheme.item("BOOK", "BOOK", (short) 0, ChatColor.AQUA + "Katalog Kemampuan",
            ChatColor.GRAY + "Lihat cara pakai semua kemampuan."));
        inventory.setItem(44, GuiTheme.item("CLOCK", "WATCH", (short) 0, ChatColor.YELLOW + "Cek Status",
            ChatColor.GRAY + "Klik untuk cek lagi sisa waktu dan bahan."));
        inventory.setItem(CURRENT_CLOSE_SLOT, closeItem());
        inventory.setItem(4, GuiTheme.icon(inventory.getItem(4), GuiIcon.ABILITY));
        inventory.setItem(36, GuiTheme.icon(inventory.getItem(36), GuiIcon.ABILITY));
        inventory.setItem(44, GuiTheme.icon(inventory.getItem(44), GuiIcon.REFRESH));
    }

    private int fillList(Inventory inventory, Player viewer, int requestedPage, String query) {
        GuiTheme.frame(inventory);

        List<AbilityDefinition> abilities = filteredAbilities(query);
        int maxPage = Math.max(1, ((abilities.size() - 1) / LIST_PAGE_SIZE) + 1);
        int page = Math.max(1, Math.min(maxPage, requestedPage));
        int start = (page - 1) * LIST_PAGE_SIZE;
        int end = Math.min(abilities.size(), start + LIST_PAGE_SIZE);

        for (int i = start; i < end; i++) {
            inventory.setItem(ChestLayout.CATALOG[i - start], abilityItem(abilities.get(i), viewer.hasPermission("newgodwar.admin")));
        }

        inventory.setItem(4, GuiTheme.heading("Katalog Kemampuan", "Klik kemampuan yang bikin kamu penasaran."));
        inventory.setItem(45, guideItem(viewer));
        inventory.setItem(47, GuiTheme.item("OAK_SIGN", "SIGN", (short) 0, ChatColor.AQUA + "Cari Kemampuan",
            ChatColor.GRAY + "Klik, lalu ketik nama atau ciri di chat."));
        if (abilities.isEmpty()) inventory.setItem(22, GuiTheme.item("BARRIER", "BARRIER", (short) 0,
            ChatColor.YELLOW + "Kemampuan tidak ditemukan", ChatColor.GRAY + "Cari dengan kata lain atau klik Lihat Semua."));
        if (hasQuery(query)) {
            inventory.setItem(46, item("COMPASS", "COMPASS", 1, (short) 0,
                ChatColor.AQUA + "" + ChatColor.BOLD + "Hapus Pencarian · Lihat Semua",
                ChatColor.GRAY + "Kata kunci: " + ChatColor.WHITE + query,
                ChatColor.GRAY + "Kemampuan ditemukan: " + ChatColor.WHITE + abilities.size() + " buah",
                ChatColor.DARK_GRAY + "Klik untuk lihat semua"));
        }
        if (page > 1) {
            inventory.setItem(LIST_PREVIOUS_SLOT, item("ARROW", "ARROW", 1, (short) 0, ChatColor.AQUA + "Halaman sebelumnya"));
        }
        inventory.setItem(LIST_PAGE_SLOT, item("PAPER", "PAPER", 1, (short) 0,
            ChatColor.GOLD + "Halaman " + ChatColor.YELLOW + page + ChatColor.GOLD + " / " + ChatColor.YELLOW + maxPage,
            ChatColor.GRAY + (hasQuery(query) ? "Hasil pencarian " : "Semua ") + ChatColor.WHITE + abilities.size() + " buah"));
        if (page < maxPage) {
            inventory.setItem(LIST_NEXT_SLOT, item("ARROW", "ARROW", 1, (short) 0, ChatColor.AQUA + "Halaman berikutnya"));
        }
        inventory.setItem(LIST_CLOSE_SLOT, closeItem());
        inventory.setItem(4, GuiTheme.icon(inventory.getItem(4), GuiIcon.ABILITY));
        inventory.setItem(45, GuiTheme.icon(inventory.getItem(45), GuiIcon.HELP));
        if (page > 1) inventory.setItem(LIST_PREVIOUS_SLOT, GuiTheme.icon(inventory.getItem(LIST_PREVIOUS_SLOT), GuiIcon.PREVIOUS));
        if (page < maxPage) inventory.setItem(LIST_NEXT_SLOT, GuiTheme.icon(inventory.getItem(LIST_NEXT_SLOT), GuiIcon.NEXT));
        return page;
    }

    private ItemStack guideItem(Player viewer) {
        if (viewer.hasPermission("newgodwar.admin")) {
            return item("NAME_TAG", "NAME_TAG", 1, (short) 0,
                ChatColor.GOLD + "" + ChatColor.BOLD + "Kontrol Admin",
                ChatColor.GRAY + "Klik kanan: izinkan/keluarkan dari acak",
                ChatColor.GRAY + "Tombol cari: cari lewat nama·deskripsi·tier",
                ChatColor.GRAY + "Bisa diubah juga lewat /gw blacklist.");
        }
        return item("NAME_TAG", "NAME_TAG", 1, (short) 0,
            ChatColor.GOLD + "" + ChatColor.BOLD + "Panduan",
            ChatColor.GRAY + "Tombol cari: cari lewat nama·deskripsi·tier",
            ChatColor.GRAY + "Klik kemampuan untuk melihat cara pakainya.");
    }

    private ItemStack currentAbilityItem(AbilityDefinition ability) {
        return item("NETHER_STAR", "NETHER_STAR", 1, (short) 0,
            ChatColor.AQUA + "" + ChatColor.BOLD + ability.name(),
            ChatColor.GRAY + "Tier: " + gradeColor(ability.grade()) + ability.gradeText(),
            "",
            ChatColor.WHITE + ability.description());
    }

    private ItemStack passiveItem(AbilityDefinition ability) {
        return item("EMERALD", "EMERALD", 1, (short) 0,
            ChatColor.GREEN + "" + ChatColor.BOLD + "Pasif · Perlu Tahu",
            new ArrayList<String>(GuiText.skill(ability.passiveSkill())));
    }

    private ItemStack noAbilityItem(Player target) {
        return item("BARRIER", "BARRIER", 1, (short) 0,
            ChatColor.RED + "" + ChatColor.BOLD + "Tidak Ada Kemampuan",
            ChatColor.WHITE + target.getName() + ChatColor.GRAY + " belum punya kemampuan.",
            ChatColor.DARK_GRAY + "Kamu dapat kemampuan saat game dimulai.");
    }

    private ItemStack currentSkillItem(Player player, AbilityDefinition ability, int slot) {
        boolean normal = slot == 1;
        boolean consumed = abilityManager.isSkillConsumed(player, slot);
        String material = consumed ? "GRAY_STAINED_GLASS" : normal ? "LIGHT_BLUE_STAINED_GLASS" : "RED_STAINED_GLASS";
        short damage = (short) (consumed ? 7 : normal ? 3 : 14);
        ChatColor color = consumed ? ChatColor.GRAY : normal ? ChatColor.AQUA : ChatColor.RED;
        String name = color + (normal ? "Kemampuan Biasa" : "Kemampuan Lanjutan") + (consumed ? " · sudah dipakai" : "");
        return skillItem(material, damage, name,
            normal ? ability.normalSkill() : ability.advancedSkill(),
            abilityManager.effectiveResourceCost(player, normal ? ability.normalStoneCost() : ability.advancedStoneCost()),
            effectiveCooldown(ability, slot), cooldownLine(player, ability, slot));
    }

    private String effectiveCooldown(AbilityDefinition ability, int slot) {
        int seconds = slot == 1 ? ability.normalCooldownSeconds() : ability.advancedCooldownSeconds();
        return seconds <= 0 ? (slot == 1 ? ability.normalCooldown() : ability.advancedCooldown())
            : (abilityManager.scaleCooldownMillis(seconds * 1000L) / 1000.0D) + " detik";
    }

    private ItemStack skillItem(String material, short damage, String name, String skill, int cost, String cooldown, String state) {
        ArrayList<String> lore = new ArrayList<String>(GuiText.skill(skill));
        lore.add("");
        lore.add(ChatColor.GRAY + "Cobblestone " + stoneCost(cost) + " · cooldown " + cooldown(cooldown));
        if (!state.isEmpty()) lore.add(state);
        return item(material, "STAINED_GLASS", 1, damage, name, lore);
    }

    private ItemStack abilityItem(AbilityDefinition ability, boolean showAdminState) {
        boolean enabled = abilityManager.isEnabled(ability);
        boolean blacklisted = abilityManager.isBlacklisted(ability);
        ChatColor color = enabled ? ChatColor.AQUA : ChatColor.RED;
        String state = blacklisted ? "daftarhitam" : (enabled ? "Bisa dipakai" : "Nonaktif");
        ArrayList<String> lore = new ArrayList<String>();
        if (!enabled || blacklisted) lore.add(ChatColor.RED + state);
        lore.add(ChatColor.WHITE + "Tier: " + gradeColor(ability.grade()) + ability.gradeText());
        lore.add("");
        lore.add(ChatColor.WHITE + ability.description());
        lore.add("");
        lore.add(ChatColor.YELLOW + "Klik: lihat cara pakai");
        if (showAdminState) {
            lore.add(ChatColor.DARK_GRAY + "Klik kanan: acak → " + (blacklisted ? "Diizinkan" : "Dikecualikan"));
        }
        String icon = ability.grade() == AbilityGrade.S ? "NETHER_STAR"
            : ability.grade() == AbilityGrade.A ? "DIAMOND"
            : ability.grade() == AbilityGrade.B ? "EMERALD"
            : ability.grade() == AbilityGrade.C ? "GOLD_INGOT"
            : ability.grade() == AbilityGrade.D ? "IRON_INGOT" : "BOOK";
        String material = blacklisted ? "RED_STAINED_GLASS" : (enabled ? icon : "GRAY_STAINED_GLASS");
        short damage = blacklisted ? (short) 14 : (enabled ? (short) 0 : (short) 7);
        return item(material, blacklisted || !enabled ? "STAINED_GLASS" : icon, 1, damage,
            color + ability.name(), lore);
    }

    private AbilityDefinition abilityAtSlot(int slot, Player viewer) {
        int offset = ChestLayout.catalogIndex(slot);
        if (offset < 0) {
            return null;
        }

        int index = (listPage(viewer) - 1) * LIST_PAGE_SIZE + offset;
        List<AbilityDefinition> abilities = filteredAbilities(listQuery(viewer));
        if (index < 0 || index >= abilities.size()) {
            return null;
        }
        return abilities.get(index);
    }

    private int listPage(Player viewer) {
        Integer page = listPages.get(viewer.getUniqueId());
        return page == null ? 1 : page;
    }

    private String listQuery(Player viewer) {
        return listQueries.get(viewer.getUniqueId());
    }

    private void setListQuery(Player viewer, String query) {
        if (hasQuery(query)) {
            listQueries.put(viewer.getUniqueId(), query.trim());
            return;
        }
        listQueries.remove(viewer.getUniqueId());
    }

    private List<AbilityDefinition> filteredAbilities(String query) {
        List<AbilityDefinition> abilities = sortedAbilities();
        if (!hasQuery(query)) {
            return abilities;
        }
        String normalized = query.toLowerCase(Locale.ROOT).trim();
        ArrayList<AbilityDefinition> filtered = new ArrayList<AbilityDefinition>();
        for (AbilityDefinition ability : abilities) {
            if (matches(ability, normalized)) {
                filtered.add(ability);
            }
        }
        return filtered;
    }

    private boolean matches(AbilityDefinition ability, String query) {
        return contains(ability.id(), query)
            || contains(ability.name(), query)
            || contains(ability.description(), query)
            || contains(ability.normalSkill(), query)
            || contains(ability.advancedSkill(), query)
            || contains(ability.passiveSkill(), query)
            || contains(ability.author(), query)
            || contains(ability.grade().symbol(), query)
            || contains(ability.grade().label(), query);
    }

    private boolean contains(String text, String query) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(query);
    }

    private boolean hasQuery(String query) {
        return query != null && query.trim().length() > 0;
    }

    private List<AbilityDefinition> sortedAbilities() {
        ArrayList<AbilityDefinition> abilities = new ArrayList<AbilityDefinition>();
        for (AbilityDefinition ability : abilityManager.registry().all()) {
            abilities.add(ability);
        }
        for (int i = 1; i < abilities.size(); i++) {
            AbilityDefinition current = abilities.get(i);
            int cursor = i - 1;
            while (cursor >= 0 && abilities.get(cursor).name().compareTo(current.name()) > 0) {
                abilities.set(cursor + 1, abilities.get(cursor));
                cursor--;
            }
            abilities.set(cursor + 1, current);
        }
        return abilities;
    }

    private String cooldownLine(Player player, AbilityDefinition ability, int slot) {
        if (abilityManager.isSkillConsumed(player, slot)) return ChatColor.RED + "Sudah dipakai di game ini. (sekali pakai)";
        if (abilityManager.isAbilitySuppressed(player)) return ChatColor.RED + "Kemampuan sedang tersegel.";
        if (!plugin.game().canUseAbility(player)) return ChatColor.RED + "Kemampuan sedang tidak bisa dipakai.";
        int baseCost = slot == 1 ? ability.normalStoneCost() : ability.advancedStoneCost();
        int cost = abilityManager.effectiveResourceCost(player, baseCost);
        int held = InventoryItems.count(player.getInventory(), Material.COBBLESTONE);
        String resources = held < cost ? "\n" + ChatColor.RED + "Cobblestone " + (cost - held) + " buah lagi dibutuhkan." : "";
        if ("blacksmith".equals(ability.id()) && slot == 2) {
            int iron = InventoryItems.count(player.getInventory(), Material.IRON_INGOT);
            // Team discounts only apply to cobblestone; the forge always consumes 15 ingots.
            int requiredIron = 15;
            resources += "\n" + (iron < requiredIron ? ChatColor.RED : ChatColor.GRAY)
                + "Iron Ingot " + iron + "/" + requiredIron + " buah";
        }
        long millis = semanticCooldownMillis(player, ability, slot);
        if (millis <= 0L) {
            return ChatColor.GREEN + "Tanpa cooldown" + resources;
        }
        return ChatColor.YELLOW + "Bisa dipakai lagi dalam " + ((millis + 999L) / 1000L) + " detik" + resources;
    }

    private String currentTimerText(Player player) {
        List<String> timers = abilityManager.activeTimerLines(player);
        if (timers.isEmpty()) {
            return ChatColor.GREEN + "tiada";
        }
        return String.join("\n", timers);
    }

    private long semanticCooldownMillis(Player player, AbilityDefinition ability, int slot) {
        long millis = abilityManager.cooldownRemainingMillis(player, slot);
        if (millis > 0L || ability == null) {
            return millis;
        }
        long shared = abilityManager.cooldownRemainingMillis(player, 0);
        if (shared <= 0L) {
            return 0L;
        }
        if (slot == 1 && hasCooldown(ability.normalCooldown()) && !hasCooldown(ability.advancedCooldown())) {
            return shared;
        }
        if (slot == 2 && hasCooldown(ability.advancedCooldown()) && !hasCooldown(ability.normalCooldown())) {
            return shared;
        }
        return 0L;
    }

    private String stoneCost(int cost) {
        return cost <= 0 ? "tiada" : cost + " buah";
    }

    private String cooldown(String cooldown) {
        return hasCooldown(cooldown) ? cooldown : "tiada";
    }

    private ChatColor gradeColor(AbilityGrade grade) {
        if (grade == AbilityGrade.S) return ChatColor.LIGHT_PURPLE;
        if (grade == AbilityGrade.A) return ChatColor.GOLD;
        if (grade == AbilityGrade.B) return ChatColor.GREEN;
        if (grade == AbilityGrade.C) return ChatColor.YELLOW;
        if (grade == AbilityGrade.D) return ChatColor.RED;
        return ChatColor.GRAY;
    }

    private boolean hasCooldown(String cooldown) {
        return cooldown != null && cooldown.trim().length() > 0 && !"tiada".equals(cooldown.trim());
    }

    private boolean hasSkill(String skill) {
        return skill != null && skill.trim().length() > 0 && !"tiada".equals(skill.trim());
    }

    private ItemStack closeItem() {
        return GuiTheme.close();
    }

    private ItemStack item(String modernMaterial, String legacyMaterial, int amount, short damage, String name, String... lore) {
        return item(modernMaterial, legacyMaterial, amount, damage, name, new ArrayList<String>(Arrays.asList(lore)));
    }

    private ItemStack item(String modernMaterial, String legacyMaterial, int amount, short damage, String name, ArrayList<String> lore) {
        Material material = material(modernMaterial, legacyMaterial);
        ItemStack stack = new ItemStack(material, Math.max(1, Math.min(64, amount)), damage);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES, org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
            if (lore != null && !lore.isEmpty()) {
                meta.setLore(GuiText.wrap(lore));
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private Material material(String modernName, String legacyName) {
        Material modern = Material.matchMaterial(modernName);
        if (modern != null) {
            return modern;
        }
        Material legacy = Material.matchMaterial(legacyName);
        if (legacy != null) {
            return legacy;
        }
        return Material.STONE;
    }
}
