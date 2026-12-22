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
    id = "hecate",
    name = "Hecate",
    description = "Bersembunyi singkat dan memberi kutukan lemah pada musuh yang ditentukan.",
    normalSkill = "Klik kiri Blaze Rod: Tak terlihat dan mendapat Speed selama 8 detik.",
    normalStoneCost = 14,
    normalCooldownSeconds = 75,
    advancedSkill = "Tentukan musuh dengan /x <pemain> lalu klik kanan Blaze Rod: Memberi Blindness 7 detik dan Slowness II 8 detik pada musuh target di world yang sama. Tanpa batas jarak dan pandangan.",
    advancedStoneCost = 20,
    advancedCooldownSeconds = 115,
    passiveSkill = "Tentukan musuh yang akan dikutuk lebih dulu dengan /x <pemain>.",
    grade = AbilityGrade.B
)
final class HecateAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .normal(EffectCue.STEALTH)
        .advanced(EffectCue.POISON)
        .hit(EffectCue.STEALTH)
        .privateCast()
        .effect(EffectCue.STEALTH, AbilityDesigns.WITCH_MOONS)
        .effect(EffectCue.POISON, AbilityDesigns.WITCH_MOONS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public boolean requiresTarget() {
        return true;
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            effect(context, player, PotionEffectType.INVISIBILITY, 8, 0);
            effect(context, player, PotionEffectType.SPEED, 8, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = commandTargetPlayer(context, player, false);
        if (target == null) {
            return;
        }
        if (useAdvanced(context, player)) {
            effect(context, target, PotionEffectType.BLINDNESS, 7, 0);
            effect(context, target, "SLOWNESS", "SLOW", 8, 1);
            target.sendMessage(ChatColor.DARK_PURPLE + "Kutukan Hecate mengaburkan pandanganmu.");
        }
    }
}
