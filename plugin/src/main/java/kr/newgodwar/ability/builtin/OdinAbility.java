package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;

import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

@AbilityInfo(
    id = "odin", name = "Odin",
    description = "Mengintai musuh dengan dua gagak dan menghakimi dengan Gungnir yang mengejar target.",
    normalSkill = "Klik kiri Blaze Rod: Melacak musuh yang kamu lihat dalam 24 blok dengan dua gagak selama 8 detik.",
    normalStoneCost = 10, normalCooldownSeconds = 30,
    advancedSkill = "Klik kanan Blaze Rod: Menghabiskan tanda pengintaian untuk melempar Gungnir. Setelah 0,6 detik, Gungnir mengejar target yang terlihat dalam 24 blok dan memberi damage 7.",
    advancedStoneCost = 24, advancedCooldownSeconds = 65,
    passiveSkill = "Gagak mengikuti target yang bergerak. Gungnir tidak mengenai musuh di balik dinding atau di luar jangkauan pelacakan.",
    grade = AbilityGrade.S
)
final class OdinAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.RUNE)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private Player prey;
    private int scoutTask = -1;
    private boolean spearPending;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (prey != null || spearPending) return;
        Player target = targetPlayerInSight(context, player, 24, false);
        if (target == null || !useNormal(context, player)) return;
        prey = target;
        feedback.affected(context, target, "Huginn dan Muninn melacakmu · 8 detik", true, true);
        final int[] phase = {0};
        scoutTask = scheduleRepeating(context, () -> {
            if (!validEnemy(context, prey, 24) || phase[0] >= 16) { stopScout(); return; }
            feedback.flock(context, prey, phase[0]++, false, AbilityDesigns.RAVENS);
        }, 1, 10);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (spearPending || !validEnemy(context, prey, 24) || !player.hasLineOfSight(prey)) {
            sendAbilityMessage(context, player, "failure", "Perlu musuh yang dilacak gagak dalam pandanganmu.");
            return;
        }
        if (!useAdvanced(context, player)) return;
        final Player target = prey;
        stopScout();
        spearPending = true;
        feedback.affected(context, target, "Gungnir melayang datang · Berlindunglah", true, true);
        feedback.sigil(context, target.getLocation(), 1);
        Location launch = spearLaunchPoint(player.getEyeLocation(), target.getEyeLocation());
        // Start with the shaft ahead of the hand; the anchor denotes the spear's tip.
        final Location[] tip = {launch};
        feedback.spearFlightFrame(context, tip[0]);
        for (int i = 1; i < 6; i++) {
            final int frame = i;
            scheduleLater(context, () -> {
                if (!validEnemy(context, target, 24)) {
                    feedback.removeObject("spear");
                    return;
                }
                tip[0] = spearPoint(tip[0], target.getEyeLocation(), 1.0D / (7 - frame));
                feedback.spearFlightFrame(context, tip[0]);
            }, i * 2L);
        }
        scheduleLater(context, () -> {
            spearPending = false;
            if (!validEnemy(context, target, 24) || !player.hasLineOfSight(target)) {
                feedback.removeObject("spear");
                return;
            }
            feedback.spear(context, tip[0], target.getEyeLocation());
            damage(context, target, 7, player);
        }, 12);
    }

    static Location spearPoint(Location from, Location target, double fraction) {
        return projectilePoint(from, target, fraction);
    }

    static Location spearLaunchPoint(Location eye, Location target) {
        Location launch = spearPoint(rightHandPosition(eye), target, 0);
        double offset = Math.min(1.6D, launch.toVector().distance(target.toVector()) * 0.5D);
        return launch.add(launch.getDirection().multiply(offset));
    }

    private void stopScout() {
        cancelScheduledTask(scoutTask);
        scoutTask = -1;
        prey = null;
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        if (prey != null) lines.add("Pengintaian Gagak · " + prey.getName());
        return lines;
    }

    @Override
    protected void clearTransientState() { prey = null; scoutTask = -1; spearPending = false; }
}
