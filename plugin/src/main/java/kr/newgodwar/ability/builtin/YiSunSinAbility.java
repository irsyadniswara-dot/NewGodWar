package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "yisunsin",
    name = "Yi Sun-sin",
    description = "Menegakkan barisan depan dengan formasi Hakikjin dan menghancurkan markas musuh dengan tembakan kapal kura-kura.",
    normalSkill = "Blaze Rod klik kiri: mendorong musuh dalam radius 6 blok, lalu kamu dapat Resistance 5 detik dan Strength 4 detik. Kamu bisa bersiap maju meski tidak ada musuh di sekitar.",
    normalStoneCost = 12,
    normalCooldownSeconds = 30,
    advancedSkill = "Blaze Rod klik kanan: musuh yang kamu lihat dalam 32 blok terkena ledakan tembakan berkekuatan 2 dan damage 8, serta Slowness III dan Weakness selama 11 detik.",
    advancedStoneCost = 64,
    advancedCooldownSeconds = 320,
    passiveSkill = "Saat mendapat kemampuan ini kamu menerima Iron Sword. Damage ledakan berkurang 55 persen. Jika HP 10 atau kurang, damage serangan naik 25 persen; jika 6 atau kurang, naik 45 persen.",
    grade = AbilityGrade.S
)
final class YiSunSinAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.WATER)
        .normal(EffectCue.GUARD)
        .advanced(EffectCue.GUARD)
        .benefit(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.TURTLE_SHIP)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        give(context.player(), Material.IRON_SWORD, 1);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 6, false);
        if (!useNormal(context, player)) {
            return;
        }
        if (!targets.isEmpty()) push(context, player, targets, 1.4D, 5L);
        effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 5, 0);
        effect(context, player, "STRENGTH", "INCREASE_DAMAGE", 4, 0);
        player.sendMessage(ChatColor.AQUA + "Barisan depan musuh diguncang oleh formasi Hakikjin.");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 32, false);
        if (target == null) {
            return;
        }
        if (!useAdvanced(context, player)) {
            return;
        }
        createExplosion(context, player, target.getLocation(), 2.0F, false, true);
        damage(context, target, 8.0D, player);
        effect(context, target, "SLOWNESS", "SLOW", 11, 2);
        effect(context, target, PotionEffectType.WEAKNESS, 11, 0);
        target.sendMessage(ChatColor.RED + "Tembakan kapal kura-kura menyelimuti medan perang.");
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker) {
            return;
        }
        Player player = context.player();
        if (player.getHealth() <= 6.0D) {
            event.setDamage(event.getDamage() * 1.45D);
        } else if (player.getHealth() <= 10.0D) {
            event.setDamage(event.getDamage() * 1.25D);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
            || event.getCause() == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) {
            event.setDamage(event.getDamage() * 0.45D);
        }
    }
}
