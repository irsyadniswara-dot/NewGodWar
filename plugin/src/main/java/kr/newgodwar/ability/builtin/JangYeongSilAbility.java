package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "jangyeongsil",
    name = "Jang Yeong-sil",
    description = "Membantu sekutu menambang dan menyerbu dengan komponen praktis dan alat bantu tempur.",
    normalSkill = "Klik kiri Blaze Rod: Membuat 1 komponen dan mendapat Haste II selama 12 detik. Jika terkumpul 3 komponen, kamu membuat Iron Pickaxe.",
    normalStoneCost = 12,
    normalCooldownSeconds = 60,
    advancedSkill = "Klik kanan Blaze Rod: Memberi dirimu dan sekutu radius 10 blok Haste II 12 detik, Speed 10 detik, dan Resistance 8 detik.",
    advancedStoneCost = 30,
    advancedCooldownSeconds = 145,
    passiveSkill = "Saat menyerang dengan pickaxe, ada peluang 25% menambah damage 2 dan memberi Slowness 6 detik.",
    grade = AbilityGrade.A
)
final class JangYeongSilAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.CRAFT)
        // Assembly and the advanced device use source scenes; allies receive separate buff marks.
        .advanced(EffectCue.CLEANSE)
        .hit(EffectCue.HIT)
        .benefit(EffectCue.GUARD)
        .effect(EffectCue.FORGE, AbilityDesigns.PART_ONE)
        .effect(EffectCue.ARCANE, AbilityDesigns.PART_TWO)
        .effect(EffectCue.CHARGE, AbilityDesigns.PICKAXE_CRAFT)
        .effect(EffectCue.CLEANSE, AbilityDesigns.DEVICE_FIELD)
        .received(EffectCue.GUARD, AbilityDesigns.GEAR_MARK)
        .received(EffectCue.WIND, AbilityDesigns.GEAR_MARK)
        .effect(EffectCue.HIT, AbilityDesigns.PICKAXE_STRIKE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private static final int PICKAXE_PARTS_REQUIRED = 3;

    private int pickaxeParts;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (!useNormal(context, player)) {
            return;
        }
        pickaxeParts++;
        effect(context, player, "HASTE", "FAST_DIGGING", 12, 1);
        feedback.castCue(context, player, pickaxeParts >= PICKAXE_PARTS_REQUIRED ? EffectCue.CHARGE
            : pickaxeParts == 1 ? EffectCue.FORGE : EffectCue.ARCANE);
        if (pickaxeParts >= PICKAXE_PARTS_REQUIRED) {
            pickaxeParts = 0;
            give(player, Material.IRON_PICKAXE, 1);
            player.sendMessage(ChatColor.AQUA + "Komponen Jang Yeong-sil selesai dan kamu membuat Iron Pickaxe.");
            return;
        }
        player.sendMessage(ChatColor.AQUA + "Berhasil membuat komponen Iron Pickaxe. "
            + ChatColor.GRAY + "(" + pickaxeParts + "/" + PICKAXE_PARTS_REQUIRED + ")");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 10, true);
        targets.add(player);
        if (!useAdvanced(context, player)) {
            return;
        }
        for (Player target : targets) {
            effect(context, target, "HASTE", "FAST_DIGGING", 12, 1);
            effect(context, target, PotionEffectType.SPEED, 10, 0);
            effect(context, target, "RESISTANCE", "DAMAGE_RESISTANCE", 8, 0);
        }
        player.sendMessage(ChatColor.AQUA + "Alat Jang Yeong-sil membantu sekutu bersiap bertempur.");
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, org.bukkit.event.entity.EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker && isPickaxe(context.player().getItemInHand().getType()) && oneIn(4)) {
            event.setDamage(event.getDamage() + 2.0D);
            confirmedAttack(context, event, opponent);
            effect(context, opponent, "SLOWNESS", "SLOW", 6, 0);
        }
    }
}
