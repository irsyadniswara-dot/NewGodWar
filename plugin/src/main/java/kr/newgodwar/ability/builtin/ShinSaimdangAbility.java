package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "shinsaimdang",
    name = "Shin Saimdang",
    description = "Melindungi dan menyembuhkan sekutu dengan lukisan anggrek untuk menjaga barisan depan.",
    normalSkill = "Klik kiri Blaze Rod: membentangkan lukisan anggrek dan memberi dirimu serta sekutu dalam radius 8 blok Absorption I (HP tambahan 4) selama 6 detik.",
    normalStoneCost = 8,
    normalCooldownSeconds = 25,
    advancedSkill = "Klik kanan Blaze Rod: memulihkan 5 HP dirimu dan sekutu dalam radius 8 blok, serta memberi Regeneration 8 detik.",
    advancedStoneCost = 20,
    advancedCooldownSeconds = 115,
    passiveSkill = "Saat diserang, ada peluang 20% memberi penyerang Weakness 8 detik.",
    grade = AbilityGrade.B
)
final class ShinSaimdangAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.NATURE)
        .advanced(EffectCue.HEAL)
        .normal(EffectCue.GUARD)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.GUARD, AbilityDesigns.INK_ORCHID)
        .effect(EffectCue.HEAL, AbilityDesigns.INK_ORCHID)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (!useNormal(context, player)) {
            return;
        }
        List<Player> targets = nearbyPlayers(context, player, 8, true);
        targets.add(player);
        for (Player target : targets) effect(context, target, "ABSORPTION", "ABSORPTION", 6, 0);
        player.sendMessage(ChatColor.LIGHT_PURPLE + "Lukisan anggrek menyelimuti sekutu.");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 8, true);
        targets.add(player);
        if (!useAdvanced(context, player)) {
            return;
        }
        for (Player target : targets) {
            restoreHealthApplied(context, target, 5.0D);
            effect(context, target, PotionEffectType.REGENERATION, 8, 0);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && oneIn(5)) {
            effect(context, opponent, PotionEffectType.WEAKNESS, 8, 0);
        }
    }
}
