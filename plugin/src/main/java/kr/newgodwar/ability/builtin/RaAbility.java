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
    id = "ra",
    name = "Ra",
    description = "Memanggil matahari untuk memperkuat diri dan membakar musuh di sekitar.",
    normalSkill = "Klik kiri Blaze Rod: mengubah waktu menjadi siang dan memberi Speed 10 detik serta Strength 8 detik.",
    normalStoneCost = 10,
    normalCooldownSeconds = 50,
    advancedSkill = "Klik kanan Blaze Rod: membakar musuh dalam radius 8 blok selama 5 detik dan memberi Blindness 7 detik.",
    advancedStoneCost = 24,
    advancedCooldownSeconds = 115,
    passiveSkill = "Kebal damage api.",
    grade = AbilityGrade.A
)
final class RaAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .advanced(EffectCue.SUN)
        .hit(EffectCue.FIRE)
        .effect(EffectCue.SUN, AbilityDesigns.SOLAR_DISC)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player) && setWorldTime(context, player, 1000)) {
            effect(context, player, PotionEffectType.SPEED, 10, 0);
            effect(context, player, "STRENGTH", "INCREASE_DAMAGE", 8, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 8, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useAdvanced(context, player)) {
            for (Player target : targets) {
                ignite(context, target, 100);
                effect(context, target, PotionEffectType.BLINDNESS, 7, 0);
            }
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
