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
    id = "goldspoon",
    name = "Golden Spoon",
    description = "Memulai dengan perlengkapan warisan dan mengundi perlengkapan baru secara berkala.",
    normalSkill = "Klik kiri Blaze Rod: Mendapat Golden Leggings (90%) atau Diamond Leggings (10%). Tidak memakai Cobblestone.",
    normalStoneCost = 0,
    normalCooldownSeconds = 45,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Saat menerima kemampuan, kamu mendapat perlengkapan warisan sekali dan cooldown suplai dimulai. Kematian tidak memberi perlengkapan tambahan dan tidak mereset cooldown.",
    grade = AbilityGrade.B
)
final class GoldspoonAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.CRAFT)
        .normal(EffectCue.ITEM)
        .hit(EffectCue.ITEM)
        .effect(EffectCue.ITEM, AbilityDesigns.GOLD_SPOON)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        inherit(context);
        setCooldown(context, 1, context.ability().normalCooldownSeconds());
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) inherit(context);
    }

    private void inherit(AbilityPlayerContext context) {
        give(context.player(), rollChance(9, 10) ? material("GOLDEN_LEGGINGS", "GOLD_LEGGINGS") : Material.DIAMOND_LEGGINGS, 1);
        feedback.castCue(context, context.player(), EffectCue.ITEM);
    }
}
