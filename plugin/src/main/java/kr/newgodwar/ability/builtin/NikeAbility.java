package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;
import kr.newgodwar.game.GodTeam;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.Vector;

import java.util.List;

@AbilityInfo(
    id = "nike", name = "Nike",
    description = "Menyerbu dengan sayap kemenangan dan mengubah laurel hasil kill menjadi berkah kemenangan untuk sekutu.",
    normalSkill = "Klik kiri Blaze Rod: Menerjang dengan sayap ke arah yang kamu lihat. Damage jatuh pertama dalam 6 detik diabaikan.",
    normalStoneCost = 10, normalCooldownSeconds = 25,
    advancedSkill = "Klik kanan Blaze Rod: Menghabiskan semua laurel untuk memulihkan sekutu radius 8 blok sebanyak jumlah laurel + 2, dan memberi Speed I selama 4 + jumlah laurel × 2 detik.",
    advancedStoneCost = 18, advancedCooldownSeconds = 60,
    passiveSkill = "Membunuh musuh secara langsung memberi 1 laurel. Maksimal 3, dan hilang jika kamu mati atau kehilangan kemampuan.",
    grade = AbilityGrade.B
)
final class NikeAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.WIND)
        .advanced(EffectCue.HEAL)
        .dedicated()
        .effect(EffectCue.HEAL, AbilityDesigns.VICTORY)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private int laurels;
    private boolean wingGuard;
    private int wingTask = -1;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (!useNormal(context, player)) return;
        player.setVelocity(horizontalDirection(player.getLocation()).multiply(1.1D).setY(0.35D));
        wingGuard = true;
        cancelScheduledTask(wingTask);
        wingTask = scheduleLater(context, () -> { wingGuard = false; wingTask = -1; }, 120);
        wings(context, player.getLocation(), laurels);
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (wingGuard && !event.isCancelled() && event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
            wingGuard = false; cancelScheduledTask(wingTask); wingTask = -1;
        }
    }

    @Override
    public void onKill(AbilityKillContext context) {
        AbilityPlayerContext playerContext = new AbilityPlayerContext(context.plugin(), context.killer(), context.ability());
        GodTeam victimTeam = context.plugin().game().teamOf(context.victim());
        if (!active(playerContext) || victimTeam == null || victimTeam == context.plugin().game().teamOf(context.killer())) return;
        if (laurels < 3) {
            laurels++;
            feedback.progress(playerContext, "Laurel Kemenangan · " + laurels + "/3");
        }
        laurel(playerContext, context.killer().getLocation(), laurels);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (laurels == 0) {
            sendAbilityMessage(context, player, "failure", "Dapatkan laurel kemenangan dengan membunuh musuh.");
            return;
        }
        if (!useAdvanced(context, player)) return;
        int victory = laurels;
        laurels = 0;
        for (Player target : alliesInRange(context, player.getLocation(), 8)) {
            restoreHealth(context, target, 2 + victory);
            effect(context, target, "SPEED", "SPEED", 4 + victory * 2, 0);
        }
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        lines.add("Laurel Kemenangan · " + laurels + "/3");
        return lines;
    }

    @Override
    protected void clearTransientState() { laurels = 0; wingGuard = false; wingTask = -1; }

    private void wings(AbilityPlayerContext context, Location center, int laurels) {
        if (center == null || center.getWorld() == null) return;
        List<Player> audience = feedback.effectViewers(context, center);
        feedback.drawCue(context, center, EffectCue.WINGS, audience, context.player(), true);
        laurel(context, center, laurels);
    }

    private void laurel(AbilityPlayerContext context, Location center, int laurels) {
        if (center == null || center.getWorld() == null || laurels <= 0) return;
        List<Player> audience = feedback.effectViewers(context, center);
        if (feedback.object(context, "laurel", AbilityDesigns.LAUREL,
                kr.newgodwar.ability.feedback.AbilityFeedback.upright(center), 18, laurels)) return;
        for (int i = 0; i < Math.min(3, laurels); i++)
            feedback.particle(context, center.clone().add((i - 1) * 0.3D, 2.4D, 0), AbilityTheme.NATURE.particle(), audience, 2, 0);
    }
}
