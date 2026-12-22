package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.EffectCue;
import kr.newgodwar.ability.feedback.AbilityTheme;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.Collections;
import java.util.List;

@AbilityInfo(
    id = "hera", name = "Hera",
    description = "Membuat sumpah perlindungan dengan satu sekutu dan berbagi berkah ratu saat bersama.",
    normalSkill = "Klik kiri Blaze Rod: Bersumpah selama 8 detik dengan sekutu yang kamu lihat dalam 8 blok. Selama kalian berada dalam 8 blok satu sama lain, keduanya mendapat Resistance I, dan sumpah berakhir jika menjauh.",
    normalStoneCost = 12, normalCooldownSeconds = 35,
    advancedSkill = "Klik kanan Blaze Rod: Menghabiskan sumpah yang aktif untuk memulihkan 4 HP kalian berdua dan memberi Absorption I selama 4 detik.",
    advancedStoneCost = 20, advancedCooldownSeconds = 70,
    passiveSkill = "Sumpah hanya bisa dibuat dengan satu orang, dan berakhir jika rekan mati atau keluar dari tim.",
    grade = AbilityGrade.B
)
final class HeraAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .advanced(EffectCue.HEAL)
        .dedicated()
        .effect(EffectCue.HEAL, AbilityDesigns.OATH_KNOT)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private Player partner;
    private int bondTask = -1;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (partner != null) return;
        Player target = targetPlayerInSight(context, player, 8, true);
        if (target == null || target.isDead() || !useNormal(context, player)) return;
        partner = target;
        feedback.affected(context, target, "Sumpah Pelindung dengan Hera · Tetaplah dalam 8 blok satu sama lain", false, true);
        final int[] remaining = {8};
        bondTask = scheduleRepeating(context, () -> {
            if (!bondValid(context) || remaining[0]-- <= 0) { endBond(); return; }
            effectTicks(player, "RESISTANCE", "DAMAGE_RESISTANCE", 22, 0);
            effectTicks(partner, "RESISTANCE", "DAMAGE_RESISTANCE", 22, 0);
            oath(context, player, partner);
        }, 1, 20);
    }

    private boolean bondValid(AbilityPlayerContext context) {
        return partner != null && alliesInRange(context, context.player().getLocation(), 8).contains(partner);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (!bondValid(context)) {
            endBond();
            sendAbilityMessage(context, player, "failure", "Buat sumpah dengan sekutu di dekatmu dulu.");
            return;
        }
        if (!useAdvanced(context, player)) return;
        Player target = partner;
        endBond();
        restoreHealth(context, player, 4); restoreHealth(context, target, 4);
        effect(context, player, "ABSORPTION", "ABSORPTION", 4, 0);
        effect(context, target, "ABSORPTION", "ABSORPTION", 4, 0);
        feedback.notice(context, target, "Sumpah Lengkap · Pemulihan dan Absorption", false, true);
    }

    private void endBond() { cancelScheduledTask(bondTask); bondTask = -1; partner = null; }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        if (partner != null) lines.add("Sumpah Pelindung · " + partner.getName());
        return lines;
    }

    @Override
    protected void clearTransientState() { partner = null; bondTask = -1; }

    private void oath(AbilityPlayerContext context, Player first, Player second) {
        Location from = first.getLocation().add(0, 1, 0), to = second.getLocation().add(0, 1, 0);
        if (!from.getWorld().equals(to.getWorld())) return;
        List<Player> audience = feedback.hidden(first) || feedback.hidden(second) ? Collections.singletonList(first) : feedback.targetViewers(context, second, to);
        feedback.segment(context, from, to, AbilityTheme.GUARD, audience);
    }
}
