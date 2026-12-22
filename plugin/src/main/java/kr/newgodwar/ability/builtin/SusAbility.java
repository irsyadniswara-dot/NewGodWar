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

import java.util.List;

@AbilityInfo(
    id = "sus",
    name = "Orang Mencurigakan",
    description = "Menyelinap dengan gerak-gerik mencurigakan dan mengacaukan musuh.",
    normalSkill = "Klik kiri Blaze Rod: tak terlihat selama 10 detik dan mendapat Speed.",
    normalStoneCost = 16,
    normalCooldownSeconds = 70,
    advancedSkill = "Klik kanan Blaze Rod: bertukar posisi dengan satu musuh acak dalam radius 10 blok. Musuh itu buta selama 8 detik, dan kamu 5 detik.",
    advancedStoneCost = 22,
    advancedCooldownSeconds = 105,
    passiveSkill = "Saat diserang, ada peluang 20% menjadi tak terlihat selama 7 detik.",
    grade = AbilityGrade.B
)
final class SusAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .normal(EffectCue.STEALTH)
        .advanced(EffectCue.PORTAL)
        .hit(EffectCue.PORTAL)
        .privateCast()
        .effect(EffectCue.PORTAL, AbilityDesigns.FALSE_FACE)
        .effect(EffectCue.STEALTH, AbilityDesigns.FALSE_FACE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            effect(context, player, PotionEffectType.INVISIBILITY, 10, 0);
            effect(context, player, PotionEffectType.SPEED, 10, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 10, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useAdvanced(context, player)) {
            Player target = targets.get(RANDOM.nextInt(targets.size()));
            Location playerLocation = player.getLocation();
            Location targetLocation = target.getLocation();
            player.teleport(targetLocation);
            target.teleport(playerLocation);
            effect(context, player, PotionEffectType.BLINDNESS, 5, 0);
            effect(context, target, PotionEffectType.BLINDNESS, 8, 0);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && rollChance(1, 5)) {
            effect(context, context.player(), PotionEffectType.INVISIBILITY, 7, 0);
        }
    }
}
