package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.ObjectModel;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

import static kr.newgodwar.ability.feedback.ModelParts.*;

@AbilityInfo(
    id = "graviton", name = "Graviton",
    description = "Membuat inti gravitasi di ruang dan mengatur posisi musuh dengan tarikan dan tolakan.",
    normalSkill = "Klik kiri Blaze Rod: Membuat inti gravitasi radius 5 blok selama 4 detik di lokasi yang kamu lihat dalam 16 blok. Setiap 0,5 detik, musuh termasuk yang di udara ditarik ke pusat.",
    normalStoneCost = 14, normalCooldownSeconds = 35,
    advancedSkill = "Klik kanan Blaze Rod: Setelah peringatan 1 detik, meledakkan medan tolak radius 6 blok di posisimu, memberi damage 5 dan mendorong musuh.",
    advancedStoneCost = 26, advancedCooldownSeconds = 80,
    passiveSkill = "Medan gravitasi tidak mengubah medan dan tidak berpengaruh jika kamu keluar dari jangkauan.",
    grade = AbilityGrade.A
)
final class GravitonAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GRAVITY)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean wellActive;
    private boolean repulsionPending;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (wellActive) {
            sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Medan gravitasi sedang aktif.");
            return;
        }
        Location center = targetLocation(player, 16).add(0.5D, 1.0D, 0.5D);
        if (!useNormal(context, player)) return;
        wellActive = true;
        for (int i = 0; i < 8; i++) {
            final int phase = i;
            scheduleLater(context, () -> {
                if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
                gravityWell(context, center, 5, phase);
                for (Player target : enemies(context, center, 5)) {
                    Vector pull = center.toVector().subtract(target.getLocation().toVector());
                    if (pull.lengthSquared() < 0.25D) continue;
                    target.setVelocity(pull.normalize().multiply(0.35D));
                    feedback.affected(context, target, "Medan gravitasi · tertarik ke pusat", true);
                }
            }, i * 10L);
        }
        scheduleLater(context, () -> wellActive = false, 80L);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (repulsionPending) return;
        if (!useAdvanced(context, player)) return;
        repulsionPending = true;
        Location center = player.getLocation();
        feedback.pulse(context, center, 6);
        scheduleLater(context, () -> {
            repulsionPending = false;
            if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
            feedback.pulse(context, center, 6);
            for (Player target : enemies(context, center, 6)) {
                damage(context, target, 5, player);
                if (active(context) && !target.isDead() && center.getWorld().equals(target.getWorld())
                    && canAffectEnemy(context, player, target)) {
                    Vector outward = target.getLocation().toVector().subtract(center.toVector());
                    if (outward.lengthSquared() < 0.01D) outward.setY(1);
                    target.setVelocity(outward.normalize().multiply(1.1D));
                }
            }
        }, 20L);
    }

    @Override
    protected void clearTransientState() { wellActive = false; repulsionPending = false; }

    static final ObjectModel GRAVITY = ObjectModel.animated((phase, detail) -> {
        List<ObjectModel.Part> out = new ArrayList<ObjectModel.Part>();
        box(out, "CRYING_OBSIDIAN", 0, 0.65, 0, 0.42, 0.42, 0.42, phase * 0.08, phase * 0.06);
        for (int i = 0; i < 3; i++) {
            double a = phase * 0.1 + i * Math.PI * 2 / 3;
            box(out, "AMETHYST_BLOCK", Math.cos(a) * 0.85, 0.65 + Math.sin(a * 2) * 0.25,
                Math.sin(a) * 0.85, 0.16, 0.16, 0.16, a, a);
        }
        return out;
    });

    /** Three inward streams show the direction of the actual pull. */
    private void gravityWell(AbilityPlayerContext context, Location center, double radius, int phase) {
        if (center == null || center.getWorld() == null) return;
        if (feedback.object(context, "gravity:" + feedback.positionKey(center), GRAVITY, center, 12, radius)) return;
        List<Player> audience = feedback.effectViewers(context, center);
        double size = Math.max(0.5D, Math.min(6, radius));
        for (int arm = 0; arm < 3; arm++) for (int i = 0; i < 8; i++) {
            double fraction = (i + 1) / 8D;
            double angle = arm * Math.PI * 2 / 3 + phase * 0.45D + fraction * 1.5D;
            feedback.particle(context, center.clone().add(Math.cos(angle) * size * fraction,
                0.15D + (1 - fraction) * 0.65D, Math.sin(angle) * size * fraction),
                AbilityTheme.GRAVITY.particle(), audience, 1, 0);
        }
    }
}
