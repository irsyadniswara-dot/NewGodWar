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
    id = "jujak",
    name = "Jujak",
    description = "Kebal api dan terbang lama untuk melintasi medan perang pulau melayang.",
    normalSkill = "Klik kiri Blaze Rod: Terbang selama 12 detik.",
    normalStoneCost = 18,
    normalCooldownSeconds = 100,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Kebal damage api, tetapi damage tenggelam menjadi 2 kali lipat.",
    grade = AbilityGrade.A
)
final class JujakAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .normal(EffectCue.WINGS)
        .flight(SharedModels.FIRE_WINGS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            fly(context, player, 12);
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
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (fire(event.getCause())) {
            event.setCancelled(true);
            context.player().setFireTicks(0);
        } else if (event.getCause() == EntityDamageEvent.DamageCause.DROWNING) {
            event.setDamage(event.getDamage() * 2.0D);
        }
    }
}
