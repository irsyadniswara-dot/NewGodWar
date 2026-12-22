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
    id = "aprodite",
    name = "Aphrodite",
    description = "Berdiri di tanah dan menarik musuh sekitar ke posisimu.",
    normalSkill = "Blaze Rod klik kiri: menarik semua musuh dalam radius 20 blok ke posisimu. Tidak aktif jika kamu sneak atau tidak ada blok di bawah kakimu.",
    normalStoneCost = 24,
    normalCooldownSeconds = 120,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class AproditeAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HEALING)
        .normal(EffectCue.PORTAL)
        .hit(EffectCue.PORTAL)
        .effect(EffectCue.PORTAL, AbilityDesigns.ROSE_GATE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (player.isSneaking() || player.getLocation().clone().add(0, -1, 0).getBlock().getType() == Material.AIR) {
            player.sendMessage(ChatColor.RED + "Kemampuan tidak aktif karena kamu sneak atau tidak ada blok di bawah kakimu.");
            return;
        }
        List<Player> targets = nearbyPlayers(context, player, 20, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useNormal(context, player)) {
            for (Player target : targets) {
                if (target.teleport(player)) feedback.affected(context, target, "Pesona · Tarikan", true);
            }
        }
    }
}
