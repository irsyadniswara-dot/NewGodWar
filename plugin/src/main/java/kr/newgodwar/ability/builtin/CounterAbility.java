package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.AbilityGrade;
import kr.newgodwar.ability.api.AbilityInfo;
import kr.newgodwar.ability.api.AbilityPlayerContext;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.ArrayList;
import java.util.List;

@AbilityInfo(
    id = "counter",
    name = "Counter",
    description = "Bersiap tempur dengan Haste dan menyegel kemampuan musuh sementara.",
    normalSkill = "Tentukan musuh dengan /x <pemain> lalu klik kiri Blaze Rod: Menyegel kemampuan musuh target di world yang sama selama 12 detik. Tanpa batas jarak dan pandangan.",
    normalStoneCost = 20,
    normalCooldownSeconds = 90,
    advancedSkill = "Klik kanan Blaze Rod: Menyegel kemampuan musuh radius 10 blok selama 6 detik dan kamu mendapat Haste II selama 10 detik.",
    advancedStoneCost = 32,
    advancedCooldownSeconds = 150,
    passiveSkill = "Selalu mendapat Haste I. Tentukan musuh yang akan disegel lebih dulu dengan /x <pemain>.",
    grade = AbilityGrade.S
)
final class CounterAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.RUNE)
        .hit(EffectCue.SEAL)
        .received(EffectCue.SEAL, AbilityDesigns.COUNTER_LOCK)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private static final int ADVANCED_RANGE = 10;
    private static final int NORMAL_SUPPRESS_SECONDS = 12;
    private static final int ADVANCED_SUPPRESS_SECONDS = 6;

    @Override
    public boolean requiresTarget() {
        return true;
    }

    @Override
    public void onAssign(AbilityPlayerContext context) {
        effect(context, context.player(), "HASTE", "FAST_DIGGING", 24 * 60 * 60, 0);
    }

    @Override
    public void onRemove(AbilityPlayerContext context) {
        removeEffect(context.player(), "HASTE", "FAST_DIGGING");
    }

    @Override
    public void onRespawn(AbilityPlayerContext context, PlayerRespawnEvent event) {
        respawnEffect(context, "HASTE", "FAST_DIGGING", 24 * 60 * 60, 0);
    }

    @Override
    public void onTick(AbilityPlayerContext context) {
        effect(context, context.player(), "HASTE", "FAST_DIGGING", 6, 0);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = commandTargetPlayer(context, player, false);
        if (target == null || !canSuppress(context, player, target)) {
            return;
        }
        if (!useNormal(context, player)) {
            return;
        }
        if (context.plugin().abilities().suppressAbility(target, NORMAL_SUPPRESS_SECONDS)) {
            feedback.affected(context, target, "Segel kemampuan · 12 detik", true, true);
        }
        player.sendMessage(ChatColor.DARK_PURPLE + target.getName() + ": kemampuannya disegel.");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = suppressibleTargets(context, player);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Tidak ada kemampuan musuh di sekitar yang bisa disegel.");
            return;
        }
        if (!useAdvanced(context, player)) {
            return;
        }
        for (Player target : targets) {
            if (context.plugin().abilities().suppressAbility(target, ADVANCED_SUPPRESS_SECONDS)) {
                feedback.affected(context, target, "Kemampuan disegel · 6 detik", true, true);
            }
        }
        effect(context, player, "HASTE", "FAST_DIGGING", 10, 1);
        player.sendMessage(ChatColor.DARK_PURPLE + "Kemampuan " + targets.size() + " musuh di sekitar disegel.");
    }

    private boolean canSuppress(AbilityPlayerContext context, Player player, Player target) {
        if (context.plugin().abilities().session(target) == null) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Target tidak punya kemampuan yang bisa disegel.");
            return false;
        }
        if (context.plugin().abilities().isAbilitySuppressed(target)) {
            sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Kemampuan target sudah disegel.");
            return false;
        }
        return true;
    }

    private List<Player> suppressibleTargets(AbilityPlayerContext context, Player player) {
        List<Player> result = new ArrayList<Player>();
        for (Player target : nearbyPlayers(context, player, ADVANCED_RANGE, false)) {
            if (context.plugin().abilities().session(target) != null
                && !context.plugin().abilities().isAbilitySuppressed(target)) {
                result.add(target);
            }
        }
        return result;
    }
}
