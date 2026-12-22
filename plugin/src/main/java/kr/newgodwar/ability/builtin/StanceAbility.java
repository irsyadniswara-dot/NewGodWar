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
    id = "stance",
    name = "Stance",
    description = "Tidak terdorong oleh serangan pemain lain.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Meski terkena serangan jarak dekat atau proyektil, kamu hanya menerima damage tanpa knockback.",
    grade = AbilityGrade.B
)
final class StanceAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .passive(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.ANCHOR)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean applyingStanceDamage;

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker || applyingStanceDamage) {
            return;
        }
        double damage = event.getDamage();
        event.setCancelled(true);
        feedback.passive(context, "Pendirian Teguh");
        context.plugin().abilities().rememberDamageSource(context.player(), opponent);
        applyingStanceDamage = true;
        try {
            context.player().damage(damage);
        } finally {
            applyingStanceDamage = false;
        }
    }
}
