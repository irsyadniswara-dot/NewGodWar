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
    id = "naro",
    name = "Naroho",
    description = "Masuk atau kabur dengan lompatan vertikal kuat, dan kebal damage jatuh.",
    normalSkill = "Klik kiri Blaze Rod: Melompat tinggi ke arah yang kamu lihat.",
    normalStoneCost = 5,
    normalCooldownSeconds = 18,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Kebal damage jatuh.",
    grade = AbilityGrade.B
)
final class NaroAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .normal(EffectCue.WIND)
        .effect(EffectCue.WIND, AbilityDesigns.ROCKET)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            Vector vector = player.getEyeLocation().getDirection();
            vector.setY(3.0D);
            player.setVelocity(vector);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
        }
    }
}
