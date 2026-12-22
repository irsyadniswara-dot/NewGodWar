package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "heojun",
    name = "Heo Jun",
    description = "Menghapus status buruk yang fatal dengan Donguibogam dan memulihkan sekutu dalam jumlah besar.",
    normalSkill = "Klik kiri Blaze Rod: Memulihkan 4 HP sekutu yang kamu lihat dalam 12 blok dan menghapus efek buruk. Jika sambil sneak, kamu menyembuhkan diri sendiri.",
    normalStoneCost = 8,
    normalCooldownSeconds = 25,
    advancedSkill = "Klik kanan Blaze Rod: Memulihkan penuh dirimu dan sekutu radius 10 blok, menghapus efek buruk, lalu memberi Absorption II dan Regeneration II 12 detik serta Resistance 10 detik.",
    advancedStoneCost = 64,
    advancedCooldownSeconds = 320,
    passiveSkill = "Kebal damage Poison dan Wither, dan pemulihan yang diterima naik 35%.",
    grade = AbilityGrade.S
)
final class HeoJunAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HEALING)
        .normal(EffectCue.HEAL)
        .advanced(EffectCue.HEAL)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.HEAL, AbilityDesigns.HERBS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = player.isSneaking() ? player : targetPlayerInSight(context, player, 12, true);
        if (target == null || !useNormal(context, player)) {
            return;
        }
        restoreHealthApplied(context, target, 4.0D);
        cleanse(target);
        feedback.notice(context, target, "Donguibogam · Pulih / Hapus efek buruk", false, true);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 10, true);
        targets.add(player);
        if (!useAdvanced(context, player)) {
            return;
        }
        for (Player target : targets) {
            heal(context, target);
            cleanse(target);
            effect(context, target, "ABSORPTION", "ABSORPTION", 12, 1);
            effect(context, target, PotionEffectType.REGENERATION, 12, 1);
            effect(context, target, "RESISTANCE", "DAMAGE_RESISTANCE", 10, 0);
            feedback.notice(context, target, "Daecheobang · Pulih penuh / Pemurnian / Perlindungan", false, true);
        }
        player.sendMessage(ChatColor.GREEN + "Daecheobang dari Donguibogam menyelamatkan sekutumu.");
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.POISON
            || event.getCause() == EntityDamageEvent.DamageCause.WITHER) {
            event.setCancelled(true);
        }
    }

    @Override
    public void onRegainHealth(AbilityPlayerContext context, EntityRegainHealthEvent event) {
        event.setAmount(event.getAmount() * 1.35D);
    }

    private void cleanse(Player player) {
        player.removePotionEffect(PotionEffectType.POISON);
        player.removePotionEffect(PotionEffectType.WITHER);
        player.removePotionEffect(PotionEffectType.HUNGER);
        player.removePotionEffect(PotionEffectType.BLINDNESS);
        player.removePotionEffect(PotionEffectType.WEAKNESS);
        player.removePotionEffect(PotionEffectType.CONFUSION);
        removeEffect(player, "SLOWNESS", "SLOW");
        removeEffect(player, "MINING_FATIGUE", "SLOW_DIGGING");
    }
}
