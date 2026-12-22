package kr.newgodwar.gui;

import org.bukkit.ChatColor;

enum SettingsView {
    MAIN(ChatColor.BLACK + "Pengaturan Utama"),
    STOP_CONFIRM(ChatColor.BLACK + "Konfirmasi Akhiri Game"),
    GAME(ChatColor.BLACK + "Pengaturan Jalannya Game"),
    TEAM(ChatColor.BLACK + "Pengaturan Tim"),
    TEAM_DETAIL(ChatColor.BLACK + "Pengaturan Detail Tim"),
    WORLD(ChatColor.BLACK + "Pengaturan World"),
    WORLD_CORE(ChatColor.BLACK + "Pengaturan Proteksi Jantung"),
    WORLD_RULES(ChatColor.BLACK + "Pengaturan Gamerule World"),
    PICKAXE_UNLOCK(ChatColor.BLACK + "Pengaturan Proteksi Core"),
    DISPLAY(ChatColor.BLACK + "Pengaturan Tampilan / Efek"),
    COMBAT(ChatColor.BLACK + "Pengaturan Tempur / Respawn"),
    GAMBLING(ChatColor.BLACK + "Pengaturan Judi"),
    GAMBLING_NORMAL(ChatColor.BLACK + "Peluang Judi");

    final String title;

    SettingsView(String title) {
        this.title = title;
    }
}
