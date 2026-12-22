package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "thisisfine",
    name = "Baik-Baik Saja",
    description = "Tetap tenang bertahan di tengah api dan membakar sekitar.",
    normalSkill = "Klik kiri Blaze Rod: mendapat Fire Resistance 12 detik dan membakar musuh dalam radius 7 blok selama 5 detik.",
    normalStoneCost = 12,
    normalCooldownSeconds = 55,
    advancedSkill = "Klik kanan Blaze Rod: memadamkan api, memulihkan 6 HP, dan mendapat Resistance 8 detik.",
    advancedStoneCost = 20,
    advancedCooldownSeconds = 95,
    passiveSkill = "Mengabaikan damage api, dan saat terkena api kamu mendapat Speed 6 detik.",
    grade = AbilityGrade.B
)
final class ThisIsFineAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .normal(EffectCue.FIRE)
        .advanced(EffectCue.HEAL)
        .hit(EffectCue.FIRE)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.FIRE, AbilityDesigns.EMBERS)
        .effect(EffectCue.HEAL, AbilityDesigns.TEACUP)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 7, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useNormal(context, player)) {
            effect(context, player, PotionEffectType.FIRE_RESISTANCE, 12, 0);
            for (Player target : targets) {
                ignite(context, target, 100);
            }
            player.sendMessage(ChatColor.GOLD + "Baik-baik saja. Semuanya baik-baik saja.");
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useAdvanced(context, player)) {
            player.setFireTicks(0);
            restoreHealthApplied(context, player, 6.0D);
            effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 8, 0);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (fire(event.getCause())) {
            event.setCancelled(true);
            effect(context, context.player(), PotionEffectType.SPEED, 6, 0);
        }
    }
}
