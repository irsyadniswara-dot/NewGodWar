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
    id = "witch",
    name = "Witch",
    description = "Mengutuk musuh di sekitar dan penyerang.",
    normalSkill = "Klik kiri Blaze Rod: mengutuk musuh dalam radius 10 blok dengan Hunger, Poison, Slowness, dan Mining Fatigue selama 12 detik.",
    normalStoneCost = 15,
    normalCooldownSeconds = 60,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Saat diserang, ada peluang sekitar 7% mengutuk penyerang dengan kutukan yang sama.",
    grade = AbilityGrade.A
)
final class WitchAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .normal(EffectCue.POISON)
        .hit(EffectCue.POISON)
        .effect(EffectCue.POISON, AbilityDesigns.CAULDRON)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 10, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useNormal(context, player)) {
            curse(context, targets);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && oneIn(14)) {
            curse(context, opponent);
        }
    }

    private void curse(AbilityPlayerContext context, List<Player> players) {
        for (Player player : players) {
            curse(context, player);
        }
    }

    private void curse(AbilityPlayerContext context, Player player) {
        boolean applied = appliedEffect(context, player, PotionEffectType.HUNGER, 12, 0);
        applied |= appliedEffect(context, player, PotionEffectType.POISON, 12, 0);
        applied |= appliedEffect(context, player, "SLOWNESS", "SLOW", 12, 0);
        applied |= appliedEffect(context, player, "MINING_FATIGUE", "SLOW_DIGGING", 12, 0);
        if (applied) feedback.castCue(context, context.player(), EffectCue.POISON);
    }
}
