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
    id = "creeper",
    name = "Creeper",
    description = "Mengguncang medan pulau dengan ledakan diri, dan jika tersambar petir, ledakan berikutnya makin kuat.",
    normalSkill = "Klik kiri Blaze Rod: Meledak di posisimu dengan kekuatan 3 dan kamu mati.",
    normalStoneCost = 24,
    normalCooldownSeconds = 90,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Jika tersambar petir, kekuatan ledakan diri berikutnya naik jadi 6. Jika mati, muatan hilang.",
    grade = AbilityGrade.B
)
final class CreeperAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .passive(EffectCue.CHARGE)
        .dedicated()
        .effect(EffectCue.CHARGE, AbilityDesigns.CREEPER_FUSE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean plasma;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            createExplosion(context, player, player.getLocation(), plasma ? 6.0F : 3.0F, false, true);
            player.setHealth(0.0D);
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.LIGHTNING) {
            if (!plasma) feedback.passive(context, "Terisi penuh · ledakan diri berikutnya diperkuat");
            plasma = true;
        }
    }

    @Override
    public void onDeath(AbilityPlayerContext context, PlayerDeathEvent event) {
        if (event.getEntity().equals(context.player())) {
            plasma = false;
        }
    }
}
