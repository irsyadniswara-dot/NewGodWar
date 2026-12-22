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
    id = "apollon",
    name = "Apollo",
    description = "Memunculkan matahari dan membakar pemain di tempat terang dalam waktu lama.",
    normalSkill = "Blaze Rod klik kiri: mengubah waktu jadi siang.",
    normalStoneCost = 3,
    normalCooldownSeconds = 45,
    advancedSkill = "Blaze Rod klik kanan: mengubah waktu jadi siang dan menghentikan hujan. Mulai 5 detik kemudian selama 30 detik, setiap 2 detik semua musuh di world yang sama yang berada di tempat dengan tingkat cahaya 15 akan dibakar. Tanpa batas jarak, dan setelah selesai malam tiba.",
    advancedStoneCost = 18,
    advancedCooldownSeconds = 110,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class ApollonAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .hit(EffectCue.FIRE)
        .effect(EffectCue.SUN, AbilityDesigns.SOLAR_ARROW)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            if (setWorldTime(context, player, 6000)) {
                Bukkit.broadcastMessage(ChatColor.YELLOW + "Dewa matahari memunculkan matahari.");
            }
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useAdvanced(context, player)) {
            if (setWorldTime(context, player, 6000)) {
                player.getWorld().setStorm(false);
                scorchPlayers(context, player);
            }
        }
    }

    private void scorchPlayers(final AbilityPlayerContext context, final Player player) {
        Bukkit.broadcastMessage(ChatColor.RED + "Matahari menjadi sangat panas.");
        final String playerName = player.getName();
        final int[] count = new int[] {15};
        final int[] taskId = new int[1];
        taskId[0] = scheduleRepeating(context, () -> {
            Player caster = Bukkit.getPlayer(playerName);
            if (caster == null || !caster.isOnline()) {
                cancelScheduledTask(taskId[0]);
                return;
            }
            if (count[0] > 0) {
                for (Player target : enemyPlayers(context, caster)) {
                    if (target.getWorld().equals(caster.getWorld()) && target.getLocation().getBlock().getLightLevel() == 15) {
                        ignite(context, target, 100);
                    }
                }
            } else {
                Bukkit.broadcastMessage("Matahari kehilangan kekuatannya.");
                caster.getWorld().setTime(18000);
                cancelScheduledTask(taskId[0]);
            }
            count[0]--;
        }, 100L, 40L);
    }
}
