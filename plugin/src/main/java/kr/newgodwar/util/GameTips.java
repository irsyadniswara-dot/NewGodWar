package kr.newgodwar.util;

import kr.newgodwar.NewGodWarPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class GameTips {

    private static final String BLAZE_ROD_RECIPE_TIP = "&e3 Stick&7 yang disusun horizontal·vertikal·diagonal menjadi &6Blaze Rod&7.";
    private static final int PAGE_SIZE = 3;
    private static final List<String> LEGACY_DEFAULT_TIPS = Arrays.asList(
        "&fCrafting Blaze Rod: &e3 Stick&7 yang disusun vertikal/horizontal/diagonal menghasilkan &61 Blaze Rod&7.",
        "&fCek kemampuan: &b/a&7 untuk melihat deskripsi kemampuan dan cooldown-mu.",
        "&fReroll: &b/gw yes&7 untuk konfirmasi, &c/gw no&7 untuk mengundi ulang.",
        "&fKemampuan target: &b/x <nama>&7 untuk menentukan target dengan cepat.",
        "&fPengaturan tim: di menu tim &b/gw settings&7 kamu bisa mengelola penambahan tim, nama, warna, spawn, dan jantung.",
        "&fTim nonaktif: &7tim yang dinonaktifkan dikecualikan dari pembagian otomatis, join di tengah, dan pemeriksaan mulai.",
        "&fURF: &b/gw urf 80%&7 langsung mengatur pengurangan cooldown.",
        "&fJudi: &b/judi&7 untuk mencoba mendapat sumber daya tambahan dengan Cobblestone.",
        "&fChat tim: &b/tc&7 mengaktifkan mode, lalu chat biasa dikirim ke chat tim."
    );

    private GameTips() {
    }

    public static void send(CommandSender sender, NewGodWarPlugin plugin) {
        send(sender, plugin, 1);
    }

    public static void send(CommandSender sender, NewGodWarPlugin plugin, int requestedPage) {
        List<String> tips = tips(plugin);
        if (tips.isEmpty()) {
            plugin.messages().send(sender, "&eBelum ada tips game terdaftar.");
            return;
        }
        int pages = (tips.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int page = Math.max(1, Math.min(pages, requestedPage));
        sender.sendMessage(plugin.messages().prefix() + ChatColor.GOLD + "Tips Game " + page + "/" + pages);
        for (int index = (page - 1) * PAGE_SIZE; index < Math.min(tips.size(), page * PAGE_SIZE); index++) {
            sender.sendMessage(ChatColor.DARK_GRAY + " · " + plugin.messages().color(tips.get(index)));
        }
        if (page > 1) sender.sendMessage(ChatColor.GRAY + "Tips sebelumnya: " + ChatColor.YELLOW + "/gw tips " + (page - 1));
        if (page < pages) sender.sendMessage(ChatColor.GRAY + "Tips berikutnya: " + ChatColor.YELLOW + "/gw tips " + (page + 1));
    }

    public static int broadcastOnStart(NewGodWarPlugin plugin) {
        if (!plugin.getConfig().getBoolean("tips.enabled", true)
            || !plugin.getConfig().getBoolean("tips.show-on-start", true)) {
            return 0;
        }
        return broadcastTip(plugin, 0);
    }

    public static int broadcastTip(NewGodWarPlugin plugin, int index) {
        if (!plugin.getConfig().getBoolean("tips.enabled", true)) {
            return index;
        }
        List<String> tips = tips(plugin);
        if (tips.isEmpty()) {
            return index;
        }
        int normalizedIndex = Math.floorMod(index, tips.size());
        Bukkit.broadcastMessage(plugin.messages().prefix() + ChatColor.GOLD + "Tips · "
            + plugin.messages().color(tips.get(normalizedIndex)));
        return Math.max(0, index) + 1;
    }

    public static boolean timedTipsEnabled(NewGodWarPlugin plugin) {
        return plugin.getConfig().getBoolean("tips.enabled", true)
            && plugin.getConfig().getBoolean("tips.timed.enabled", true);
    }

    public static long timedInitialDelaySeconds(NewGodWarPlugin plugin) {
        return Math.max(0L, plugin.getConfig().getLong("tips.timed.initial-delay-seconds", 60L));
    }

    public static long timedIntervalSeconds(NewGodWarPlugin plugin) {
        return Math.max(1L, plugin.getConfig().getLong("tips.timed.interval-seconds", 180L));
    }

    public static boolean repeatTimedTips(NewGodWarPlugin plugin) {
        return plugin.getConfig().getBoolean("tips.timed.repeat", true);
    }

    public static int count(NewGodWarPlugin plugin) {
        return tips(plugin).size();
    }

    public static boolean repairLegacyConfiguredTips(NewGodWarPlugin plugin) {
        List<String> configured = plugin.getConfig().getStringList("tips.lines");
        if (configured.isEmpty()) {
            return false;
        }

        List<String> repaired = new ArrayList<String>(configured.size());
        boolean changed = false;
        for (String tip : configured) {
            String repairedTip = tip;
            if (isLegacyBlazeRodRecipeTip(repairedTip)) {
                repairedTip = BLAZE_ROD_RECIPE_TIP;
            }
            repairedTip = conciseDefaultTip(repairLegacyCommandTips(repairedTip));
            if (repairedTip == null ? tip != null : !repairedTip.equals(tip)) {
                changed = true;
            }
            repaired.add(repairedTip);
        }

        if (changed) {
            plugin.getConfig().set("tips.lines", repaired);
            plugin.saveConfig();
        }
        return changed;
    }

    static String conciseDefaultTip(String tip) {
        int index = LEGACY_DEFAULT_TIPS.indexOf(tip);
        return index < 0 ? tip : defaultTips().get(index);
    }

    private static List<String> tips(NewGodWarPlugin plugin) {
        List<String> configured = plugin.getConfig().getStringList("tips.lines");
        return configured.isEmpty() ? defaultTips() : configured;
    }

    private static boolean isLegacyBlazeRodRecipeTip(String tip) {
        return tip != null
            && tip.contains("2stick")
            && (tip.contains("blokrod") || tip.contains("blaze") || tip.contains("blazerod"))
            && (tip.contains("crafting") || tip.contains("membuat"));
    }

    private static String repairLegacyCommandTips(String tip) {
        if (tip == null) {
            return null;
        }
        return tip.replace("/godwar", "/gw")
            .replace("/t yes", "/gw yes")
            .replace("/t no", "/gw no");
    }

    private static List<String> defaultTips() {
        return Arrays.asList(
            BLAZE_ROD_RECIPE_TIP,
            "&b/a&7 menampilkan cara pakai dan cooldown kemampuanmu.",
            "&7Kalau suka kemampuannya, ketik &b/gw yes&7; untuk mengundi ulang, ketik &b/gw no&7.",
            "&7Untuk kemampuan yang butuh target, ketik dulu &b/x <nama>&7.",
            "&b/gw abilities&7 untuk melihat kemampuan lain.",
            "&7Jika Jantung Diamond timmu hancur, tim tereliminasi. Jaga jantungnya!",
            "&7Saat URF aktif, kamu bisa memakai kemampuan lebih sering.",
            "&b/judi&7: coba tarik item dengan Cobblestone.",
            "&b/tc&7 untuk menyalakan atau mematikan chat tim."
        );
    }
}
