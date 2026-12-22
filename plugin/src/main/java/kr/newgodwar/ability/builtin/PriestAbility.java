package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.EffectCue;
import kr.newgodwar.ability.feedback.AbilityTheme;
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

import java.util.ArrayList;
import java.util.List;
@AbilityInfo(
    id = "priest",
    name = "Priest",
    description = "Memberi diri sendiri dan rekan tim satu berkah tempur atau lebih secara acak.",
    normalSkill = "Klik kiri Blaze Rod: memberi dirimu satu berkah acak atau lebih selama 30 detik.",
    normalStoneCost = 22,
    normalCooldownSeconds = 45,
    advancedSkill = "Klik kanan Blaze Rod: memberi dirimu dan semua rekan tim yang online dan masih hidup satu berkah acak atau lebih selama 30 detik. Tidak ada batas jarak atau world.",
    advancedStoneCost = 40,
    advancedCooldownSeconds = 105,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class PriestAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HEALING)
        .normal(EffectCue.GUARD)
        .advanced(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.BLESSING)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            bless(context, player);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = alliedPlayers(context, player, true);
        if (targets.isEmpty()) {
            player.sendMessage("Tidak ada rekan tim yang bisa menerima kemampuan!");
            return;
        }
        if (useAdvanced(context, player)) {
            for (Player target : targets) {
                bless(context, target);
            }
        }
    }

    private void bless(AbilityPlayerContext context, Player player) {
        List<String> blessings = new ArrayList<String>();
        if (RANDOM.nextBoolean()) {
            effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 30, 0);
            blessings.add("Resistance");
        }
        if (RANDOM.nextBoolean()) {
            effect(context, player, "STRENGTH", "INCREASE_DAMAGE", 30, 0);
            blessings.add("Strength");
        }
        if (RANDOM.nextBoolean()) {
            effect(context, player, PotionEffectType.REGENERATION, 30, 0);
            blessings.add("Regeneration");
        }
        if (RANDOM.nextBoolean()) {
            effect(context, player, PotionEffectType.SPEED, 30, 0);
            blessings.add("Speed");
        }
        if (RANDOM.nextBoolean()) {
            effect(context, player, "HASTE", "FAST_DIGGING", 30, 0);
            blessings.add("Haste");
        }
        if (blessings.isEmpty()) {
            effect(context, player, PotionEffectType.REGENERATION, 30, 0);
            blessings.add("Regeneration");
        }
        feedback.notice(context, player, "Berkah · " + String.join(" / ", blessings) + " 30 detik", false, true);
    }
}
