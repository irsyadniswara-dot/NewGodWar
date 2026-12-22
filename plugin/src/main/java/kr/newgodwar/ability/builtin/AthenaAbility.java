package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;
import kr.newgodwar.ability.feedback.ObjectModel;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

import static kr.newgodwar.ability.feedback.ModelParts.*;

@AbilityInfo(
    id = "athena", name = "Athena",
    description = "Menahan serangan dan membalas, lalu membentuk formasi untuk melindungi sekutu.",
    normalSkill = "Blaze Rod klik kiri: mengurangi damage jarak dekat pertama yang diterima dalam 4 detik sebesar 60%. Jika berhasil bertahan, serangan jarak dekat berikutnya dalam 6 detik mendapat tambahan damage 3.",
    normalStoneCost = 10, normalCooldownSeconds = 25,
    advancedSkill = "Blaze Rod klik kanan: membentuk formasi di radius 5 blok di depanmu selama 6 detik. Sekutu di dalam formasi mendapat Resistance II.",
    advancedStoneCost = 24, advancedCooldownSeconds = 75,
    passiveSkill = "Serangan balik hanya bisa dipakai sekali per pertahanan yang berhasil. Formasi terkunci di posisi dan arah awal.",
    grade = AbilityGrade.A
)
final class AthenaAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean guarding, riposte, formation;
    private int combatTask = -1;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (guarding || riposte || !useNormal(context, player)) return;
        guarding = true;
        feedback.cue(context, player, kr.newgodwar.ability.feedback.EffectCue.GUARD);
        combatTask = scheduleLater(context, () -> { guarding = false; combatTask = -1; }, 80);
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (event.isCancelled() || event.getDamage() <= 0) return;
        if (!attacker && guarding && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
            && event.getDamager().equals(opponent) && validEnemy(context, opponent, 5)) {
            guarding = false; riposte = true;
            event.setDamage(event.getDamage() * 0.4D);
            cancelScheduledTask(combatTask);
            combatTask = scheduleLater(context, () -> { riposte = false; combatTask = -1; }, 120);
            feedback.cue(context, context.player(), kr.newgodwar.ability.feedback.EffectCue.GUARD);
            feedback.progress(context, "Aegis Berhasil Bertahan · balas di serangan berikutnya");
        } else if (riposte && directAttack(context, event, opponent, attacker)) {
            riposte = false; cancelScheduledTask(combatTask); combatTask = -1;
            event.setDamage(event.getDamage() + 3);
            feedback.spear(context, context.player().getEyeLocation(), opponent.getEyeLocation());
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (formation || !useAdvanced(context, player)) return;
        formation = true;
        Location center = player.getLocation();
        Vector facing = horizontalDirection(center);
        for (int i = 0; i < 6; i++) scheduleLater(context, () -> {
            if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
            phalanx(context, center, facing);
            for (Player target : alliesInRange(context, center, 5)) {
                Vector offset = target.getLocation().toVector().subtract(center.toVector()).setY(0);
                if (offset.dot(facing) >= -0.25D) effectTicks(target, "RESISTANCE", "DAMAGE_RESISTANCE", 22, 1);
            }
        }, i * 20L);
        scheduleLater(context, () -> formation = false, 120);
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        if (guarding) lines.add("Aegis · Menahan serangan jarak dekat pertama");
        if (riposte) lines.add("Aegis · Serangan balik siap");
        return lines;
    }

    @Override
    protected void clearTransientState() { guarding = false; riposte = false; formation = false; combatTask = -1; }

    static final ObjectModel PHALANX = ObjectModel.animated((phase, detail) -> {
        List<ObjectModel.Part> out = new ArrayList<ObjectModel.Part>();
        for (int i = -2; i <= 2; i++) {
            double angle = i * Math.PI / 5;
            shield(out, Math.sin(angle) * 4.5, 0, Math.cos(angle) * 4.5);
        }
        return out;
    });

    private void phalanx(AbilityPlayerContext context, Location center, org.bukkit.util.Vector facing) {
        if (center == null || center.getWorld() == null) return;
        Location anchor = center.clone().setDirection(facing);
        if (feedback.object(context, "phalanx", PHALANX, anchor, 22, 1)) return;
        List<Player> audience = feedback.effectViewers(context, center);
        org.bukkit.util.Vector side = new org.bukkit.util.Vector(-facing.getZ(), 0, facing.getX());
        for (int i = 0; i < 5; i++) {
            double angle = (i - 2) * Math.PI / 5;
            Location point = center.clone().add(facing.clone().multiply(Math.cos(angle) * 4.5D))
                .add(side.clone().multiply(Math.sin(angle) * 4.5D));
            point.setDirection(facing);
            feedback.drawCue(context, point, EffectCue.GUARD, audience, null, false);
        }
    }
}
