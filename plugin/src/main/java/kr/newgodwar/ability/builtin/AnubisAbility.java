package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.ObjectModel;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;

import static kr.newgodwar.ability.feedback.ModelParts.*;

@AbilityInfo(
    id = "anubis", name = "Anubis",
    description = "Menumpuk damage dari musuh di timbangan lalu mengembalikannya.",
    normalSkill = "Blaze Rod klik kiri: menandai musuh dalam 20 blok yang kamu lihat sebagai target penghakiman selama 8 detik. Damage yang diterima dari musuh itu dicatat di timbangan, maksimal 4.",
    normalStoneCost = 10, normalCooldownSeconds = 35,
    advancedSkill = "Blaze Rod klik kanan: target penghakiman yang terlihat dalam 24 blok terkena damage 4 + berat timbangan, dan kamu memulihkan maksimal 3 HP sesuai HP yang benar-benar berkurang.",
    advancedStoneCost = 22, advancedCooldownSeconds = 70,
    passiveSkill = "Semakin sering target penghakiman menyerang Anubis, semakin berat harga yang dibayar. HP tidak bisa diserap dari damage yang diblokir.",
    grade = AbilityGrade.A
)
final class AnubisAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private Player judged;
    private double burden;
    private int scaleTask = -1;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (judged != null) return;
        Player target = targetPlayerInSight(context, player, 20, false);
        if (target == null || !useNormal(context, player)) return;
        judged = target; burden = 0;
        feedback.affected(context, target, "Timbangan Hati · damage yang diberikan ke Anubis ditambahkan ke penghakiman", true, true);
        final int[] remaining = {16};
        scaleTask = scheduleRepeating(context, () -> {
            if (!validEnemy(context, judged, 24) || remaining[0]-- <= 0) { endJudgment(); return; }
            scales(context, judged, burden);
        }, 1, 10);
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && opponent.equals(judged) && validEnemy(context, opponent, 24) && !event.isCancelled())
            burden = Math.min(4, burden + Math.max(0, event.getFinalDamage()));
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (!validEnemy(context, judged, 24) || !player.hasLineOfSight(judged)) {
            sendAbilityMessage(context, player, "failure", "Butuh target penghakiman dalam pandanganmu.");
            return;
        }
        if (!useAdvanced(context, player)) return;
        Player target = judged;
        double amount = 4 + burden;
        scales(context, target, burden);
        endJudgment();
        double before = target.getHealth();
        damage(context, target, amount, player);
        if (active(context)) restoreHealth(context, player, Math.min(3, Math.max(0, before - target.getHealth())));
    }

    private void endJudgment() { cancelScheduledTask(scaleTask); scaleTask = -1; judged = null; burden = 0; }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        if (judged != null) lines.add("Timbangan Hati · " + judged.getName() + " · " + (int) Math.ceil(burden) + "/4");
        return lines;
    }

    @Override
    protected void clearTransientState() { judged = null; burden = 0; scaleTask = -1; }

    static final ObjectModel SCALES = ObjectModel.animated((phase, detail) -> {
        List<ObjectModel.Part> out = new ArrayList<ObjectModel.Part>();
        double tilt = Math.min(4, detail) * 0.08;
        box(out, "GOLD_BLOCK", 0, -0.12, 0, 0.055, 0.9, 0.055, 0, 0);
        box(out, "GOLD_BLOCK", 0, 0.1, 0, 1.25, 0.055, 0.055, -tilt, 0);
        for (int side : new int[] {-1, 1}) {
            double y = 0.1 - side * Math.sin(tilt) * 0.6;
            box(out, "IRON_BLOCK", side * 0.6, y - 0.2, 0, 0.025, 0.4, 0.025, 0, 0);
            box(out, "GOLD_BLOCK", side * 0.6, y - 0.42, 0, 0.32, 0.06, 0.28, 0, 0);
        }
        return out;
    });

    private void scales(AbilityPlayerContext context, Player target, double burden) {
        if (target == null || !target.isOnline()) return;
        Location center = kr.newgodwar.ability.feedback.AbilityFeedback.upright(target.getLocation()).add(0, 2.6D, 0);
        if (feedback.followObject("scales:" + target.getUniqueId(), context, SCALES,
            () -> target.isOnline() && !target.isDead() ? kr.newgodwar.ability.feedback.AbilityFeedback.upright(target.getLocation()).add(0, 2.6D, 0) : null,
            () -> feedback.targetViewers(context, target, target.getLocation()), 12, burden)) return;
        feedback.modelOutline(context, center, SCALES, 0, burden, feedback.targetViewers(context, target, center));
    }
}
