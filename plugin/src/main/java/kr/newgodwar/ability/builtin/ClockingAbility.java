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
    id = "clocking",
    name = "Cloaking",
    description = "Menjadi tak terlihat lalu mengincar kill instan lewat serangan pertama.",
    normalSkill = "Klik kiri Blaze Rod: Tak terlihat selama 9 detik. Serangan pertama dalam 7 detik pertama menjadi serangan mendadak.",
    normalStoneCost = 25,
    normalCooldownSeconds = 60,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Saat menyerang mendadak, invisibility hilang dan ada 20% kemungkinan memberi damage 100.",
    grade = AbilityGrade.A
)
final class ClockingAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .normal(EffectCue.STEALTH)
        .hit(EffectCue.SLASH)
        .privateCast()
        .effect(EffectCue.STEALTH, AbilityDesigns.CLOAK)
        .effect(EffectCue.SLASH, AbilityDesigns.DAGGER_STEP)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean invisible;

    @Override
    public void onRemove(AbilityPlayerContext context) {
        context.player().removePotionEffect(PotionEffectType.INVISIBILITY);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            invisible = true;
            effect(context, player, PotionEffectType.INVISIBILITY, 9, 0);
            laterCleanup(context, 7, "Cloaking berakhir", "Cloaking berakhir", () -> invisible = false);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker && invisible) {
            context.player().removePotionEffect(PotionEffectType.INVISIBILITY);
            invisible = false;
            confirmedAttack(context, event, opponent);
            if (oneIn(5)) {
                event.setDamage(100.0D);
            }
        }
    }
}
