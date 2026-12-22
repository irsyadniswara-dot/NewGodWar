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
    id = "girl",
    name = "Gadis Nyaman",
    description = "Menarik musuh dekat, menghabiskan lapar mereka, dan mengikat kaki mereka.",
    normalSkill = "Klik kiri Blaze Rod: Menarik musuh radius 5 blok (horizontal) ke posisimu, membuat lapar jadi 0, dan membuat mereka tidak bisa bergerak selama 3 detik.",
    normalStoneCost = 22,
    normalCooldownSeconds = 90,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class GirlAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HEALING)
        .hit(EffectCue.SLOW)
        .received(EffectCue.SLOW, AbilityDesigns.HEART_BIND)
        .received(EffectCue.ROOT, AbilityDesigns.HEART_BIND)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            for (Player target : nearbyPlayers(context, player, 5, 0, 5, false)) {
                Vector offset = target.getLocation().toVector().subtract(player.getLocation().toVector()).setY(0);
                if (offset.lengthSquared() > 25.0D) continue;
                target.teleport(player);
                target.setFoodLevel(0);
                effectTicks(target, "SLOWNESS", "SLOW", 60, 200);
                feedback.affected(context, target, "Lapar habis · terikat", true);
            }
        }
    }
}
