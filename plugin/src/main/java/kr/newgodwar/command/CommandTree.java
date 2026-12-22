package kr.newgodwar.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Translates structured commands to the same handlers used by legacy shortcuts. */
final class CommandTree {
    private static final Map<String, Group> ROOTS = new LinkedHashMap<String, Group>();

    static {
        Group game = root("game", "Jalannya Game", null, "game");
        game.action("status", "Status game saat ini", "status", "status");
        game.action("tips", "Tips bermain server", "tips", "kiat");
        game.action("start", "Mulai game", "start", "mulai");
        game.action("stop", "Akhiri game", "stop", "akhiri");
        game.action("test", "[ability] Tes kemampuan sendirian", "test", "tes");
        game.action("skip", "[detik] Akhiri tunggu pemilihan kemampuan", "skip", "lewati");
        game.action("dummy", "[spawn|remove|team|move|reset] Dummy uji HP·tim·gerak", "dummy", "dummy");

        Group team = root("team", "Tim / Peserta", null, "teams", "tim");
        team.action("info", "[team] Lihat anggota tim", "info", "informasi");
        team.action("auto", "Bagi tim otomatis", "autoteam", "otomatis");
        team.action("join", "<team> <player> Masukkan ke tim", "join", "atur");
        team.action("change", "<player> <team> Ganti tim dengan mempertahankan kemampuan", "changeteam", "ubah");
        team.action("midjoin", "<player> [team|auto] Gabung di tengah game", "midjoin", "cutin", "gabungtengah");
        team.action("leave", "<player> Lepas penugasan tim", "leave", "lepas");
        team.action("list", "[kata kunci|tim] Status peserta", "participants", "players", "daftar");
        team.action("spectate", "<player> Alihkan ke observer", "spectate", "tonton");
        team.action("unspectate", "<player> Lepas observer", "unspectate", "berhentitonton");
        team.action("observer", "[list] Alihkan observer / daftar", "observer", "observer");

        Group ability = root("ability", "kemampuan", "ability", "a", "kemampuan");
        ability.action("show", "[player] Lihat kemampuan", "ability", "lihat");
        ability.action("catalog", "[kata kunci] Katalog kemampuan", "abilities", "book", "all", "katalog");
        ability.action("confirm", "Konfirmasi kemampuanku", "yes", "yes", "konfirmasi");
        ability.action("reroll", "Acak ulang kemampuanku", "no", "no", "kocokulang");
        ability.action("target", "<player> Pilih target kemampuan tipe target", "target", "sasaran");
        ability.action("list", "[kata kunci] Daftar kemampuan yang dibagikan", "assignedabilities", "assigned", "assignments", "atur");
        ability.action("set", "<player> <ability> Tentukan kemampuan", "setability", "assign", "tetapkan");
        ability.action("random", "[player] Bagikan kemampuan acak (semua peserta jika dikosongkan)", "randomability", "acak");
        ability.action("remove", "<player> Hapus kemampuan", "removeability", "hapus");
        ability.action("reset", "[player] Reset penugasan kemampuan (semua jika dikosongkan)", "resetabilities", "reset");
        ability.action("skip", "[detik] Akhiri tunggu pemilihan kemampuan", "skip", "lewati");
        ability.action("cutin", "<player> [team|auto] Gabung di tengah game", "midjoin", "gabungtengah");
        Group cooldown = root("cooldown", "Cooldown Kemampuan", null, "cooldown");
        cooldown.action("reset", "[player|self|all] Reset cooldown (dikosongkan = diri sendiri, konsol wajib target)", "clear", "clear", "reset");
        ability.group("cooldown", cooldown, "cd", "cooldown");

        Group settings = root("settings", "Pengaturan Game", "settings", "setting", "config", "setelan");
        settings.action("open", "[layar] [team] Buka layar pengaturan langsung", "settings", "gui", "buka");
        settings.action("items", "[gui|list|add|set|remove|clear|reset] Item dasar yang dibagikan", "defaultitems", "kit", "itemdasar");
        settings.action("rerolls", "<jumlah> Atur jumlah acak ulang", "rerolls", "undianulang");
        settings.action("skipseconds", "<detik> Hitung mundur mulai default", "skipseconds", "waktuskip");
        settings.action("pickaxe", "[jenis|all] [open|off|menit] Waktu izin Pickaxe", "pickaxe", "beliung");
        settings.action("urf", "[on|off|toggle|80%] Pengaturan URF", "urf", "urf");
        settings.action("blacklist", "<list|add|remove|toggle> [ability] Kemampuan yang dikecualikan", "blacklist", "daftarhitam");
        settings.action("gamerule", "<apply|restore> Gamerule", "gamerule", "aturangame");
        settings.action("rewards", "<normal> <nomor|add> <hand|message|material> [nilai] Hadiah judi", "gamblereward", "hadiah");

        Group setup = root("setup", "Daftar Lokasi Map", null, "aturlokasi");
        setup.action("spawn", "<team> Daftarkan lokasi saat ini sebagai spawn tim", "setspawn", "spawn");
        setup.action("temple", "<team> Daftarkan blok Diamond yang dilihat sebagai jantung", "settemple", "jantung");
        setup.action("lobby", "Daftarkan lokasi saat ini sebagai lobby", "setlobby", "lobby");

        Group server = root("server", "Kelola Server", null, "admin", "server");
        server.action("reload", "Muat ulang konfigurasi", "reload", "muatulang");
        server.action("update", "[check|download] Kelola pembaruan", "update", "pembaruan");
    }

    private CommandTree() { }

    private static Group root(String name, String title, String fallback, String... aliases) {
        Group group = new Group(name, title, fallback);
        ROOTS.put(name, group);
        for (String alias : aliases) ROOTS.put(alias, group);
        return group;
    }

    static List<String> roots(boolean admin) {
        List<String> names = new ArrayList<String>();
        for (Map.Entry<String, Group> entry : ROOTS.entrySet()) {
            if (entry.getValue().visible(admin)) names.add(entry.getKey());
        }
        return names;
    }

    static Result resolve(String[] args) {
        if (args.length == 0) return new Result(args, null, null);
        Group root = ROOTS.get(lower(args[0]));
        return root == null ? new Result(args, null, null) : resolve(root, args, 1, root.name);
    }

    private static Result resolve(Group group, String[] args, int index, String path) {
        if (args.length == index) {
            if (group.fallback != null) return new Result(new String[] {group.fallback}, null, null);
            return new Result(args, group, path);
        }
        String token = lower(args[index]);
        if (isHelp(token)) return new Result(args, group, path);
        Action action = group.actions.get(token);
        if (action == null) {
            if (group.name.equals("settings") && kr.newgodwar.gui.SettingsPage.parse(token) != null) {
                return new Result(replacePrefix("settings", args, index), null, null);
            }
            // Preserve /gw a <player|ability> and /gw team <team> <player>.
            if (group.name.equals("ability")) return new Result(replacePrefix("ability", args, index), null, null);
            if (group.name.equals("team") && kr.newgodwar.game.GodTeam.parse(token) != null) {
                return new Result(replacePrefix("join", args, index), null, null);
            }
            return new Result(args, group, path);
        }
        if (action.child != null) return resolve(action.child, args, index + 1, path + " " + action.name);
        return new Result(replacePrefix(action.target, args, index + 1), null, null, action.target.equals("ability"));
    }

    /** Returns null when argument completion should be delegated to the leaf handler. */
    static List<String> complete(String[] args, boolean admin) {
        if (args.length < 2) return null;
        Group group = ROOTS.get(lower(args[0]));
        if (group == null) return null;
        for (int index = 1; index < args.length; index++) {
            if (index == args.length - 1) {
                List<String> values = new ArrayList<String>();
                if (!group.visible(admin)) return values;
                values.addAll(Arrays.asList("help", "bantuan"));
                for (Map.Entry<String, Action> entry : group.actions.entrySet()) {
                    if (entry.getValue().visible(admin)) values.add(entry.getKey());
                }
                if (group.name.equals("settings")) values.addAll(kr.newgodwar.gui.SettingsPage.suggestions());
                return values;
            }
            Action action = group.actions.get(lower(args[index]));
            if (action == null) {
                if (group.name.equals("settings") && kr.newgodwar.gui.SettingsPage.parse(args[index]) != null) return null;
                if (group.name.equals("ability") || (group.name.equals("team") && kr.newgodwar.game.GodTeam.parse(args[index]) != null)) return null;
                return Collections.emptyList();
            }
            if (!action.visible(admin)) return Collections.emptyList();
            if (action.child == null) return null;
            group = action.child;
        }
        return null;
    }

    static String preferredPath(String command) {
        for (Group group : ROOTS.values()) {
            for (Action action : group.actions.values()) {
                if (action.child == null && action.target.equals(command)) return group.name + " " + action.name;
                if (action.child != null) {
                    for (Action nested : action.child.actions.values()) {
                        if (nested.target.equals(command)) return group.name + " " + action.name + " " + nested.name;
                    }
                }
            }
        }
        return command;
    }

    private static boolean isHelp(String value) {
        return value.equals("help") || value.equals("h") || value.equals("?") || (value.equals("\ub3c4\uc6c0\ub9d0") || value.equals("bantuan"));
    }

    private static String[] replacePrefix(String target, String[] args, int start) {
        String[] prefix = target.split(" ");
        String[] result = Arrays.copyOf(prefix, prefix.length + args.length - start);
        System.arraycopy(args, start, result, prefix.length, args.length - start);
        return result;
    }

    private static String lower(String value) { return value.toLowerCase(Locale.ROOT); }

    static final class Result {
        final String[] args;
        final Group help;
        final String path;
        final boolean abilityView;
        Result(String[] args, Group help, String path) { this(args, help, path, false); }
        Result(String[] args, Group help, String path, boolean abilityView) {
            this.args = args; this.help = help; this.path = path; this.abilityView = abilityView;
        }
    }

    static final class Group {
        final String name;
        final String title;
        final String fallback;
        final Map<String, Action> actions = new LinkedHashMap<String, Action>();
        Group(String name, String title, String fallback) { this.name = name; this.title = title; this.fallback = fallback; }
        void action(String name, String description, String target, String... aliases) {
            if (CommandCatalog.find(target) == null) throw new IllegalStateException("Unknown command target: " + target);
            put(new Action(name, description, target, CommandCatalog.requiresAdmin(target), null), aliases);
        }
        void group(String name, Group child, String... aliases) {
            put(new Action(name, child.title + " (kelola)", null, true, child), aliases);
        }
        void put(Action action, String[] aliases) {
            actions.put(action.name, action);
            for (String alias : aliases) actions.put(alias, action);
        }
        boolean visible(boolean admin) {
            for (Action action : actions.values()) if (action.visible(admin)) return true;
            return false;
        }
    }

    static final class Action {
        final String name;
        final String description;
        final String target;
        final boolean admin;
        final Group child;
        Action(String name, String description, String target, boolean admin, Group child) {
            this.name = name; this.description = description; this.target = target; this.admin = admin; this.child = child;
        }
        boolean visible(boolean isAdmin) { return child == null ? isAdmin || !admin : child.visible(isAdmin); }
    }
}
