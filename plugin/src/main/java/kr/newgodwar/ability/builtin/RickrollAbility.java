package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "rickroll",
    name = "Rickroll",
    description = "Mengacaukan gerakan dan pandangan musuh dengan pertunjukan tak terduga.",
    normalSkill = "Klik kiri Blaze Rod: memberi musuh dalam radius 8 blok Nausea, Slowness II, dan Weakness selama 9 detik.",
    normalStoneCost = 14,
    normalCooldownSeconds = 60,
    advancedSkill = "Klik kanan Blaze Rod: menarik musuh yang kamu tatap dalam jarak 22 blok tepat ke depanmu, lalu memberi Blindness 7 detik dan Nausea 8 detik.",
    advancedStoneCost = 24,
    advancedCooldownSeconds = 115,
    passiveSkill = "Saat diserang, ada peluang 20% memberi penyerang Nausea selama 8 detik.",
    grade = AbilityGrade.B
)
final class RickrollAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.MUSIC)
        .normal(EffectCue.MUSIC)
        .advanced(EffectCue.MUSIC)
        .hit(EffectCue.MUSIC)
        .effect(EffectCue.MUSIC, AbilityDesigns.RECORD)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 8, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useNormal(context, player)) {
            for (Player target : targets) {
                effect(context, target, "NAUSEA", "CONFUSION", 9, 0);
                effect(context, target, "SLOWNESS", "SLOW", 9, 1);
                effect(context, target, PotionEffectType.WEAKNESS, 9, 0);
            }
            player.sendMessage(ChatColor.LIGHT_PURPLE + "Pertunjukan tak terduga dimulai.");
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 22, false);
        if (target != null && useAdvanced(context, player)) {
            target.teleport(player.getLocation().add(player.getEyeLocation().getDirection().normalize().multiply(1.5D)));
            effect(context, target, PotionEffectType.BLINDNESS, 7, 0);
            effect(context, target, "NAUSEA", "CONFUSION", 8, 0);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, org.bukkit.event.entity.EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && rollChance(1, 5)) {
            if (appliedEffect(context, opponent, "NAUSEA", "CONFUSION", 8, 0))
                feedback.castCue(context, context.player(), EffectCue.MUSIC);
        }
    }
}
