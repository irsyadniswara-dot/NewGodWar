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
    id = "loki",
    name = "Loki",
    description = "Menipu musuh dengan penyamaran dan pengacau posisi.",
    normalSkill = "Klik kiri Blaze Rod: Menjadi tak terlihat selama 9 detik dan mendapat Speed II.",
    normalStoneCost = 12,
    normalCooldownSeconds = 55,
    advancedSkill = "Klik kanan Blaze Rod: Bertukar posisi dengan musuh yang kamu lihat dalam 20 blok, lalu memberinya Blindness 6 detik dan Nausea 8 detik.",
    advancedStoneCost = 22,
    advancedCooldownSeconds = 105,
    passiveSkill = "Saat diserang, ada peluang 20% memberi penyerang Nausea selama 8 detik.",
    grade = AbilityGrade.A
)
final class LokiAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .normal(EffectCue.STEALTH)
        .advanced(EffectCue.PORTAL)
        .hit(EffectCue.PORTAL)
        .privateCast()
        .effect(EffectCue.PORTAL, AbilityDesigns.TRICK_MASK)
        .effect(EffectCue.STEALTH, AbilityDesigns.TRICK_MASK)
        .effect(EffectCue.POISON, AbilityDesigns.TRICK_MASK)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            effect(context, player, PotionEffectType.INVISIBILITY, 9, 0);
            effect(context, player, PotionEffectType.SPEED, 9, 1);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 20, false);
        if (target == null) {
            return;
        }
        if (useAdvanced(context, player)) {
            Location first = player.getLocation();
            Location second = target.getLocation();
            player.teleport(second);
            target.teleport(first);
            effect(context, target, PotionEffectType.BLINDNESS, 6, 0);
            effect(context, target, "NAUSEA", "CONFUSION", 8, 0);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && rollChance(1, 5)) {
            if (appliedEffect(context, opponent, "NAUSEA", "CONFUSION", 8, 0))
                feedback.castCue(context, context.player(), EffectCue.POISON);
        }
    }
}
