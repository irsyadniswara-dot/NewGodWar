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
    id = "bulter",
    name = "Butler",
    description = "Mencegah ledakan dari blok.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Mencegah ledakan yang berasal dari blok.",
    grade = AbilityGrade.C
)
final class BulterAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .hit(EffectCue.GUARD)
        .passive(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.SERVANT_WALL)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onBlockExplode(AbilityPlayerContext context, BlockExplodeEvent event) {
        if (event.isCancelled()) return;
        event.setCancelled(true);
        feedback.impact(context, event.getBlock().getLocation());
        Bukkit.broadcastMessage(ChatColor.GREEN + "Ledakan diredakan oleh Butler.");
    }
}
