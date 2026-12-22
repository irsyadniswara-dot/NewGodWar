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
    id = "persephone",
    name = "Persephone",
    description = "Mendukung medan perang dengan pemulihan musim semi dan akar dunia bawah.",
    normalSkill = "Klik kiri Blaze Rod: Memberi musuh yang kamu lihat dalam 18 blok Slowness IV dan Weakness selama 8 detik.",
    normalStoneCost = 12,
    normalCooldownSeconds = 55,
    advancedSkill = "Klik kanan Blaze Rod: Memulihkan 4 HP kamu dan sekutu radius 7 blok serta memberi Regeneration 8 detik.",
    advancedStoneCost = 22,
    advancedCooldownSeconds = 115,
    passiveSkill = "Saat menerima damage dan HP menjadi 8 (4 hati) atau kurang, ada peluang 30% mendapat Regeneration 8 detik. Setelah aktif, tidak aktif lagi selama 60 detik.",
    grade = AbilityGrade.A
)
final class PersephoneAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.NATURE)
        .advanced(EffectCue.HEAL)
        .hit(EffectCue.ROOT)
        .benefit(EffectCue.HEAL)
        .received(EffectCue.ROOT, AbilityDesigns.UNDERWORLD_ROOTS)
        .effect(EffectCue.HEAL, AbilityDesigns.POMEGRANATE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private long bloomReadyAt;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 18, false);
        if (target == null) {
            return;
        }
        if (useNormal(context, player)) {
            effect(context, target, "SLOWNESS", "SLOW", 8, 3);
            effect(context, target, PotionEffectType.WEAKNESS, 8, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 7, true);
        targets.add(player);
        if (useAdvanced(context, player)) {
            for (Player target : targets) {
                restoreHealthApplied(context, target, 4.0D);
                effect(context, target, PotionEffectType.REGENERATION, 8, 0);
            }
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        long now = System.currentTimeMillis();
        Player player = context.player();
        double remaining = player.getHealth() - event.getFinalDamage();
        // Lethal hits cannot be saved by regeneration, so only react to surviving at low health.
        if (now < bloomReadyAt || event.isCancelled() || remaining <= 0.0D || remaining > 8.0D) {
            return;
        }
        if (rollChance(3, 10)) {
            bloomReadyAt = now + context.plugin().abilities().scaleCooldownMillis(60 * 1000L);
            effect(context, player, PotionEffectType.REGENERATION, 8, 0);
            player.sendMessage(ChatColor.GREEN + "Aura musim semi Persephone mekar sejenak.");
        }
    }
}
