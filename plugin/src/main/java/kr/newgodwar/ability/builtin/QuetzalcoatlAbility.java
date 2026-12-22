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
    id = "quetzalcoatl",
    name = "Quetzalcoatl",
    description = "Menguasai pertarungan udara dengan lompatan antar pulau dan dorongan area luas.",
    normalSkill = "Klik kiri Blaze Rod: melompat jauh ke arah yang kamu tatap.",
    normalStoneCost = 10,
    normalCooldownSeconds = 45,
    advancedSkill = "Klik kanan Blaze Rod: melontarkan musuh dalam radius 9 blok ke udara, mendorong mereka, dan memberi Slowness selama 7 detik.",
    advancedStoneCost = 24,
    advancedCooldownSeconds = 120,
    passiveSkill = "Kebal damage jatuh.",
    grade = AbilityGrade.A
)
final class QuetzalcoatlAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.WIND)
        .advanced(EffectCue.WIND)
        .normal(EffectCue.WINGS)
        .hit(EffectCue.WIND)
        .effect(EffectCue.WINGS, AbilityDesigns.SERPENT_FEATHERS)
        .effect(EffectCue.WIND, AbilityDesigns.SERPENT_FEATHERS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            Vector vector = player.getEyeLocation().getDirection().normalize().multiply(1.5D);
            vector.setY(1.0D);
            player.setVelocity(vector);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 9, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useAdvanced(context, player)) {
            for (Player target : targets) {
                target.setVelocity(new Vector(0, 1.25D, 0));
                effect(context, target, "SLOWNESS", "SLOW", 7, 0);
            }
            push(context, player, targets, 1.5D, 6L);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
        }
    }
}
