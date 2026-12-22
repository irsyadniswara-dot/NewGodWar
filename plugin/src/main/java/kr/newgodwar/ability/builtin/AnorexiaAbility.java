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
    id = "anorexia",
    name = "Anoreksia",
    description = "Rasa lapar tetap di setengah.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Hunger selalu dikunci di 10 (setengah). Kamu tidak akan kelaparan, tapi tidak ada regenerasi alami dari rasa lapar.",
    grade = AbilityGrade.C
)
final class AnorexiaAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.NATURE)
        .passive(EffectCue.HUNGER)
        .effect(EffectCue.HUNGER, AbilityDesigns.HUNGER_BALANCE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onAssign(AbilityPlayerContext context) {
        context.player().setFoodLevel(10);
    }

    @Override
    public void onFoodLevelChange(AbilityPlayerContext context, FoodLevelChangeEvent event) {
        event.setFoodLevel(10);
        feedback.passive(context, "Keseimbangan Lapar · 10/20");
    }
}
