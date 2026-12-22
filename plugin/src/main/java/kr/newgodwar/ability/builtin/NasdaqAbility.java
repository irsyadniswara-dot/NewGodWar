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
    id = "nasdaq",
    name = "NASDAQ",
    description = "Mempertaruhkan Iron Ingot atau Diamond untuk mencoba menggandakan resource secara acak.",
    normalSkill = "Pegang Iron Ingot atau Diamond lalu klik kiri: Mencoba menyalin sejumlah yang dipegang. Peluang dasar: Iron Ingot 25%, Diamond 5%.",
    normalStoneCost = 16,
    normalCooldownSeconds = 45,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Jika berhasil, kamu mendapat jumlah yang sama lagi, dan jika gagal, semua item yang dipegang hilang. Blaze Rod tidak diperlukan.",
    grade = AbilityGrade.B
)
final class NasdaqAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.CRAFT)
        .hit(EffectCue.ITEM)
        .effect(EffectCue.ITEM, AbilityDesigns.STOCK_SPLIT)
        .effect(EffectCue.HUNGER, AbilityDesigns.STOCK_CRASH)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onInteract(AbilityPlayerContext context, PlayerInteractEvent event) {
        Player player = context.player();
        if (isLeft(event.getAction()) && (holding(player, Material.IRON_INGOT) || holding(player, Material.DIAMOND))) {
            nasdaq(context, player);
        }
    }

    private void nasdaq(AbilityPlayerContext context, Player player) {
        if (!readyNormal(context, player, 1) || !hasNormalCost(context, player)) {
            return;
        }
        ItemStack item = player.getItemInHand();
        int successPercent = successPercent(context, item.getType());
        takeNormalCost(context, player);
        setCooldown(context, 1, context.ability().normalCooldownSeconds());
        feedback.activated(context, player, false);
        if (rollPercent(successPercent)) {
            give(player, item);
            feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.ITEM);
            sendAbilityMessage(context, player, "success", ChatColor.GREEN + "Berhasil menyalin. Peluang " + successPercent + "%");
        } else {
            player.getInventory().removeItem(item.clone());
            feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.HUNGER);
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Gagal menyalin dan resource yang dipegang hilang. Peluang " + successPercent + "%");
        }
    }

    private int successPercent(AbilityPlayerContext context, Material material) {
        String path = material == Material.DIAMOND ? "abilities.nasdaq.diamond-success-percent" : "abilities.nasdaq.iron-success-percent";
        int fallback = material == Material.DIAMOND ? 5 : 25;
        return Math.max(0, Math.min(100, context.plugin().getConfig().getInt(path, fallback)));
    }
}
