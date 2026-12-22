package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

@AbilityInfo(
    id = "onepunch",
    name = "One Punch",
    description = "Sangat memperkuat satu pukulan tangan kosong dan memperpendek jarak dengan terjangan singkat.",
    normalSkill = "Klik kiri Blaze Rod: Serangan tangan kosong berikutnya dalam 8 detik menambah damage 14 dan menghempaskan jauh. Jika mengenai, kamu terkena Weakness selama 8 detik.",
    normalStoneCost = 24,
    normalCooldownSeconds = 95,
    advancedSkill = "Klik kanan Blaze Rod: Melompat ke arah yang kamu lihat dan mendapat Strength selama 8 detik.",
    advancedStoneCost = 18,
    advancedCooldownSeconds = 55,
    passiveSkill = "Menyerang dengan tangan kosong mendorong musuh sedikit lebih jauh.",
    grade = AbilityGrade.A
)
final class OnePunchAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.COMBAT)
        .advanced(EffectCue.WIND)
        .normal(EffectCue.CHARGE)
        .hit(EffectCue.HIT)
        .effect(EffectCue.CHARGE, AbilityDesigns.ONE_PUNCH_READY)
        .effect(EffectCue.WIND, AbilityDesigns.GALE)
        .effect(EffectCue.HIT, AbilityDesigns.ONE_PUNCH)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean punchReady;

    @Override
    protected void onStaffLeft(final AbilityPlayerContext context, final Player player, PlayerInteractEvent event) {
        if (punchReady) {
            player.sendMessage(ChatColor.YELLOW + "Satu pukulan sudah siap.");
            return;
        }
        if (useNormal(context, player)) {
            punchReady = true;
            player.sendMessage(ChatColor.RED + "Serangan tangan kosong berikutnya diperkuat menjadi satu pukulan.");
            laterCleanup(context, 8, "Persiapan One Punch dibatalkan", "Persiapan One Punch dibatalkan", () -> punchReady = false);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useAdvanced(context, player)) {
            dash(context, player);
            effect(context, player, "STRENGTH", "INCREASE_DAMAGE", 8, 0);
        }
    }

    private void dash(AbilityPlayerContext context, Player player) {
        Vector vector = player.getEyeLocation().getDirection();
        vector.setY(0.5D);
        player.setVelocity(vector);
        feedback.cue(context, player, kr.newgodwar.ability.feedback.EffectCue.WIND);
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        Player player = context.player();
        if (!attacker || player.getItemInHand().getType() != Material.AIR) {
            return;
        }
        Vector vector = player.getEyeLocation().getDirection().setY(0.35D);
        if (punchReady) {
            punchReady = false;
            event.setDamage(event.getDamage() + 14.0D);
            opponent.setVelocity(vector.normalize().multiply(1.9D));
            effect(context, player, PotionEffectType.WEAKNESS, 8, 0);
            player.sendMessage(ChatColor.RED + "One Punch!");
            feedback.passive(context, "One Punch kena!");
            confirmedAttack(context, event, opponent);
            feedback.notice(context, opponent, "One Punch · Pukulan kuat / Hempasan", true);
        } else {
            opponent.setVelocity(vector.normalize().multiply(0.7D));
        }
    }
}
