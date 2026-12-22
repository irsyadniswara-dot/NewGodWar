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
    id = "invincibility",
    name = "Kebal",
    description = "Bertahan di situasi kritis dengan kekebalan penuh singkat dan regenerasi panjang.",
    normalSkill = "Klik kiri Blaze Rod: Mengabaikan semua damage selama 7 detik.",
    normalStoneCost = 35,
    normalCooldownSeconds = 75,
    advancedSkill = "Klik kanan Blaze Rod: Mendapat efek Regeneration selama 25 detik.",
    advancedStoneCost = 40,
    advancedCooldownSeconds = 100,
    passiveSkill = "Selama kebal, semua damage diblokir dan api di tubuhmu juga padam.",
    grade = AbilityGrade.S
)
final class InvincibilityAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .normal(EffectCue.GUARD)
        .advanced(EffectCue.HEAL)
        .passive(EffectCue.GUARD)
        .hit(EffectCue.GUARD)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.GUARD, AbilityDesigns.AEGIS_PLATES)
        .effect(EffectCue.HEAL, AbilityDesigns.BLESSING)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean invincible;

    @Override
    public void onCountdownTick(AbilityPlayerContext context) {
        super.onCountdownTick(context);
        if (invincible) feedback.castCue(context, context.player(), kr.newgodwar.ability.feedback.EffectCue.GUARD);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            invincible = true;
            feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.GUARD);
            laterCleanup(context, 7, "Kebal berakhir", "Kebal berakhir", () -> invincible = false);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useAdvanced(context, player)) {
            effect(context, player, PotionEffectType.REGENERATION, 25, 0);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (invincible) {
            event.setCancelled(true);
            context.player().setFireTicks(0);
            feedback.passive(context, "Kebal · Damage diblokir");
        }
    }
}
