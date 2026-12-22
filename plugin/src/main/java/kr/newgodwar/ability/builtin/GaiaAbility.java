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
    id = "gaia",
    name = "Gaia",
    description = "Menguasai medan perang dengan pemulihan dan belenggu bumi.",
    normalSkill = "Klik kiri Blaze Rod: Memulihkan 6 HP dirimu dan sekutu radius 8 blok serta memberi Regeneration 8 detik.",
    normalStoneCost = 16,
    normalCooldownSeconds = 70,
    advancedSkill = "Klik kanan Blaze Rod: Memberi Slowness V (belenggu) dan Weakness selama 8 detik pada musuh radius 9 blok.",
    advancedStoneCost = 30,
    advancedCooldownSeconds = 145,
    passiveSkill = "Mengurangi damage jatuh 65%. Jika berdiri di atas blok tanah atau rumput, Regeneration tetap berlangsung.",
    grade = AbilityGrade.S
)
final class GaiaAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.NATURE)
        .normal(EffectCue.HEAL)
        .hit(EffectCue.ROOT)
        .benefit(EffectCue.HEAL)
        .received(EffectCue.ROOT, AbilityDesigns.EARTH_ROOTS)
        .effect(EffectCue.HEAL, AbilityDesigns.EARTH_FLOWER)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 8, true);
        targets.add(player);
        if (useNormal(context, player)) {
            for (Player target : targets) {
                restoreHealthApplied(context, target, 6.0D);
                effect(context, target, PotionEffectType.REGENERATION, 8, 0);
                feedback.notice(context, target, "Penyembuhan Bumi · pulih / Regeneration 8 detik", false, true);
            }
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
                effect(context, target, "SLOWNESS", "SLOW", 8, 4);
                effect(context, target, PotionEffectType.WEAKNESS, 8, 0);
                feedback.notice(context, target, "Belenggu Bumi · Slowness / Weakness 8 detik", true, true);
            }
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setDamage(event.getDamage() * 0.35D);
        }
    }

    @Override
    public void onTick(AbilityPlayerContext context) {
        Material below = context.player().getLocation().clone().add(0, -1, 0).getBlock().getType();
        if (below == Material.GRASS || below == Material.DIRT) {
            effect(context, context.player(), PotionEffectType.REGENERATION, 6, 0);
        }
    }
}
