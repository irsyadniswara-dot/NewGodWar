package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

@AbilityInfo(
    id = "queenbee", name = "Queen Bee",
    description = "Memerintahkan lebah pekerja menyerang target dan merawat sekutu dengan madu sarang.",
    normalSkill = "Klik kiri Blaze Rod: mengirim kawanan lebah ke musuh yang kamu tatap dalam jarak 20 blok. Menyengat 3 kali selama 3 detik, masing-masing damage 2.",
    normalStoneCost = 12, normalCooldownSeconds = 30,
    advancedSkill = "Klik kanan Blaze Rod: membuat area sarang lebah radius 4 blok di bawah kakimu selama 4 detik. Sekutu di dalamnya memulihkan 1 HP dan 2 lapar setiap detik.",
    advancedStoneCost = 20, advancedCooldownSeconds = 65,
    passiveSkill = "Kawanan lebah mengejar target yang bergerak, tetapi akan bubar jika target berlindung di balik dinding atau keluar dari jarak 20 blok.",
    grade = AbilityGrade.A
)
final class QueenBeeAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SWARM)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean swarming, hive;
    private int swarmTask = -1;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (swarming) return;
        final Player target = targetPlayerInSight(context, player, 20, false);
        if (target == null || !useNormal(context, player)) return;
        swarming = true;
        feedback.affected(context, target, "Lebah mengejar · berlindunglah atau jauhi mereka", true, true);
        final int[] phase = {0};
        swarmTask = scheduleRepeating(context, () -> {
            if (!validEnemy(context, target, 20) || !player.hasLineOfSight(target)) { stopSwarm(); return; }
            feedback.flock(context, target, phase[0], true, AbilityDesigns.BEES);
            if (++phase[0] % 4 == 0) damage(context, target, 2, player);
            if (phase[0] >= 12) stopSwarm();
        }, 5, 5);
    }

    private void stopSwarm() { cancelScheduledTask(swarmTask); swarmTask = -1; swarming = false; }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (hive || !useAdvanced(context, player)) return;
        hive = true;
        Location center = player.getLocation();
        for (int i = 0; i < 4; i++) scheduleLater(context, () -> {
            if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
            honeycomb(context, center);
            for (Player target : alliesInRange(context, center, 4)) {
                restoreHealth(context, target, 1);
                target.setFoodLevel(Math.min(20, target.getFoodLevel() + 2));
            }
        }, i * 20L);
        scheduleLater(context, () -> hive = false, 80);
    }

    @Override
    protected void clearTransientState() { swarming = false; hive = false; swarmTask = -1; }

    private void honeycomb(AbilityPlayerContext context, Location center) {
        if (center == null || center.getWorld() == null) return;
        List<Player> audience = feedback.effectViewers(context, center);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3, b = (i + 1) * Math.PI / 3;
            feedback.segment(context, center.clone().add(Math.cos(a) * 4, 0.2D, Math.sin(a) * 4),
                center.clone().add(Math.cos(b) * 4, 0.2D, Math.sin(b) * 4), AbilityTheme.SWARM, audience);
        }
        feedback.particle(context, center.clone().add(0, 0.5D, 0), AbilityTheme.HEALING.particle(), audience, 5, 0.4D);
    }
}
