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
    id = "assasin",
    name = "Assassin",
    description = "Mendekat lewat lompatan pendek dan menyelinap ke belakang musuh terdekat.",
    normalSkill = "Blaze Rod klik kiri: melompat pendek ke arah pandanganmu.",
    normalStoneCost = 3,
    normalCooldownSeconds = 1,
    advancedSkill = "Blaze Rod klik kanan: teleportasi tepat ke belakang musuh dalam radius 10 blok. Jika belakangnya terhalang, cari musuh lain.",
    advancedStoneCost = 18,
    advancedCooldownSeconds = 30,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class AssasinAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .hit(EffectCue.PORTAL)
        .privateCast()
        .effect(EffectCue.PORTAL, AbilityDesigns.DAGGER_STEP)
        .effect(EffectCue.WIND, AbilityDesigns.DAGGER_STEP)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean dashLocked;

    @Override
    public void onRemove(AbilityPlayerContext context) {
        dashLocked = false;
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (dashLocked) {
            sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Belum bisa melompat.");
            return;
        }
        if (useNormal(context, player)) {
            dash(context, player);
            dashLocked = true;
            scheduleLater(context, () -> dashLocked = false, 12L);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        for (Player target : nearbyPlayers(context, player, 10, false)) {
            Vector behind = horizontalDirection(target.getLocation());
            Location location = target.getLocation().subtract(behind);
            if (!location.getBlock().isEmpty() || !location.clone().add(0, 1, 0).getBlock().isEmpty()) continue;
            if (useAdvanced(context, player) && player.teleport(location)) feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.PORTAL);
            return;
        }
        sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa didekati dengan aman.");
    }

    private void dash(AbilityPlayerContext context, Player player) {
        Vector vector = player.getEyeLocation().getDirection();
        vector.setY(0.5D);
        player.setVelocity(vector);
        feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.WIND);
    }
}
