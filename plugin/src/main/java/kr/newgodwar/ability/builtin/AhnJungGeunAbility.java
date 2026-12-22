package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

@AbilityInfo(
    id = "anjunggeun",
    name = "Ahn Jung-geun",
    description = "Menaklukkan satu musuh dengan tepat lewat tekad aksi heroik.",
    normalSkill = "Blaze Rod klik kiri: musuh yang kamu lihat dalam 24 blok terkena damage 5, serta Slowness II dan Weakness selama 9 detik.",
    normalStoneCost = 22,
    normalCooldownSeconds = 95,
    advancedSkill = "Blaze Rod klik kanan: musuh yang kamu lihat dalam 28 blok terkena damage 9, Blindness 7 detik, dan Slowness III 9 detik. Kemampuan musuh itu juga disegel 5 detik.",
    advancedStoneCost = 38,
    advancedCooldownSeconds = 180,
    passiveSkill = "Saat mendapat kemampuan ini kamu menerima Iron Sword. Serangan dengan pedang berpeluang 20%, mendapat Strength 7 detik.",
    grade = AbilityGrade.A
)
final class AhnJungGeunAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.COMBAT)
        .normal(EffectCue.HIT)
        .advanced(EffectCue.HIT)
        .hit(EffectCue.HIT)
        .passive(EffectCue.CHARGE)
        .effect(EffectCue.HIT, AbilityDesigns.BULLET)
        .effect(EffectCue.CHARGE, AbilityDesigns.CHAMBER)
        .received(EffectCue.SEAL, AbilityDesigns.COUNTER_LOCK)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        give(context.player(), Material.IRON_SWORD, 1);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 24, false);
        if (target == null) {
            return;
        }
        if (!useNormal(context, player)) {
            return;
        }
        damage(context, target, 5.0D, player);
        effect(context, target, "SLOWNESS", "SLOW", 9, 1);
        effect(context, target, PotionEffectType.WEAKNESS, 9, 0);
        target.sendMessage(ChatColor.RED + "Tekad aksi heroik mematahkan gerakan musuh.");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 28, false);
        if (target == null) {
            return;
        }
        if (!useAdvanced(context, player)) {
            return;
        }
        damage(context, target, 9.0D, player);
        effect(context, target, PotionEffectType.BLINDNESS, 7, 0);
        effect(context, target, "SLOWNESS", "SLOW", 9, 2);
        if (context.plugin().abilities().session(target) != null) {
            if (context.plugin().abilities().suppressAbility(target, 5))
                feedback.cue(context, target, kr.newgodwar.ability.feedback.EffectCue.SEAL);
        }
        target.sendMessage(ChatColor.DARK_PURPLE + "Serangan penuh tekad mengguncang kemampuan musuh.");
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker && isSword(context.player().getItemInHand().getType()) && oneIn(5)) {
            if (appliedEffect(context, context.player(), "STRENGTH", "INCREASE_DAMAGE", 7, 0))
                feedback.passive(context, "Muatan Isi Ulang · Strength");
        }
    }
}
