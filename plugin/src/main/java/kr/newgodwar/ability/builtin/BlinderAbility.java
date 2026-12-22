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
    id = "blinder",
    name = "Blinder",
    description = "Membutakan musuh di sekitar atau penyerang.",
    normalSkill = "Klik kiri Blaze Rod: Memberi Blindness 10 detik pada musuh radius 5 blok.",
    normalStoneCost = 10,
    normalCooldownSeconds = 30,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Saat diserang, 10% kemungkinan memberi Blindness 7 detik pada penyerang.",
    grade = AbilityGrade.A
)
final class BlinderAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .hit(EffectCue.BLIND)
        .received(EffectCue.BLIND, AbilityDesigns.SHUT_EYE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, 5, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useNormal(context, player)) {
            for (Player target : targets) {
                effect(context, target, PotionEffectType.BLINDNESS, 10, 0);
            }
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker && oneIn(10)) {
            effect(context, opponent, PotionEffectType.BLINDNESS, 7, 0);
        }
    }
}
