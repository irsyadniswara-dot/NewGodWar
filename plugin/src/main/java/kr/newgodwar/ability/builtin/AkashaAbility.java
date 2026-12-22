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
    id = "akasha",
    name = "Akasha",
    description = "Memberi kenikmatan pada sekutu dan penderitaan pada musuh.",
    normalSkill = "Blaze Rod klik kiri: memberi dirimu dan sekutu dalam radius 20 blok Speed dan Regeneration selama 15 detik.",
    normalStoneCost = 10,
    normalCooldownSeconds = 60,
    advancedSkill = "Blaze Rod klik kanan: musuh dalam radius 10 blok terkena damage 4 dan Nausea 8 detik.",
    advancedStoneCost = 20,
    advancedCooldownSeconds = 80,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class AkashaAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .normal(EffectCue.HEAL)
        .advanced(EffectCue.POISON)
        .hit(EffectCue.POISON)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.HEAL, AbilityDesigns.AKASHIC_BOOK)
        .effect(EffectCue.POISON, AbilityDesigns.AKASHIC_CURSE)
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
            for (Player target : targets) {
                effect(context, target, "NAUSEA", "CONFUSION", 8, 0);
                damage(context, target, 4.0D, player);
            }
        }
    }
}
