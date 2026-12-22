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
    id = "wizard",
    name = "Wizard",
    description = "Mendorong musuh di sekitar atau mengorbankan HP untuk menurunkan hukuman petir.",
    normalSkill = "Klik kiri Blaze Rod: mendorong keras musuh dalam radius 10 blok.",
    normalStoneCost = 12,
    normalCooldownSeconds = 110,
    advancedSkill = "Klik kanan Blaze Rod: mengorbankan setengah HP-mu untuk melontarkan musuh dalam radius 5 blok ke udara, menyambar mereka dengan petir, lalu membakar mereka selama 5 detik.",
    advancedStoneCost = 24,
    advancedCooldownSeconds = 210,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class WizardAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .normal(EffectCue.WIND)
        .advanced(EffectCue.FIRE)
        .hit(EffectCue.WIND)
        .effect(EffectCue.WIND, AbilityDesigns.WAND_GUST)
        .effect(EffectCue.FIRE, AbilityDesigns.WAND_GUST)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 10, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useNormal(context, player)) {
            push(context, player, targets, 2.4D, 4L);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (nearbyPlayers(context, player, 5, false).isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useAdvanced(context, player)) {
            judgment(context, player);
        }
    }

    private void judgment(AbilityPlayerContext context, final Player player) {
        final List<Player> targets = nearbyPlayers(context, player, 5, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        player.setHealth(Math.max(1.0D, player.getHealth() / 2.0D));
        for (Player target : targets) {
            target.setVelocity(new Vector(0, 1.6D, 0));
        }
        scheduleLater(context, () -> {
            if (!player.isOnline() || player.isDead() || !context.plugin().game().canUseAbility(player)) return;
            for (Player target : targets) {
                if (!player.getWorld().equals(target.getWorld()) || !canAffectEnemy(context, player, target)) continue;
                strikeLightning(context, player, target.getLocation());
                ignite(context, target, 100);
            }
        }, 4L);
    }
}
