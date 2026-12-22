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
    id = "eris",
    name = "Eris",
    description = "Saat diserang, ada kemungkinan kecil memindahkan posisi penyerang dan mengacaukan pertempuran pulau.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Saat diserang, 12,5% kemungkinan memindahkan penyerang ke posisi 5 blok secara diagonal.",
    grade = AbilityGrade.B
)
final class ErisAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .hit(EffectCue.PORTAL)
        .effect(EffectCue.PORTAL, AbilityDesigns.DISCORD)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && oneIn(8)) {
            if (opponent.teleport(context.player().getLocation().add(5, 0, 5))) {
                feedback.castCue(context, context.player(), EffectCue.PORTAL);
                feedback.impact(context, opponent);
            }
        }
    }
}
