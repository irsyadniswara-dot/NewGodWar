package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

@AbilityInfo(
    id = "chronos", name = "Chronos",
    description = "Memutar balik waktu untuk kembali dan memperlambat musuh di sekitar.",
    normalSkill = "Klik kiri Blaze Rod: Merekam posisi kembali di bawah kakimu yang aman selama 5 detik. Klik kiri lagi untuk kembali dan memulihkan maksimal 4 HP yang hilang.",
    normalStoneCost = 14, normalCooldownSeconds = 45,
    advancedSkill = "Klik kanan Blaze Rod: Membuat medan waktu radius 6 blok di posisimu selama 3 detik. Gerakan dan penggalian musuh di dalamnya melambat.",
    advancedStoneCost = 26, advancedCooldownSeconds = 90,
    passiveSkill = "Bahan yang terpakai dan cooldown tidak kembali meski waktu diputar balik. Jika posisi yang direkam jadi berbahaya, kamu tidak bisa kembali.",
    grade = AbilityGrade.S
)
final class ChronosAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.TIME)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private Location anchor;
    private double recordedHealth;
    private int anchorTask = -1;
    private boolean fieldActive;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (anchor != null) {
            if (!active(context) || !player.getWorld().equals(anchor.getWorld()) || !safe(anchor)) {
                sendAbilityMessage(context, player, "failure", "Koordinat waktu ada di world lain atau tidak aman.");
                return;
            }
            Location destination = anchor.clone();
            if (!player.teleport(destination)) return;
            restoreHealth(context, player, Math.min(4, Math.max(0, recordedHealth - player.getHealth())));
            player.setFallDistance(0);
            cancelScheduledTask(anchorTask);
            anchorTask = -1;
            anchor = null;
            clockFace(context, destination, 1.2D, 0);
            feedback.timer(context, "Putar balik waktu selesai");
            return;
        }
        Location location = player.getLocation();
        if (!safe(location)) {
            sendAbilityMessage(context, player, "failure", "Rekam waktu di atas lantai yang aman.");
            return;
        }
        if (!useNormal(context, player)) return;
        anchor = location;
        recordedHealth = player.getHealth();
        feedback.timer(context, "Koordinat waktu direkam · klik kiri dalam 5 detik untuk kembali");
        clockFace(context, anchor, 1.2D, 0);
        anchorTask = scheduleLater(context, () -> {
            anchor = null; anchorTask = -1;
            feedback.timer(context, "Koordinat waktu lenyap");
        }, 100);
    }

    private boolean safe(Location location) {
        // Check the player's width and head height, including blocks placed beside an old anchor.
        for (double x : new double[] {-0.3D, 0.3D}) for (double z : new double[] {-0.3D, 0.3D})
            for (double y : new double[] {0, 0.9D, 1.8D}) {
                Material type = location.clone().add(x, y, z).getBlock().getType();
                if (!type.name().endsWith("AIR")) return false;
            }
        Material floor = location.clone().add(0, -1, 0).getBlock().getType();
        String name = floor.name();
        return floor.isSolid() && !name.contains("MAGMA") && !name.contains("CACTUS")
            && !name.contains("CAMPFIRE");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (fieldActive || !useAdvanced(context, player)) return;
        fieldActive = true;
        Location center = player.getLocation();
        for (int i = 0; i < 6; i++) {
            final int phase = i;
            scheduleLater(context, () -> {
                if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
                clockFace(context, center, 6, phase);
                for (Player target : enemies(context, center, 6)) {
                    effectTicks(target, "SLOWNESS", "SLOW", 12, 3);
                    effectTicks(target, "MINING_FATIGUE", "SLOW_DIGGING", 12, 2);
                }
            }, i * 10L);
        }
        scheduleLater(context, () -> fieldActive = false, 60);
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        if (anchor != null) lines.add("Koordinat waktu · klik kiri untuk memutar balik");
        return lines;
    }

    @Override
    protected void clearTransientState() { anchor = null; anchorTask = -1; fieldActive = false; recordedHealth = 0; }

    private void clockFace(AbilityPlayerContext context, Location center, double radius, int phase) {
        if (center == null || center.getWorld() == null) return;
        List<Player> audience = feedback.effectViewers(context, center);
        double size = Math.max(0.5D, Math.min(6, radius));
        Location dial = center.clone(); dial.setYaw(0); dial.setPitch(0);
        if (feedback.object(context, "clock:" + feedback.positionKey(dial), AbilityDesigns.CLOCK, dial, 12, size)) {
            feedback.sound(context, center, audience, AbilityTheme.TIME.sound(), 0.3F, 1.4F);
            return;
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            feedback.particle(context, center.clone().add(Math.cos(angle) * size, 0.15D, Math.sin(angle) * size),
                AbilityTheme.TIME.particle(), audience, 2, 0);
        }
        double angle = phase * Math.PI / 3;
        feedback.segment(context, center.clone().add(0, 0.2D, 0),
            center.clone().add(Math.cos(angle) * size, 0.2D, Math.sin(angle) * size), AbilityTheme.TIME, audience);
        feedback.sound(context, center, audience, AbilityTheme.TIME.sound(), 0.3F, 1.4F);
    }
}
