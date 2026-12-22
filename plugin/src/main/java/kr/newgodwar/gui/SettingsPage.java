package kr.newgodwar.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Public navigation destinations; confirmation dialogs are intentionally not destinations. */
public enum SettingsPage {
    MAIN("main", "Pengaturan Utama", "Seluruh menu pengaturan", SettingsView.MAIN, "home", "utama"),
    GAME("game", "Jalannya Game", "Syarat mulai, undian kemampuan, pemberian item, mulai/akhiri", SettingsView.GAME, "game", "progres"),
    TEAM("team", "tim", "Pembagian tim dan registrasi spawn·jantung", SettingsView.TEAM, "teams", "tim"),
    WORLD("world", "world", "World game, reset, waktu, kesulitan", SettingsView.WORLD, "world", "map"),
    CORE("core", "Proteksi Jantung", "Syarat hancur jantung dan waktu pelepasan proteksi", SettingsView.WORLD_CORE, "core", "jantung"),
    RULES("rules", "Gamerule World", "Item saat mati, waktu·cuaca, tampilan koordinat", SettingsView.WORLD_RULES, "gamerule", "aturangame"),
    PROTECTION("protection", "Proteksi Core", "Waktu izin hancur jantung per pickaxe", SettingsView.PICKAXE_UNLOCK, "pickaxe", "proteksi", "beliung"),
    DISPLAY("display", "Tampilan / Efek", "Tekstur menu, pesan, efek kemampuan", SettingsView.DISPLAY, "tampilan", "layar", "efek"),
    COMBAT("combat", "Tempur / Respawn", "URF, kill time, team kill, respawn·eliminasi", SettingsView.COMBAT, "urf", "tempur", "respawn", "urf"),
    GAMBLING("gambling", "judi", "Penggunaan judi, harga, hadiah", SettingsView.GAMBLING, "gamble", "judi"),
    REWARDS("rewards", "Peluang Judi", "Ubah peluang menang tiap hadiah", SettingsView.GAMBLING_NORMAL, "reward", "chance", "hadiah", "peluang"),
    ITEMS("items", "Item bawaan", "Penyimpanan item awal", null, "kit", "starteritems", "itemdasar", "itemawal");

    private final String id;
    private final String title;
    private final String description;
    final SettingsView view;
    private final List<String> aliases;

    SettingsPage(String id, String title, String description, SettingsView view, String... aliases) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.view = view;
        this.aliases = Arrays.asList(aliases);
    }

    public String id() { return id; }
    public String title() { return title; }
    public String description() { return description; }

    public static SettingsPage parse(String token) {
        String lower = token == null ? "" : token.toLowerCase(Locale.ROOT);
        for (SettingsPage page : values()) {
            if (page.id.equals(lower) || page.aliases.contains(lower)) return page;
        }
        return null;
    }

    public static List<String> suggestions() {
        List<String> result = new ArrayList<String>();
        for (SettingsPage page : values()) {
            result.add(page.id);
            result.addAll(page.aliases);
        }
        return result;
    }
}
