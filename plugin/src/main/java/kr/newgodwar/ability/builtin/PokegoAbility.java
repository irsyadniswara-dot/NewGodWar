package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;
import kr.newgodwar.game.GodTeam;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;
@AbilityInfo(
    id = "pokego",
    name = "Pokémon GO",
    description = "Menjelajahi medan perang dengan cepat dan mendapatkan kemampuan lain saat menemukan area baru.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Mendapat Speed I selama menjelajah. Mengunjungi 16 zona berbeda berukuran 4×4 blok akan mengubahmu menjadi kemampuan acak. Bolak-balik di tempat yang sama, teleportasi, atau terbang tidak dihitung sebagai penjelajahan. Catatan penjelajahan tetap tersimpan meski kamu mati.",
    grade = AbilityGrade.C
)
final class PokegoAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.NATURE)
        .passive(EffectCue.WIND)
        .effect(EffectCue.WIND, AbilityDesigns.COMPASS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private final java.util.Set<String> visited = new java.util.LinkedHashSet<String>();

    @Override
    public void saveSession(org.bukkit.configuration.ConfigurationSection data) {
        super.saveSession(data);
        data.set("explored-regions", new java.util.ArrayList<String>(visited));
    }

    @Override
    public void loadSession(org.bukkit.configuration.ConfigurationSection data) {
        super.loadSession(data);
        visited.clear();
        for (String region : data.getStringList("explored-regions")) {
            if (region.matches("[0-9a-fA-F-]{36}:-?\\d+:-?\\d+") && visited.size() < 16) visited.add(region);
        }
    }

    @Override
    public void onAssign(AbilityPlayerContext context) { onTick(context); }

    @Override
    public void onTick(AbilityPlayerContext context) {
        effect(context, context.player(), PotionEffectType.SPEED, 3, 0);
    }

    @Override
    public void onRespawn(AbilityPlayerContext context, PlayerRespawnEvent event) {
        respawnEffect(context, PotionEffectType.SPEED, 3, 0);
    }

    @Override
    public void onMove(AbilityPlayerContext context, PlayerMoveEvent event) {
        if (event.isCancelled() || event instanceof PlayerTeleportEvent || event.getTo() == null
            || context.player().isFlying() || context.player().isGliding() || context.player().isInsideVehicle()
            || !event.getFrom().getWorld().equals(event.getTo().getWorld())) return;
        double distance = event.getFrom().distanceSquared(event.getTo());
        if (distance <= 0.01D || distance > 16.0D) return;
        boolean discovered = visit(event.getFrom());
        discovered |= visit(event.getTo());
        if (discovered) feedback.progress(context, "Area baru ditemukan · Eksplorasi " + visited.size() + "/16");
        if (visited.size() >= 16) {
            context.plugin().abilities().assignRandom(context.player());
            context.player().sendMessage(ChatColor.AQUA + "Penjelajahan selesai, kamu mendapat kemampuan baru!");
        }
    }

    private boolean visit(Location location) {
        return visited.size() < 16 && visited.add(location.getWorld().getUID() + ":"
            + Math.floorDiv(location.getBlockX(), 4) + ":" + Math.floorDiv(location.getBlockZ(), 4));
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = new java.util.ArrayList<String>(super.activeTimerLines());
        lines.add(ChatColor.AQUA + "Eksplorasi " + visited.size() + "/16 zona");
        return lines;
    }
}
