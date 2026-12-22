package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.EffectCue;
import kr.newgodwar.ability.feedback.AbilityTheme;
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
    id = "zeus",
    name = "Zeus",
    description = "Menurunkan petir dan mengabaikan damage petir/ledakan.",
    normalSkill = "Blaze Rod klik kiri: menyambar petir ke lokasi yang kamu lihat dalam 50 blok.",
    normalStoneCost = 15,
    normalCooldownSeconds = 90,
    advancedSkill = "Blaze Rod klik kanan: menyambar petir 5 kali di sekitar lokasi yang kamu lihat dalam 30 blok (radius 5 blok).",
    advancedStoneCost = 25,
    advancedCooldownSeconds = 150,
    passiveSkill = "Mengabaikan damage petir dan damage ledakan entity seperti TNT dan Creeper.",
    grade = AbilityGrade.S
)
final class ZeusAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.LIGHTNING)
        .dedicated()
        .effect(EffectCue.CHARGE, AbilityDesigns.THUNDER_FORK)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            Location target = targetLocation(player, 50);
            strikeLightning(context, player, target);
            feedback.drawCue(context, target, EffectCue.CHARGE, feedback.effectViewers(context, target));
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useAdvanced(context, player)) {
            Location center = targetLocation(player, 30);
            for (int i = 0; i < 5; i++) {
                Location target = center.clone().add(RANDOM.nextInt(11) - 5, 0, RANDOM.nextInt(11) - 5);
                strikeLightning(context, player, target);
                feedback.drawCue(context, target, EffectCue.CHARGE, feedback.effectViewers(context, target));
            }
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.LIGHTNING || cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) {
            event.setCancelled(true);
            context.player().setFireTicks(0);
            feedback.passive(context, "Kebal damage petir / ledakan");
        }
    }
}
