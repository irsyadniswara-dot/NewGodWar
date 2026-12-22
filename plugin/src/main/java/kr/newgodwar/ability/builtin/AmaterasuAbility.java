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
    id = "amaterasu",
    name = "Amaterasu",
    description = "Membakar musuh dengan cahaya matahari dan kebal damage api.",
    normalSkill = "Blaze Rod klik kiri: mengubah waktu jadi siang dan memberimu Strength dan Speed selama 8 detik.",
    normalStoneCost = 10,
    normalCooldownSeconds = 55,
    advancedSkill = "Blaze Rod klik kanan: musuh yang kamu lihat dalam 24 blok terkena damage 5, terbakar 6 detik, dan Blindness 7 detik.",
    advancedStoneCost = 24,
    advancedCooldownSeconds = 120,
    passiveSkill = "Kebal damage api.",
    grade = AbilityGrade.A
)
final class AmaterasuAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .advanced(EffectCue.FIRE)
        .hit(EffectCue.FIRE)
        .effect(EffectCue.SUN, AbilityDesigns.SUN_MIRROR)
        .effect(EffectCue.FIRE, AbilityDesigns.SUN_MIRROR)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player) && setWorldTime(context, player, 1000)) {
            effect(context, player, "STRENGTH", "INCREASE_DAMAGE", 8, 0);
            effect(context, player, PotionEffectType.SPEED, 8, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 24, false);
        if (target == null) {
            return;
        }
        if (useAdvanced(context, player)) {
            ignite(context, target, 120);
            effect(context, target, PotionEffectType.BLINDNESS, 7, 0);
            damage(context, target, 5.0D, player);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (fire(event.getCause())) {
            event.setCancelled(true);
            context.player().setFireTicks(0);
        }
    }
}
