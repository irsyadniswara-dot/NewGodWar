package kr.newgodwar.command;

import kr.newgodwar.gui.SettingsPage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/** Role-specific quick help and paginated command references. */
final class CommandHelp {
    private static final int PAGE_SIZE = 5;

    private CommandHelp() { }

    static void show(CommandSender sender, String[] terms) {
        Query query = Query.parse(terms);
        if (query == null) {
            sender.sendMessage("§cHalaman harus berupa angka 1 atau lebih. Contoh: /gw help ability 2");
            return;
        }
        boolean admin = sender.hasPermission("newgodwar.admin");
        if (query.text.isEmpty() && !query.explicitPage) { overview(sender, admin); return; }
        String topic = query.text.isEmpty() ? "all" : query.text;
        List<Row> rows = rows(topic, admin);
        if (rows.isEmpty()) {
            sender.sendMessage("§eTidak ada hasil pencarian di antara perintah yang tersedia: §f" + topic);
            HelpChat.send(sender, "§e[Lihat perintah dasar] §7/gw", "/gw", "Kembali ke perintah yang sering dipakai", true);
            return;
        }
        render(sender, title(topic), rows, query.page, "/gw help " + topic);
    }

    static void group(CommandSender sender, CommandTree.Group group, String path, String[] pageArguments) {
        boolean admin = sender.hasPermission("newgodwar.admin");
        if (!group.visible(admin)) { sender.sendMessage("§cKamu butuh izin admin."); return; }
        Query query = Query.parse(pageArguments);
        if (query == null || !query.text.isEmpty()) {
            sender.sendMessage("§cPenggunaan: /gw " + path + " help [halaman]");
            return;
        }
        render(sender, group.title, groupRows(group, path, admin), query.page, "/gw " + path + " help");
    }

    static void gui(CommandSender sender, String[] pageArguments) {
        if (!sender.hasPermission("newgodwar.admin")) { sender.sendMessage("§cKamu butuh izin admin."); return; }
        Query query = Query.parse(pageArguments);
        if (query == null || !query.text.isEmpty()) { sender.sendMessage("§cPenggunaan: /gw gui help [halaman]"); return; }
        render(sender, "pintasan-layar-setelan", guiRows(), query.page, "/gw gui help");
    }

    static List<String> complete(String[] terms, boolean admin) {
        List<String> values = new ArrayList<String>();
        if (terms.length <= 1) {
            values.addAll(CommandCatalog.helpTopics(admin));
            if (admin) values.addAll(Arrays.asList("gui", "layar"));
            for (CommandCatalog.Entry entry : CommandCatalog.helpEntries(admin, "")) values.add(CommandTree.preferredPath(entry.name));
            for (int page = 1; page <= pages(rows("all", admin).size()); page++) values.add(String.valueOf(page));
        } else {
            String topic = String.join(" ", Arrays.copyOf(terms, terms.length - 1));
            for (int page = 1; page <= pages(rows(topic, admin).size()); page++) values.add(String.valueOf(page));
            for (CommandCatalog.Entry entry : CommandCatalog.helpEntries(admin, "")) {
                String path = CommandTree.preferredPath(entry.name);
                if (path.startsWith(topic + " ")) values.add(path.substring(topic.length() + 1));
            }
        }
        return new ArrayList<String>(new LinkedHashSet<String>(values));
    }

    static List<String> groupPages(CommandTree.Group group, String path, boolean admin) {
        List<String> values = new ArrayList<String>();
        if (!group.visible(admin)) return values;
        for (int page = 1; page <= pages(groupRows(group, path, admin).size()); page++) values.add(String.valueOf(page));
        return values;
    }

    private static void overview(CommandSender sender, boolean admin) {
        HelpChat.header(sender, admin ? "Perintah admin" : "perintah-pemain", 1, 1, -1);
        List<Row> playerRows = playerRows();
        if (admin) {
            HelpChat.section(sender, "permainan-dasar", false);
            for (int index : new int[] {0, 1, 2}) quick(sender, playerRows.get(index));
            HelpChat.section(sender, "khusus-admin·operasional-game", true);
            quick(sender, quickRow("settings", "/gw gui", "[layar]"));
            quick(sender, quickRow("autoteam", "/gw autoteam", ""));
            quick(sender, quickRow("start", "/gw start", ""));
            quick(sender, quickRow("stop", "/gw stop", ""));
        } else {
            for (int index : new int[] {0, 1, 2, 5, 7}) quick(sender, playerRows.get(index));
        }
        if (admin) {
            HelpChat.topics(sender, "perintah-pemain", "player", "game", "game", "Layar setelan", "gui");
        } else {
            HelpChat.topics(sender, "kemampuan", "ability", "tim", "team", "game", "game");
        }
        HelpChat.topics(sender, "semua", "all", "Perintah pintasan", "shortcuts");
        sender.sendMessage("§7 Untuk mencari lebih banyak: §f/gw help <kata kunci>");
        sender.sendMessage(sender instanceof Player
            ? "§8 Klik perintah untuk memasukkannya ke kolom chat. <wajib> [opsional]"
            : "§8 <wajib> [opsional]");
    }

    static void unknown(CommandSender sender, String token) {
        boolean admin = sender.hasPermission("newgodwar.admin");
        sender.sendMessage("§cPerintah tidak dikenal: §f/gw " + token);
        List<String> suggestions = CommandCatalog.suggest(token, admin);
        if (suggestions.isEmpty()) {
            HelpChat.section(sender, "Perintah yang sering dipakai", false);
            quick(sender, quickRow("ability", "/a", "[pemain]"));
            quick(sender, quickRow("status", "/gw status", ""));
            if (admin) quick(sender, quickRow("settings", "/gw gui", "[layar]"));
        } else {
            HelpChat.section(sender, "Perintah yang ingin kamu ketik", false);
            for (String name : suggestions) {
                CommandCatalog.Entry entry = CommandCatalog.find(name);
                quick(sender, quickRow(name, "/gw " + name, entry.arguments));
            }
        }
        HelpChat.send(sender, "§e[Lihat semua perintah dasar] §7/gw", "/gw", "Lihat perintah dasar sesuai izinmu", true);
    }

    private static List<Row> playerRows() {
        List<Row> rows = new ArrayList<Row>();
        rows.add(quickRow("ability", "/a", "[pemain]"));
        rows.add(quickRow("yes", "/gw yes", ""));
        rows.add(quickRow("no", "/gw no", ""));
        rows.add(quickRow("abilities", "/gw abilities", "[kata kunci]"));
        rows.add(quickRow("target", "/x", "<pemain>"));
        rows.add(new Row("/tc[pesan]", "Chat tim · tanpa pesan untuk menyalakan/mematikan", "/tc", false, "/teamchat, /timchat"));
        rows.add(quickRow("info", "/gw info", "[tim]"));
        rows.add(quickRow("status", "/gw status", ""));
        rows.add(quickRow("tips", "/gw tips", ""));
        rows.add(quickRow("gamble", "/gw gamble", ""));
        return rows;
    }

    private static Row quickRow(String name, String input, String arguments) {
        return quickRow(name, input, arguments, null);
    }

    private static Row quickRow(String name, String input, String arguments, String summary) {
        CommandCatalog.Entry entry = CommandCatalog.find(name);
        return new Row(input + (arguments.isEmpty() ? "" : " " + arguments), summary == null ? entry.description : summary, input, entry.admin,
            entry.description + "\n/gw " + CommandTree.preferredPath(entry.name) + (entry.arguments.isEmpty() ? "" : " " + entry.arguments));
    }

    private static void quick(CommandSender sender, Row row) {
        HelpChat.send(sender, (row.admin ? "§6 " : "§b ") + row.usage + " §8— §f" + row.description,
            row.input + " ", "§f" + row.description + "\n§7" + row.detail, false);
    }

    private static List<Row> rows(String topic, boolean admin) {
        String lower = topic.toLowerCase(Locale.ROOT);
        if (lower.equals("player") || (lower.equals("\uc720\uc800") || lower.equals("pemain"))) return playerRows();
        if (lower.equals("gui") || (lower.equals("\ud654\uba74") || lower.equals("layar")) || (lower.equals("\uba54\ub274") || lower.equals("menu"))) return admin ? guiRows() : new ArrayList<Row>();
        if (lower.equals("world") || (lower.equals("\uc6d4\ub4dc") || lower.equals("world")) || lower.equals("worlds")) return admin ? worldRows() : new ArrayList<Row>();
        if (lower.equals("map") || (lower.equals("\ub9f5") || lower.equals("map")) || lower.equals("maps") || (lower.equals("\uc9c0\ub3c4") || lower.equals("peta"))) return admin ? mapRows() : new ArrayList<Row>();
        String treeTopic = lower.equals("admin") || (lower.equals("\uad00\ub9ac") || lower.equals("admin")) ? "server" : lower;
        String[] path = (treeTopic + " help").split(" ");
        CommandTree.Result route = CommandTree.resolve(path);
        if (route.help != null && route.help.visible(admin) && route.path.split(" ").length == path.length - 1) {
            return groupRows(route.help, route.help.name.equals("cooldown") ? "ability cooldown" : route.path, admin);
        }
        List<Row> result = new ArrayList<Row>();
        for (CommandCatalog.Entry entry : CommandCatalog.helpEntries(admin, topic)) {
            String preferred = CommandTree.preferredPath(entry.name);
            String usage = "/gw " + preferred + (entry.arguments.isEmpty() ? "" : " " + entry.arguments);
            String shortcut = entry.shortcut == null ? "/gw " + entry.name : "/" + entry.shortcut;
            if (CommandCatalog.isShortcuts(lower)) usage = shortcut + (entry.arguments.isEmpty() ? "" : " " + entry.arguments);
            result.add(new Row(usage, entry.description, CommandCatalog.isShortcuts(lower) ? shortcut : "/gw " + preferred, entry.admin,
                "Pintasan: " + shortcut + "\nAlias: " + String.join(", ", entry.aliases)));
        }
        if (admin && (lower.equals("all") || (lower.equals("\uc804\uccb4") || lower.equals("semua")) || !CommandCatalog.helpTopics(true).contains(lower))) {
            List<Row> reference = new ArrayList<Row>(worldRows());
            reference.addAll(mapRows());
            reference.addAll(guiRows());
            for (Row row : reference) {
                if (lower.equals("all") || (lower.equals("\uc804\uccb4") || lower.equals("semua")) || row.matches(lower)) result.add(row);
            }
        }
        if (CommandCatalog.isShortcuts(lower) || lower.equals("all") || (lower.equals("\uc804\uccb4") || lower.equals("semua")) || lower.equals("general") || (lower.equals("\uae30\ubcf8") || lower.equals("dasar"))) {
            result.add(new Row("/a [player]", "Lihat kemampuan sendiri / kemampuan satu tim", "/a", false, "Lihat semua perintah kemampuan dengan /a help"));
            result.add(new Row("/tc [message]", "Kirim chat tim · jika dikosongkan, ganti mode", "/tc", false, "/teamchat, /timchat"));
            result.add(new Row("/x <player>", "Pilih target kemampuan tipe target", "/x", false, "/gw ability target <player>"));
        }
        LinkedHashMap<String, Row> unique = new LinkedHashMap<String, Row>();
        for (Row row : result) unique.put(row.usage, row);
        return new ArrayList<Row>(unique.values());
    }

    private static List<Row> groupRows(CommandTree.Group group, String path, boolean admin) {
        List<Row> rows = new ArrayList<Row>();
        for (CommandTree.Action action : new LinkedHashSet<CommandTree.Action>(group.actions.values())) {
            if (!action.visible(admin)) continue;
            if (action.child != null) {
                rows.add(new Row("/gw " + path + " " + action.name + " help", action.description, "/gw " + path + " " + action.name + " help", true, "Lihat sub-aksi"));
            } else {
                CommandCatalog.Entry entry = CommandCatalog.find(action.target);
                String usage = "/gw " + path + " " + action.name + (entry.arguments.isEmpty() ? "" : " " + entry.arguments);
                String shortcut = entry.shortcut == null ? "/gw " + entry.name : "/" + entry.shortcut;
                rows.add(new Row(usage, entry.description, "/gw " + path + " " + action.name, entry.admin, "Pintasan: " + shortcut + "\nAlias: " + String.join(", ", entry.aliases)));
            }
        }
        return rows;
    }

    private static List<Row> guiRows() {
        List<Row> rows = new ArrayList<Row>();
        for (SettingsPage page : SettingsPage.values()) {
            rows.add(new Row("/gw gui " + page.id() + (page == SettingsPage.TEAM ? " [team]" : ""),
                page.title() + " · " + page.description(), "/gw gui " + page.id(), true,
                "Pintasan: /gmenu " + page.id() + "\n/gw settings open " + page.id()));
        }
        return rows;
    }

    private static List<Row> worldRows() {
        List<Row> rows = new ArrayList<Row>();
        reference(rows, "world list", "Daftar world yang dimuat dan folder yang bisa dimuat");
        reference(rows, "world gui", "Buka layar pengaturan world (/gw gui world)");
        reference(rows, "world game <world|clear>", "Tentukan / lepas world game");
        reference(rows, "map <world>", "Pilih map game · pakai pengaturan spawn dan jantung per map");
        reference(rows, "world create <world> [normal|flat|void]", "Buat world baru");
        reference(rows, "world load <world> [normal|flat|void]", "Muat world yang sudah ada");
        reference(rows, "world copy <sourceWorld> <newWorld> [normal|flat|void]", "Salin world");
        reference(rows, "world tp <world> [player]", "Pindahkan diri sendiri atau pemain yang ditentukan");
        reference(rows, "world lobby [player]", "Pindah ke lobby yang tersimpan");
        reference(rows, "world unload <world> [save]", "Unload world yang tidak ada pemainnya");
        reference(rows, "world backup create [nama]", "Simpan world target backup yang telah diatur");
        reference(rows, "world backup list", "Daftar backup tersimpan");
        reference(rows, "world backup load <nama> [newWorld]", "Muat backup sebagai world baru");
        reference(rows, "world delete <world> confirm", "Hapus world dan foldernya · wajib confirm");
        return rows;
    }

    private static List<Row> mapRows() {
        List<Row> rows = new ArrayList<Row>();
        reference(rows, "map list", "Cek map yang tersedia dan pilihan saat ini");
        reference(rows, "map select <world>", "Pilih map game · dimuat otomatis jika perlu");
        reference(rows, "map clear", "Lepas map yang dipilih");
        reference(rows, "setup spawn <team>", "Daftarkan spawn tim di map yang dipilih");
        reference(rows, "setup temple <team>", "Daftarkan Jantung Diamond di map yang dipilih");
        return rows;
    }

    private static void reference(List<Row> rows, String usage, String description) {
        String input = usage.split(" [<\\[]", 2)[0];
        rows.add(new Row("/gw " + usage, description, "/gw " + input, true, "Isi argumen <wajib> [opsional] lalu ketik."));
    }

    private static void render(CommandSender sender, String title, List<Row> rows, int requestedPage, String prefix) {
        int pages = pages(rows.size());
        int page = Math.min(requestedPage, pages);
        HelpChat.header(sender, title, page, pages, rows.size());
        sender.sendMessage(sender instanceof Player
            ? "§8 Klik untuk mengetik · arahkan mouse untuk melihat pintasan"
            : "§8 <wajib> [opsional] · perintah pintasan: /gw help shortcuts");
        for (int index = (page - 1) * PAGE_SIZE; index < Math.min(rows.size(), page * PAGE_SIZE); index++) {
            Row row = rows.get(index);
            if (index == (page - 1) * PAGE_SIZE || row.admin != rows.get(index - 1).admin) {
                HelpChat.section(sender, row.admin ? "khusus-admin" : "perintah-pemain", row.admin);
            }
            quick(sender, row);
        }
        HelpChat.footer(sender, prefix, page, pages);
    }

    private static int pages(int count) { return Math.max(1, (count + PAGE_SIZE - 1) / PAGE_SIZE); }

    private static String title(String topic) {
        topic = topic.toLowerCase(Locale.ROOT);
        if (topic.equals("all") || (topic.equals("\uc804\uccb4") || topic.equals("semua"))) return "semua-perintah";
        if (topic.equals("player") || (topic.equals("\uc720\uc800") || topic.equals("pemain"))) return "perintah-dasar-pemain";
        if (CommandCatalog.isShortcuts(topic)) return "Perintah pintasan";
        if (topic.equals("gui") || (topic.equals("\ud654\uba74") || topic.equals("layar"))) return "pintasan-layar-setelan";
        if (topic.equals("world") || (topic.equals("\uc6d4\ub4dc") || topic.equals("world")) || topic.equals("worlds")) return "kelola-world";
        if (topic.equals("map") || (topic.equals("\ub9f5") || topic.equals("map")) || topic.equals("maps")) return "pilih-map";
        CommandTree.Result route = CommandTree.resolve((topic + " help").split(" "));
        if (route.help != null) return route.help.title;
        return "Cari: " + topic;
    }

    private static final class Row {
        final String usage, description, input, detail;
        final boolean admin;
        Row(String usage, String description, String input, boolean admin, String detail) {
            this.usage = usage; this.description = description; this.input = input; this.admin = admin; this.detail = detail;
        }
        boolean matches(String query) {
            String text = (usage + " " + description + " " + detail).toLowerCase(Locale.ROOT);
            for (String token : query.split("\\s+")) if (!text.contains(token)) return false;
            return true;
        }
    }

    static final class Query {
        final String text;
        final int page;
        final boolean explicitPage;
        Query(String text, int page, boolean explicitPage) { this.text = text; this.page = page; this.explicitPage = explicitPage; }
        static Query parse(String[] terms) {
            int length = terms.length;
            int page = 1;
            boolean explicit = length > 0 && terms[length - 1].matches("-?\\d+");
            if (explicit) {
                try { page = Integer.parseInt(terms[--length]); } catch (NumberFormatException ignored) { return null; }
                if (page < 1) return null;
            }
            return new Query(String.join(" ", Arrays.copyOf(terms, length)), page, explicit);
        }
    }
}
