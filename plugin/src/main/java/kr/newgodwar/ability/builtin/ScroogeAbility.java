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
    id = "scrooge",
    name = "Scrooge",
    description = "Mengurangi biaya Cobblestone kemampuan seluruh tim hingga setengahnya.",
    normalSkill = "tiada",
    normalStoneCost = 0,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Biaya Cobblestone kemampuan seluruh anggota tim yang sama, termasuk dirimu, menjadi setengah (dibulatkan ke bawah). Bahan lain seperti Iron Ingot tidak berubah.",
    grade = AbilityGrade.S
)
final class ScroogeAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.CRAFT)
        .passive(EffectCue.ITEM)
        .effect(EffectCue.ITEM, AbilityDesigns.LEDGER)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onAssign(AbilityPlayerContext context) {
        feedback.passive(context, "Biaya Cobblestone tim turun 50%");
    }
}
