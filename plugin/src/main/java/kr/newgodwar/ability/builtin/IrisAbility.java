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
    id = "iris",
    name = "Iris",
    description = "Berpindah singkat ke posisi aman dan memberi sekutu bantuan bergerak.",
    normalSkill = "Klik kiri Blaze Rod: Berpindah ke posisi aman yang kamu lihat dalam 25 blok.",
    normalStoneCost = 14,
    normalCooldownSeconds = 55,
    advancedSkill = "Klik kanan Blaze Rod: Memberi dirimu dan sekutu radius 8 blok Speed 8 detik dan Regeneration 7 detik.",
    advancedStoneCost = 18,
    advancedCooldownSeconds = 95,
    passiveSkill = "Setelah teleport, kamu mendapat Speed selama 7 detik.",
    grade = AbilityGrade.A
)
final class IrisAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .advanced(EffectCue.HEAL)
        .hit(EffectCue.PORTAL)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.PORTAL, AbilityDesigns.RAINBOW)
        .effect(EffectCue.HEAL, AbilityDesigns.RAINBOW)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (teleportNormalToSight(context, player, 25)) {
            effect(context, player, PotionEffectType.SPEED, 7, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 8, true);
        targets.add(player);
        if (useAdvanced(context, player)) {
            for (Player target : targets) {
                effect(context, target, PotionEffectType.SPEED, 8, 0);
                effect(context, target, PotionEffectType.REGENERATION, 7, 0);
                feedback.notice(context, target, "Berkah Pelangi · Speed 8 dtk / Regeneration 7 dtk", false, true);
            }
        }
    }
}
