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
    id = "tajja",
    name = "Card Shark",
    description = "Menyembunyikan pedang dan memakai serangan tangan kosong seperti pedang.",
    normalSkill = "Klik kiri Blaze Rod: menggunakan satu pedang di inventaris untuk disembunyikan.",
    normalStoneCost = 10,
    normalCooldownSeconds = 60,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Setelah disembunyikan, 10 serangan tangan kosong memberi damage sebesar pedang yang disembunyikan. Menyembunyikan lagi akan menggantinya dengan pedang baru.",
    grade = AbilityGrade.B
)
final class TajjaAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .normal(EffectCue.SLASH)
        .hit(EffectCue.SLASH)
        .privateCast()
        .effect(EffectCue.SLASH, AbilityDesigns.HIDDEN_CARDS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private int tajjaDamage;
    private int tajjaUses;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        boolean hasSword = false;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && isSword(item.getType())) { hasSword = true; break; }
        }
        if (!hasSword) {
            sendAbilityMessage(context, player, "failure", "Tidak ada pedang untuk dipakai di inventaris.");
            return;
        }
        if (useNormal(context, player)) {
            stealSword(player);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker && context.player().getItemInHand().getType() == Material.AIR && tajjaDamage > 0) {
            event.setDamage(tajjaDamage);
            confirmedAttack(context, event, opponent);
            tajjaUses--;
            if (tajjaUses <= 0) {
                tajjaDamage = 0;
            }
        }
    }

    private void stealSword(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && isSword(item.getType())) {
                tajjaDamage = swordDamage(item.getType());
                tajjaUses = 10;
                ItemStack consumed = item.clone();
                consumed.setAmount(1);
                player.getInventory().removeItem(consumed);
                player.sendMessage("Tangan lebih cepat daripada mata.");
                return;
            }
        }
        player.sendMessage("Tidak ada pedang untuk dipakai di inventaris.");
    }
}
