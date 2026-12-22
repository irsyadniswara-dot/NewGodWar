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
    id = "zet",
    name = "Mesin Jet",
    description = "Saat terkena damage api, kamu melaju dengan kecepatan tinggi.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Jika terkena damage api saat tidak punya Speed, ada peluang 50 persen mendapat Speed II selama 8 detik.",
    grade = AbilityGrade.B
)
final class ZetAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .hit(EffectCue.FIRE)
        .passive(EffectCue.WIND)
        .effect(EffectCue.WIND, AbilityDesigns.JET_EXHAUST)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (fire(event.getCause()) && !context.player().hasPotionEffect(PotionEffectType.SPEED) && RANDOM.nextBoolean()) {
            if (appliedEffect(context, context.player(), PotionEffectType.SPEED, 8, 1))
                feedback.passive(context, "Dorongan Jet · Speed II");
        }
    }
}
