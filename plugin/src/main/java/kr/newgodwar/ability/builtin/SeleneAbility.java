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
    id = "selene",
    name = "Selene",
    description = "Bersembunyi dalam cahaya bulan dan mengaburkan pandangan musuh.",
    normalSkill = "Klik kiri Blaze Rod: mengubah waktu menjadi malam dan membuatmu tak terlihat selama 8 detik.",
    normalStoneCost = 10,
    normalCooldownSeconds = 55,
    advancedSkill = "Klik kanan Blaze Rod: memberi musuh yang kamu tatap dalam jarak 18 blok Blindness 7 detik dan Slowness II 8 detik.",
    advancedStoneCost = 18,
    advancedCooldownSeconds = 100,
    passiveSkill = "Selalu mendapat Night Vision.",
    grade = AbilityGrade.B
)
final class SeleneAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .advanced(EffectCue.MOON)
        .hit(EffectCue.STEALTH)
        .privateCast()
        .effect(EffectCue.MOON, AbilityDesigns.LUNAR_VEIL)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onAssign(AbilityPlayerContext context) {
        effect(context, context.player(), PotionEffectType.NIGHT_VISION, 24 * 60 * 60, 0);
    }

    @Override
    public void onRemove(AbilityPlayerContext context) {
        context.player().removePotionEffect(PotionEffectType.NIGHT_VISION);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player) && setWorldTime(context, player, 18000)) {
            effect(context, player, PotionEffectType.INVISIBILITY, 8, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 18, false);
        if (target == null) {
            return;
        }
        if (useAdvanced(context, player)) {
            effect(context, target, PotionEffectType.BLINDNESS, 7, 0);
            effect(context, target, "SLOWNESS", "SLOW", 8, 1);
        }
    }

    @Override
    public void onRespawn(AbilityPlayerContext context, PlayerRespawnEvent event) {
        respawnEffect(context, PotionEffectType.NIGHT_VISION, 24 * 60 * 60, 0);
    }
}
