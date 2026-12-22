package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "sejong",
    name = "Sejong the Great",
    description = "Memperkuat sekutu dengan kebijaksanaan Jiphyeonjeon dan menyegel kemampuan musuh dengan titah Hunminjeongeum.",
    normalSkill = "Klik kiri Blaze Rod: memberi dirimu dan sekutu dalam radius 8 blok Regeneration I 6 detik dan Haste II 8 detik, serta menambah level pengalaman sebanyak 1.",
    normalStoneCost = 10,
    normalCooldownSeconds = 30,
    advancedSkill = "Klik kanan Blaze Rod: menyegel kemampuan musuh yang kamu tatap dalam jarak 28 blok selama 10 detik, serta memberi Blindness 8 detik dan Weakness serta Slowness III 12 detik.",
    advancedStoneCost = 64,
    advancedCooldownSeconds = 300,
    passiveSkill = "Saat menerima kemampuan, kamu mendapat buku. Menyerang sambil memegang buku menambah damage sebesar 35%.",
    grade = AbilityGrade.S
)
final class SejongAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.RUNE)
        .normal(EffectCue.HEAL)
        .advanced(EffectCue.SEAL)
        .hit(EffectCue.SEAL)
        .benefit(EffectCue.HEAL)
        .effect(EffectCue.SEAL, AbilityDesigns.ROYAL_DECREE)
        .effect(EffectCue.HEAL, AbilityDesigns.ROYAL_GRACE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        give(context.player(), Material.BOOK, 1);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 8, true);
        targets.add(player);
        if (!useNormal(context, player)) {
            return;
        }
        for (Player target : targets) {
            effect(context, target, PotionEffectType.REGENERATION, 6, 0);
            effect(context, target, "HASTE", "FAST_DIGGING", 8, 1);
            target.setLevel(target.getLevel() + 1);
        }
        player.sendMessage(ChatColor.AQUA + "Kebijaksanaan Jiphyeonjeon menyebar ke sekutu.");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 28, false);
        if (target == null) {
            return;
        }
        if (!useAdvanced(context, player)) {
            return;
        }
        if (context.plugin().abilities().session(target) != null) {
            if (context.plugin().abilities().suppressAbility(target, 10))
                feedback.cue(context, target, EffectCue.SEAL);
        }
        effect(context, target, PotionEffectType.BLINDNESS, 8, 0);
        effect(context, target, PotionEffectType.WEAKNESS, 12, 0);
        effect(context, target, "SLOWNESS", "SLOW", 12, 2);
        target.sendMessage(ChatColor.DARK_PURPLE + "Titah Hunminjeongeum menyegel kemampuan.");
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker && holding(context.player(), Material.BOOK)) {
            event.setDamage(event.getDamage() * 1.35D);
            confirmedDamageImpact(context, event, opponent, kr.newgodwar.ability.feedback.EffectCue.HIT);
        }
    }
}
