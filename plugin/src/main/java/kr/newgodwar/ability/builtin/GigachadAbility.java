package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;

@AbilityInfo(
    id = "gigachad",
    name = "Gigachad",
    description = "Mendorong musuh dengan kepercayaan diri luar biasa dan bertahan di saat kritis.",
    normalSkill = "Klik kiri Blaze Rod: Mendorong musuh radius 6 blok dan mendapat Resistance serta Absorption selama 10 detik.",
    normalStoneCost = 16,
    normalCooldownSeconds = 70,
    advancedSkill = "Klik kanan Blaze Rod: Mendapat Speed II, peningkatan serangan, dan Resistance selama 11 detik.",
    advancedStoneCost = 28,
    advancedCooldownSeconds = 135,
    passiveSkill = "Jika menerima damage dan HP jadi 6 (3 hati) atau kurang, 25% kemungkinan mendapat Absorption II dan Resistance.",
    grade = AbilityGrade.A
)
final class GigachadAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .normal(EffectCue.GUARD)
        .advanced(EffectCue.CHARGE)
        .hit(EffectCue.HIT)
        .benefit(EffectCue.GUARD)
        .passive(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.MUSCLE)
        .effect(EffectCue.CHARGE, AbilityDesigns.MUSCLE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 6, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useNormal(context, player)) {
            for (Player target : targets) {
                Vector vector = target.getLocation().toVector().subtract(player.getLocation().toVector());
                if (vector.lengthSquared() == 0.0D) {
                    vector = player.getEyeLocation().getDirection();
                }
                target.setVelocity(vector.normalize().multiply(1.4D).setY(0.55D));
            }
            effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 10, 0);
            effect(context, player, PotionEffectType.ABSORPTION, 10, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useAdvanced(context, player)) {
            effect(context, player, PotionEffectType.SPEED, 11, 1);
            effect(context, player, "STRENGTH", "INCREASE_DAMAGE", 11, 0);
            effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 11, 0);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        Player player = context.player();
        if (player.getHealth() - event.getFinalDamage() <= 6.0D && rollChance(1, 4)) {
            effect(context, player, PotionEffectType.ABSORPTION, 10, 1);
            effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 8, 0);
            player.sendMessage(ChatColor.GOLD + "Kepercayaan diri Gigachad membuatmu bertahan.");
        }
    }
}
