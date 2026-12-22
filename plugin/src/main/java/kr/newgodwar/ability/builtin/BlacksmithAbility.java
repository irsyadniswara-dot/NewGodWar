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
    id = "blacksmith",
    name = "Blacksmith",
    description = "Mengubah Cobblestone jadi besi dan Iron Ingot jadi Diamond untuk membantu perkembangan perlengkapan.",
    normalSkill = "Klik kiri Blaze Rod: Membuat 3 Iron Ingot dari 64 Cobblestone.",
    normalStoneCost = 64,
    normalCooldownSeconds = 40,
    advancedSkill = "Klik kanan Blaze Rod: Membuat 1 Diamond dari 15 Iron Ingot. Tidak memakai Cobblestone.",
    advancedStoneCost = 0,
    advancedCooldownSeconds = 180,
    passiveSkill = "tiada",
    grade = AbilityGrade.B
)
final class BlacksmithAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.CRAFT)
        .normal(EffectCue.FORGE)
        .advanced(EffectCue.CHARGE)
        .effect(EffectCue.FORGE, AbilityDesigns.IRON_FORGE)
        .effect(EffectCue.CHARGE, AbilityDesigns.GEM_FORGE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            give(player, Material.IRON_INGOT, 3);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (use(context, player, 2, Material.IRON_INGOT, 15, 180)) {
            give(player, Material.DIAMOND, 1);
        }
    }
}
