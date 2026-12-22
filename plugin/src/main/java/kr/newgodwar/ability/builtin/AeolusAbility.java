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
    id = "aeolus",
    name = "Aeolus",
    description = "Membantu gerak sekutu di pertempuran pulau dan mendorong musuh ke luar.",
    normalSkill = "Blaze Rod klik kiri: memberi dirimu dan sekutu dalam radius 20 blok Speed dan Regeneration 15 detik.",
    normalStoneCost = 10,
    normalCooldownSeconds = 60,
    advancedSkill = "Blaze Rod klik kanan: mendorong musuh dalam radius 10 blok dan memberi Weakness/Slowness 8 detik.",
    advancedStoneCost = 24,
    advancedCooldownSeconds = 170,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class AeolusAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.WIND)
        .normal(EffectCue.HEAL)
        .advanced(EffectCue.WIND)
        .hit(EffectCue.WIND)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.WIND, AbilityDesigns.GALE)
        .effect(EffectCue.HEAL, AbilityDesigns.WIND_HEAL)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            teamBuff(context, player);
        }
    }

    private void teamBuff(AbilityPlayerContext context, Player player) {
        List<Player> targets = nearbyPlayers(context, player, 20, true);
        targets.add(player);
        for (Player target : targets) {
            effect(context, target, PotionEffectType.SPEED, 15, 0);
            effect(context, target, PotionEffectType.REGENERATION, 15, 0);
            feedback.notice(context, target, "Angin Sepoi · Speed / Regeneration 15 detik", false, true);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 10, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useAdvanced(context, player)) {
            push(context, player, targets, 2.4D, 20L);
            for (Player target : targets) {
                effect(context, target, PotionEffectType.WEAKNESS, 8, 0);
                effect(context, target, "SLOWNESS", "SLOW", 8, 0);
            }
        }
    }
}
