package kr.newgodwar.ability.builtin;

import kr.newgodwar.util.InventoryItems;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

@AbilityInfo(
    id = "honggildong",
    name = "Hong Gil-dong",
    description = "Menyelinap sebagai pencuri budiman yang lincah dan merampas banyak Cobblestone musuh.",
    normalSkill = "Klik kiri Blaze Rod: Menjadi tak terlihat selama 9 detik dan mendapat Speed II selama 10 detik.",
    normalStoneCost = 10,
    normalCooldownSeconds = 55,
    advancedSkill = "Klik kanan Blaze Rod: Mencuri hingga 24 Cobblestone dari musuh yang kamu lihat dalam 20 blok dan memberinya Nausea 8 detik. Kamu tak terlihat selama 7 detik.",
    advancedStoneCost = 20,
    advancedCooldownSeconds = 100,
    passiveSkill = "Saat diserang, ada peluang 25% mendapat Speed II selama 8 detik.",
    grade = AbilityGrade.B
)
final class HongGildongAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .normal(EffectCue.STEALTH)
        .advanced(EffectCue.STEALTH)
        .hit(EffectCue.STEALTH)
        .privateCast()
        .effect(EffectCue.STEALTH, AbilityDesigns.CLOUD_STEP)
        .effect(EffectCue.WIND, AbilityDesigns.CLOUD_STEP)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (!useNormal(context, player)) {
            return;
        }
        effect(context, player, PotionEffectType.INVISIBILITY, 9, 0);
        effect(context, player, PotionEffectType.SPEED, 10, 1);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 20, false);
        if (target == null) {
            return;
        }
        if (!useAdvanced(context, player)) {
            return;
        }
        int stolen = Math.min(24, InventoryItems.count(target.getInventory(), COBBLESTONE));
        if (stolen > 0 && InventoryItems.take(target.getInventory(), COBBLESTONE, stolen)) {
            give(player, COBBLESTONE, stolen);
        }
        effect(context, player, PotionEffectType.INVISIBILITY, 7, 0);
        effect(context, target, PotionEffectType.CONFUSION, 8, 0);
        player.sendMessage(ChatColor.GREEN + "Cobblestone " + stolen + " buah berhasil dicuri.");
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && oneIn(4)) {
            if (appliedEffect(context, context.player(), PotionEffectType.SPEED, 8, 1))
                feedback.castCue(context, context.player(), EffectCue.WIND);
        }
    }

}
