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
    id = "dionysus",
    name = "Dionysus",
    description = "Saat diserang, ada kemungkinan membuat penyerang mabuk.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Saat diserang, 10% kemungkinan memberi penyerang Slowness, Weakness, dan Nausea selama 12 detik.",
    grade = AbilityGrade.B
)
final class DionysusAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .hit(EffectCue.POISON)
        .effect(EffectCue.POISON, AbilityDesigns.WINE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && rollChance(2, 20)) {
            boolean applied = appliedEffect(context, opponent, "SLOWNESS", "SLOW", 12, 0);
            applied |= appliedEffect(context, opponent, PotionEffectType.WEAKNESS, 12, 0);
            applied |= appliedEffect(context, opponent, "NAUSEA", "CONFUSION", 12, 0);
            if (applied) feedback.castCue(context, context.player(), EffectCue.POISON);
        }
    }
}
