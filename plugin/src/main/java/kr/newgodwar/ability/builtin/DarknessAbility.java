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
    id = "darkness",
    name = "Darkness",
    description = "Damage yang diterima berkurang besar, tapi kamu tidak bisa memberi damage lewat serangan.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Damage dari pemain lain berkurang 75% (bisa berbeda sesuai pengaturan server). Sebagai gantinya, damage serangan milikmu adalah 0.",
    grade = AbilityGrade.A
)
final class DarknessAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .passive(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.BLACK_ARMOR)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker) {
            event.setDamage(0.0D);
            return;
        }
        double multiplier = Math.max(0.0D, context.plugin().getConfig().getDouble(context.configPath("incoming-damage-multiplier"), 0.25D));
        event.setDamage(event.getDamage() * multiplier);
        feedback.passive(context, "Damage berkurang");
    }
}
