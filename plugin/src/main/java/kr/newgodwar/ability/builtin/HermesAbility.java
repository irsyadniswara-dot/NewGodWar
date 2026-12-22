package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;
import kr.newgodwar.ability.feedback.SharedModels;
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
    id = "hermes",
    name = "Hermes",
    description = "Selalu bergerak cepat dan bisa terbang singkat untuk membantu berpindah antar pulau.",
    normalSkill = "Klik kiri Blaze Rod: Terbang selama 7 detik.",
    normalStoneCost = 14,
    normalCooldownSeconds = 75,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Selalu mendapat efek Speed.",
    grade = AbilityGrade.A
)
final class HermesAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.WIND)
        .normal(EffectCue.WINGS)
        .flight(SharedModels.WINGS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onAssign(AbilityPlayerContext context) {
        effect(context, context.player(), PotionEffectType.SPEED, 24 * 60 * 60, 0);
    }

    @Override
    public void onRemove(AbilityPlayerContext context) {
        context.player().removePotionEffect(PotionEffectType.SPEED);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            fly(context, player, 7);
        }
    }

    private void fly(final AbilityPlayerContext context, final Player player, int seconds) {
        player.setAllowFlight(true);
        player.setFlying(true);
        laterCleanup(context, seconds, "Terbang berakhir", "Terbang berakhir", () -> {
            player.setFlying(false);
            player.setAllowFlight(false);
        });
    }

    @Override
    public void onRespawn(AbilityPlayerContext context, PlayerRespawnEvent event) {
        respawnEffect(context, PotionEffectType.SPEED, 24 * 60 * 60, 0);
    }
}
