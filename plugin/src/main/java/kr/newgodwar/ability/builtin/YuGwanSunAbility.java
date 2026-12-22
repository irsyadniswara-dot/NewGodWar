package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@AbilityInfo(
    id = "yugwansun",
    name = "Yu Gwan-sun",
    description = "Teriakan Manse membangkitkan semangat sekutu dan mengguncang musuh.",
    normalSkill = "Blaze Rod klik kiri: memberi dirimu dan sekutu radius 12 blok Speed II 12 detik, Strength 10 detik, dan Resistance 9 detik, serta memberi musuh radius 12 blok Weakness dan Slowness II selama 10 detik.",
    normalStoneCost = 44,
    normalCooldownSeconds = 190,
    advancedSkill = "Blaze Rod klik kanan: memberi dirimu dan sekutu radius 14 blok Absorption II, Regeneration II, dan Resistance, serta memberi semua musuh hidup yang sedang online Blindness, Nausea, Weakness, dan api 6 detik. Musuh tidak dibatasi jarak atau world.",
    advancedStoneCost = 64,
    advancedCooldownSeconds = 280,
    passiveSkill = "Jika terkena damage hingga HP 8 (4 hati) atau kurang, kamu mendapat Absorption II, Resistance II, dan Regeneration II. Setelah aktif, tidak akan aktif lagi selama 90 detik.",
    grade = AbilityGrade.S
)
final class YuGwanSunAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.GUARD)
        .normal(EffectCue.GUARD)
        .advanced(EffectCue.GUARD)
        .hit(EffectCue.FIRE)
        .benefit(EffectCue.GUARD)
        .effect(EffectCue.GUARD, AbilityDesigns.RESOLVE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private long lastIndependenceGuard;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> allies = nearbyPlayers(context, player, 12, true);
        List<Player> enemies = nearbyPlayers(context, player, 12, false);
        allies.add(player);
        if (!useNormal(context, player)) {
            return;
        }
        for (Player ally : allies) {
            effect(context, ally, PotionEffectType.SPEED, 12, 1);
            effect(context, ally, "STRENGTH", "INCREASE_DAMAGE", 10, 0);
            effect(context, ally, "RESISTANCE", "DAMAGE_RESISTANCE", 9, 0);
        }
        for (Player enemy : enemies) {
            effect(context, enemy, PotionEffectType.WEAKNESS, 10, 0);
            effect(context, enemy, "SLOWNESS", "SLOW", 10, 1);
        }
        player.sendMessage(ChatColor.AQUA + "Teriakan Manse menggema di medan perang.");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> allies = nearbyPlayers(context, player, 14, true);
        List<Player> enemies = enemyPlayers(context, player);
        if (enemies.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        allies.add(player);
        if (!useAdvanced(context, player)) {
            return;
        }
        for (Player ally : allies) {
            effect(context, ally, "ABSORPTION", "ABSORPTION", 12, 1);
            effect(context, ally, PotionEffectType.REGENERATION, 10, 1);
            effect(context, ally, "RESISTANCE", "DAMAGE_RESISTANCE", 10, 0);
        }
        for (Player enemy : enemies) {
            ignite(context, enemy, 120);
            effect(context, enemy, PotionEffectType.BLINDNESS, 8, 0);
            effect(context, enemy, PotionEffectType.CONFUSION, 9, 0);
            effect(context, enemy, PotionEffectType.WEAKNESS, 9, 0);
        }
        player.sendMessage(ChatColor.GOLD + "Obor kemerdekaan mengguncang markas musuh.");
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        long now = System.currentTimeMillis();
        Player player = context.player();
        double remaining = player.getHealth() - event.getFinalDamage();
        // Effects applied during a lethal hit cannot prevent that death.
        if (now < lastIndependenceGuard || event.isCancelled() || remaining <= 0.0D || remaining > 8.0D) {
            return;
        }
        lastIndependenceGuard = now + context.plugin().abilities().scaleCooldownMillis(90 * 1000L);
        effect(context, player, "ABSORPTION", "ABSORPTION", 12, 1);
        effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 8, 1);
        effect(context, player, PotionEffectType.REGENERATION, 8, 1);
        player.sendMessage(ChatColor.AQUA + "Tekad yang tak pernah padam membuatmu bertahan di saat genting.");
    }
}
