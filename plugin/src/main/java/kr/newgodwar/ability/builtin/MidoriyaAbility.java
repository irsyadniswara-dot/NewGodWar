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
    id = "midoriya",
    name = "Midoriya",
    description = "Setelah menyiapkan One For All, kamu memberi damage besar dengan serangan tangan kosong.",
    normalSkill = "Klik kiri Blaze Rod: Menyiapkan One For All. Cobblestone dan cooldown baru terpakai saat serangan benar-benar mengenai.",
    normalStoneCost = 50,
    normalCooldownSeconds = 150,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Setelah siap, memukul musuh dengan tangan kosong memberi damage 200. Karena hentakan, kamu terkena Nausea, Hunger, Weakness, dan Slowness selama 12 detik.",
    grade = AbilityGrade.A
)
final class MidoriyaAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.LIGHTNING)
        .hit(EffectCue.HIT)
        .passive(EffectCue.CHARGE)
        .effect(EffectCue.HIT, AbilityDesigns.GREEN_SMASH)
        .effect(EffectCue.CHARGE, AbilityDesigns.GREEN_READY)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean ready;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (hasNormalCost(context, player) && readyNormal(context, player, 1)) {
            ready = true;
            feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.CHARGE);
            player.sendMessage(ChatColor.YELLOW + "One" + ChatColor.GREEN + " For " + ChatColor.AQUA + "All" + ChatColor.WHITE + " sudah siap!");
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        Player player = context.player();
        if (attacker && ready && player.getItemInHand().getType() == Material.AIR && useNormal(context, player)) {
            ready = false;
            confirmedAttack(context, event, opponent);
            event.setDamage(200.0D);
            effect(context, player, "NAUSEA", "CONFUSION", 12, 0);
            effect(context, player, PotionEffectType.HUNGER, 12, 0);
            effect(context, player, PotionEffectType.WEAKNESS, 12, 0);
            effect(context, player, "SLOWNESS", "SLOW", 12, 0);
        }
    }
}
