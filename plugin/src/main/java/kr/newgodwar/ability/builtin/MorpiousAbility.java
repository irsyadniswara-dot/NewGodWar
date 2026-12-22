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
    id = "morpious",
    name = "Morpheus",
    description = "Membuat musuh yang ditunjuk jatuh tertidur.",
    normalSkill = "Tunjuk musuh dengan /x <pemain>, lalu klik kiri Blaze Rod: Memberi musuh yang ditunjuk di world yang sama Blindness dan Slowness IV selama 30 detik. Tidak ada batas jarak atau pandangan.",
    normalStoneCost = 20,
    normalCooldownSeconds = 100,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Tunjuk dulu musuh yang ingin ditidurkan dengan /x <pemain>.",
    grade = AbilityGrade.B
)
final class MorpiousAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .hit(EffectCue.SLEEP)
        .received(EffectCue.SLEEP, AbilityDesigns.DREAM)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public boolean requiresTarget() {
        return true;
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = commandTargetPlayer(context, player, false);
        if (target == null) {
            return;
        }
        if (useNormal(context, player)) {
            sleepTarget(context, target);
        }
    }

    private void sleepTarget(AbilityPlayerContext context, Player target) {
        effect(context, target, PotionEffectType.BLINDNESS, 30, 0);
        effect(context, target, "SLOWNESS", "SLOW", 30, 3);
    }
}
