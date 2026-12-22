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
    id = "ares",
    name = "Ares",
    description = "Damage serangan naik besar dan ada peluang menghindari serangan yang diterima.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Damage serangan naik 40%, dan saat diserang kamu menghindar dengan peluang 10%.",
    grade = AbilityGrade.S
)
final class AresAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.COMBAT)
        .hit(EffectCue.SLASH)
        .passive(EffectCue.WIND)
        .effect(EffectCue.SLASH, AbilityDesigns.WAR_BLADES)
        .effect(EffectCue.WIND, AbilityDesigns.GALE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker) {
            event.setDamage(event.getDamage() * 1.4D);
            confirmedAttack(context, event, opponent);
        } else if (oneIn(10)) {
            event.setCancelled(true);
            feedback.passive(context, "Menghindar Total");
        }
    }
}
