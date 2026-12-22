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
    id = "reflection",
    name = "Refleksi",
    description = "Saat diserang, ada peluang tertentu untuk memantulkan damage yang diterima kepada penyerang.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Saat diserang, ada peluang 33% untuk memantulkan damage yang diterima kepada penyerang.",
    grade = AbilityGrade.A
)
final class ReflectionAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .hit(EffectCue.HIT)
        .passive(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.MIRROR)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean reflecting;

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && !reflecting && event.getFinalDamage() > 0.0D && oneIn(3)) {
            reflecting = true;
            try {
                damage(context, opponent, event.getFinalDamage(), context.player());
                feedback.passive(context, "Cermin Pembalasan");
            } finally {
                reflecting = false;
            }
        }
    }
}
