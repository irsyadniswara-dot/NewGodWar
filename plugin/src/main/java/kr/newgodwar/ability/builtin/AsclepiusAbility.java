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
    id = "asclepius",
    name = "Asclepius",
    description = "Memulihkan dirimu atau sekutu di sekitar sepenuhnya.",
    normalSkill = "Blaze Rod klik kiri: memulihkan dirimu sepenuhnya.",
    normalStoneCost = 10,
    normalCooldownSeconds = 60,
    advancedSkill = "Blaze Rod klik kanan: memulihkan sepenuhnya semua sekutu lain dalam radius 5 blok. Tidak aktif jika tidak ada sekutu di sekitar.",
    advancedStoneCost = 15,
    advancedCooldownSeconds = 120,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class AsclepiusAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HEALING)
        .normal(EffectCue.HEAL)
        .advanced(EffectCue.HEAL)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.HEAL, AbilityDesigns.MEDICINE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            heal(context, player);
            feedback.notice(context, player, "Pulih Penuh", false);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 5, true);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dipakai.");
            return;
        }
        if (useAdvanced(context, player)) {
            for (Player target : targets) {
                heal(context, target);
                feedback.notice(context, target, "Pulih Penuh", false);
            }
        }
    }
}
