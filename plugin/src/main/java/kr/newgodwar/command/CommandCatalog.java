package kr.newgodwar.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Shared command names, permissions and help for every entry point. */
final class CommandCatalog {
    private static final Map<String, Entry> NAMES = new LinkedHashMap<String, Entry>();
    private static final Map<String, Entry> SHORTCUTS = new LinkedHashMap<String, Entry>();
    private static final List<Entry> ENTRIES = new ArrayList<Entry>();

    static {
        add("help", "general", false, "[kategori|kata kunci|halaman] [halaman]", "Perintah dasar / bantuan per kategori / pencarian", "ghelp", "h", "?", "bantuan", "bantu");
        add("status", "game", false, "", "Cek status game saat ini", "gstatus", "st", "status");
        add("tips", "general", false, "[halaman]", "Lihat tips game", null, "tip", "kiat");
        add("info", "team", false, "[team]", "Lihat anggota tim sendiri atau tim yang ditentukan", null, "i", "infotim");
        add("ability", "ability", false, "[player]", "Lihat kemampuan sendiri / kemampuan satu tim", null, "a", "kemampuan");
        add("abilities", "ability", false, "[kata kunci]", "Lihat katalog kemampuan", null, "book", "katalog");
        add("yes", "ability", false, "", "Konfirmasi kemampuan saat ini", "gconfirm", "y", "confirm", "konfirmasi");
        add("no", "ability", false, "", "Acak ulang kemampuanku", "greroll", "n", "rr", "kocokulang");
        add("target", "ability", false, "<player>", "Pilih target kemampuan tipe target", null, "x", "sasaran");
        add("gamble", "general", false, "", "Undi hadiah dengan Cobblestone", null, "con", "judi");
        add("start", "game", true, "", "Mulai game dan bagikan kemampuan", "gstart", "go", "mulai");
        add("stop", "game", true, "", "Akhiri game", "gstop", "end", "akhiri");
        add("test", "game", true, "[ability]", "Mulai tes kemampuan sendirian", null, "tes");
        add("dummy", "game", true, "[spawn|remove|team|move|reset]", "Spawn·hapus dummy / team <ally|enemy|tim> / move <on|off> / reset", null, "dummy");
        add("skip", "game", true, "[detik]", "Selesaikan pemilihan kemampuan dan tentukan waktu tunggu mulai", "gskip", "lewati");
        add("autoteam", "team", true, "", "Bagi tim otomatis untuk pemain online", "gautoteam", "at", "timotomatis");
        add("join", "team", true, "<team> <player>", "Masukkan pemain ke tim secara manual", "gjoin", "j", "team", "t", "atur");
        add("changeteam", "team", true, "<player> <team>", "Ganti tim dengan tetap mempertahankan kemampuan", null, "ct", "teamchange", "switchteam", "gantitim", "tukartim");
        add("midjoin", "team", true, "<player> [team|auto]", "Bergabung ke game yang sedang berjalan", null, "mj", "cutin", "gabungtengah");
        add("leave", "team", true, "<player>", "Lepas penugasan tim pemain", null, "out", "lepastim");
        add("participants", "team", true, "[kata kunci|tim]", "Cek tim, kemampuan, kill, dan status observer peserta", "gplayers", "p", "participant", "players", "users", "list", "plist", "peserta", "pemain");
        add("setspawn", "world", true, "<team>", "Daftarkan lokasi saat ini sebagai spawn tim", null, "s", "ss", "spawn", "aturspawn");
        add("settemple", "world", true, "<team>", "Daftarkan blok Diamond yang kamu lihat sebagai jantung tim", null, "d", "dia", "aturjantung");
        add("setlobby", "world", true, "", "Daftarkan lokasi saat ini sebagai lobby masuk/keluar", null, "sl", "lobby", "lobby", "aturlobby");
        add("map", "world", true, "[world|clear|help]", "Pilih / lepas map game / bantuan detail", "gmap", "maps", "map", "peta");
        add("world", "world", true, "[help|gui|list|game|create|load|copy|tp|lobby|unload|delete|backup]", "Kelola world dan bantuan detail", "gworld", "w", "worlds", "world");
        add("setability", "ability", true, "<player> <ability>", "Tentukan kemampuan pemain", null, "sa", "aturkemampuan");
        add("randomability", "ability", true, "[player]", "Bagikan kemampuan acak (semua peserta jika target dikosongkan)", null);
        add("removeability", "ability", true, "<player>", "Hapus kemampuan pemain", null);
        add("resetabilities", "ability", true, "[player]", "Reset penugasan kemampuan (semua jika target dikosongkan)", null);
        add("assignedabilities", "ability", true, "[kata kunci]", "Lihat kemampuan yang dibagikan per pemain", null, "assigned", "assignments", "daftarkemampuan");
        add("clear", "ability", true, "[player|self|all]", "Reset cooldown kemampuan (target wajib di konsol)", "gcd", "c", "cd", "resetcooldown");
        add("rerolls", "settings", true, "<jumlah>", "Atur jumlah acak ulang kemampuan yang diizinkan", null, "reroll", "reassign", "undianulang", "tetapulang");
        add("skipseconds", "settings", true, "<detik>", "Atur hitung mundur default skip admin", null, "skipsecond", "skiptime", "detikskip", "waktuskip");
        add("pickaxe", "settings", true, "[jenis|all] [open|off|menit]", "Cek / atur waktu izin menghancurkan Core dengan Pickaxe", null, "pickaxes", "beliung", "beliun");
        add("urf", "settings", true, "[on|off|toggle|80%]", "Atur mode URF dan persentase pengurangan cooldown", null, "urf");
        add("blacklist", "settings", true, "<list|add|remove|toggle> [ability]", "Kelola kemampuan yang dikecualikan dari pembagian acak", null, "black", "bl", "daftarhitam");
        add("gamerule", "settings", true, "<apply|restore>", "Terapkan / pulihkan gamerule yang diatur secara manual", null, "aturangame");
        add("spectate", "team", true, "<player>", "Alihkan pemain ke mode observer", null, "spec", "tonton");
        add("unspectate", "team", true, "<player>", "Lepas mode observer pemain", null, "unspec", "berhentitonton");
        add("observer", "team", true, "[list]", "Alihkan mode observer sendiri / lihat daftar observer", null, "obs", "observer");
        add("settings", "settings", true, "[layar] [team]", "Buka layar pengaturan", "gmenu", "gui", "set", "menu", "setting", "setelan", "menu");
        add("defaultitems", "settings", true, "[gui|list|add|set|remove|clear|reset]", "Kelola gudang / daftar item dasar yang dibagikan saat game mulai", "gkit", "kit", "items", "defaultitem", "starteritem", "starteritems", "skyblockitem", "skyblockitems", "itemdasar", "itemawal");
        add("gamblereward", "settings", true, "<normal> <nomor|add> <hand|message|material> [nilai]", "Ubah item hadiah judi / pesannya", null, "gamblerewards", "gamblerwd", "hadiahjudi");
        add("reload", "admin", true, "", "Muat ulang file konfigurasi", null, "rl", "muatulang");
        add("update", "admin", true, "[check|download]", "Cek pembaruan / unduh untuk restart berikutnya", null, "updates", "pembaruan");
    }

    private CommandCatalog() { }

    private static void add(String name, String category, boolean admin, String arguments,
                            String description, String shortcut, String... aliases) {
        Entry entry = new Entry(name, category, admin, arguments, description, shortcut, aliases);
        ENTRIES.add(entry);
        for (String token : entry.names()) {
            if (NAMES.put(token, entry) != null) {
                throw new IllegalStateException("Duplicate command alias: " + token);
            }
        }
        if (shortcut != null && SHORTCUTS.put(shortcut, entry) != null) {
            throw new IllegalStateException("Duplicate shortcut: " + shortcut);
        }
    }

    static Entry find(String name) {
        return NAMES.get(lower(name));
    }

    static String normalize(String name) {
        Entry entry = find(name);
        return entry == null ? lower(name) : entry.name;
    }

    static boolean requiresAdmin(String name) {
        Entry entry = find(name);
        return entry == null || entry.admin;
    }

    static List<String> names(boolean admin) {
        List<String> result = new ArrayList<String>();
        for (Entry entry : ENTRIES) {
            if (admin || !entry.admin) result.addAll(entry.names());
        }
        return result;
    }

    static List<String> primarySuggestions(boolean admin) {
        List<String> values = new ArrayList<String>(Arrays.asList(
            "help", "a", "yes", "no", "abilities", "target", "info", "status", "tips", "gamble",
            "game", "team", "ability"));
        if (admin) values.addAll(Arrays.asList("gui", "autoteam", "start", "skip", "stop", "participants", "dummy",
            "settings", "map", "setup", "world", "server"));
        return values;
    }

    static Set<String> shortcutCommands() {
        return Collections.unmodifiableSet(SHORTCUTS.keySet());
    }

    static String[] expandShortcut(String command, String[] args) {
        Entry entry = SHORTCUTS.get(lower(command));
        if (entry == null) return args;
        String[] expanded = new String[args.length + 1];
        expanded[0] = entry.name.equals("settings") ? "gui" : entry.name;
        System.arraycopy(args, 0, expanded, 1, args.length);
        return expanded;
    }

    static List<Entry> helpEntries(boolean admin, String query) {
        String search = lower(query);
        String category = category(search);
        List<Entry> result = new ArrayList<Entry>();
        for (Entry entry : ENTRIES) {
            if (entry.admin && !admin) continue;
            if (search.isEmpty() || search.equals("all") || (search.equals("\uc804\uccb4") || search.equals("semua"))
                || (category != null && entry.category.equals(category))
                || (isShortcuts(search) && (entry.shortcut != null || !entry.aliases.isEmpty()))
                || (category == null && !isShortcuts(search) && entry.matches(search))) {
                result.add(entry);
            }
        }
        return result;
    }

    static List<String> helpTopics(boolean admin) {
        List<String> topics = new ArrayList<String>(Arrays.asList("player", "all", "shortcuts", "general", "game", "team", "ability", "pemain", "ringkas", "dasar", "game", "tim", "kemampuan"));
        if (admin) topics.addAll(Arrays.asList("world", "map", "settings", "admin", "setup", "server", "cooldown", "world", "map", "setelan", "admin", "aturlokasi", "server", "cooldown"));
        return topics;
    }

    static boolean isShortcuts(String value) {
        return value.equals("shortcuts") || value.equals("short") || (value.equals("\uac04\ud3b8") || value.equals("ringkas")) || (value.equals("\ub2e8\ucd95") || value.equals("pintasan"));
    }

    private static String category(String value) {
        if (value.equals("general") || (value.equals("\uae30\ubcf8") || value.equals("dasar"))) return "general";
        if (value.equals("game") || (value.equals("\uac8c\uc784") || value.equals("game"))) return "game";
        if (value.equals("team") || (value.equals("\ud300") || value.equals("tim"))) return "team";
        if (value.equals("ability") || (value.equals("\ub2a5\ub825") || value.equals("kemampuan"))) return "ability";
        if (value.equals("world") || (value.equals("\uc6d4\ub4dc") || value.equals("world"))) return "world";
        if (value.equals("settings") || (value.equals("\uc124\uc815") || value.equals("setelan"))) return "settings";
        if (value.equals("admin") || (value.equals("\uad00\ub9ac") || value.equals("admin"))) return "admin";
        return null;
    }

    static List<String> suggest(String token, boolean admin) {
        String input = lower(token);
        Set<String> suggestions = new LinkedHashSet<String>();
        if (input.isEmpty()) return new ArrayList<String>();
        for (String name : names(admin)) {
            if (name.startsWith(input) || (input.length() >= 3 && distance(input, name) <= 1)) {
                suggestions.add(normalize(name));
                if (suggestions.size() == 3) break;
            }
        }
        return new ArrayList<String>(suggestions);
    }

    private static int distance(String left, String right) {
        if (Math.abs(left.length() - right.length()) > 1) return 2;
        int[] row = new int[right.length() + 1];
        for (int j = 0; j < row.length; j++) row[j] = j;
        for (int i = 1; i <= left.length(); i++) {
            int previous = row[0];
            row[0] = i;
            for (int j = 1; j <= right.length(); j++) {
                int old = row[j];
                row[j] = Math.min(Math.min(row[j] + 1, row[j - 1] + 1), previous + (left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1));
                previous = old;
            }
        }
        return row[right.length()];
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    static final class Entry {
        final String name;
        final String category;
        final boolean admin;
        final String arguments;
        final String description;
        final String shortcut;
        final List<String> aliases;

        Entry(String name, String category, boolean admin, String arguments, String description, String shortcut, String[] aliases) {
            this.name = name;
            this.category = category;
            this.admin = admin;
            this.arguments = arguments;
            this.description = description;
            this.shortcut = shortcut;
            this.aliases = Collections.unmodifiableList(Arrays.asList(aliases));
        }

        String usage() {
            return name + (arguments.isEmpty() ? "" : " " + arguments);
        }

        List<String> names() {
            List<String> names = new ArrayList<String>();
            names.add(name);
            names.addAll(aliases);
            return names;
        }

        boolean matches(String query) {
            String text = lower(usage() + " " + CommandTree.preferredPath(name) + " " + description + " " + aliases + " " + (shortcut == null ? "" : shortcut));
            for (String token : query.split("\\s+")) if (!text.contains(token)) return false;
            return true;
        }
    }
}
