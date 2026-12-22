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
    id = "acidarcher",
    name = "Archer Panah Racun",
    description = "Pemanah yang menyebarkan racun, bukan damage, lewat panahnya.",
    normalSkill = "Blaze Rod klik kiri: membuat 2 Arrow.",
    normalStoneCost = 5,
    normalCooldownSeconds = 20,
    advancedSkill = "Blaze Rod klik kanan: membuat Bow.",
    advancedStoneCost = 15,
    advancedCooldownSeconds = 60,
    passiveSkill = "Musuh yang terkena panah diberi Poison 12 detik, bukan damage.",
    grade = AbilityGrade.A
)
final class AcidArcherAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HUNT)
        .normal(EffectCue.CHARGE)
        .advanced(EffectCue.ITEM)
        .hit(EffectCue.POISON)
        .trail(AbilityTheme.SHADOW)
        .effect(EffectCue.CHARGE, AbilityDesigns.VENOM_ARROWS)
        .effect(EffectCue.ITEM, AbilityDesigns.VENOM_BOW)
        .received(EffectCue.POISON, AbilityDesigns.VENOM)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            give(player, Material.ARROW, 2);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useAdvanced(context, player)) {
            give(player, Material.BOW, 1);
        }
    }

    @Override
    public void onProjectileHit(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player victim) {
        event.setDamage(0.0D);
        effect(context, victim, PotionEffectType.POISON, 12, 0);
    }
}
