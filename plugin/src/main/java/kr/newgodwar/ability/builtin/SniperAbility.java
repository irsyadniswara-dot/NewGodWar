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
    id = "sniper",
    name = "Sniper",
    description = "Sneak untuk membidik, lalu menembakkan panah berikutnya dengan kecepatan super tinggi.",
    normalSkill = "Klik kiri sambil memegang busur dan sneak: mode sniper siap setelah 4 detik. Jangan memegang Cobblestone.",
    normalStoneCost = 0,
    advancedSkill = "Setelah siap, klik kanan busur untuk menembak: panah berikutnya melesat sangat cepat. Saat itu Cobblestone dan cooldown terpakai.",
    advancedStoneCost = 6,
    advancedCooldownSeconds = 18,
    passiveSkill = "Saat menerima kemampuan, kamu mendapat busur dan 10 panah, dan 2 panah setiap respawn.",
    grade = AbilityGrade.A
)
final class SniperAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HUNT)
        .hit(EffectCue.HIT)
        .advanced(EffectCue.ARCANE)
        .passive(EffectCue.ITEM)
        .effect(EffectCue.ARCANE, AbilityDesigns.BULLET)
        .effect(EffectCue.ITEM, AbilityDesigns.SCOPE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean ready;
    private boolean preparing;
    private final java.util.Map<java.util.UUID,Long> empoweredArrows = new java.util.LinkedHashMap<java.util.UUID,Long>();

    @Override
    public void cancelScheduledTasks() {
        super.cancelScheduledTasks();
        ready = false;
        preparing = false;
        empoweredArrows.clear();
    }

    @Override
    public void onDeath(AbilityPlayerContext context, PlayerDeathEvent event) {
        if (event.getEntity().equals(context.player())) cancelScheduledTasks();
    }

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        give(context.player(), Material.BOW, 1);
        give(context.player(), Material.ARROW, 10);
    }

    @Override
    public void onRespawn(AbilityPlayerContext context, PlayerRespawnEvent event) {
        give(context.player(), Material.ARROW, 2);
    }

    @Override
    public void onInteract(final AbilityPlayerContext context, PlayerInteractEvent event) {
        final Player player = context.player();
        if (isLeft(event.getAction()) && holding(player, Material.BOW) && player.isSneaking() && !ready && !preparing) {
            preparing = true;
            feedback.activated(context, player, false);
            player.sendMessage("Menyiapkan mode sniping.");
            later(context, 4, "Persiapan sniper", "Mode sniper aktif", () -> {
                if (preparing) {
                    preparing = false;
                    ready = true;
                    feedback.passive(context, "Siap menembak");
                    player.sendMessage("Mode sniping telah aktif.");
                }
            });
        }
    }

    @Override
    public void onProjectileLaunch(AbilityPlayerContext context, ProjectileLaunchEvent event) {
        if (event.isCancelled()) return;
        super.onProjectileLaunch(context, event);
        if (ready && event.getEntity() instanceof Arrow && useAdvanced(context, context.player(), 0)) {
            ready = false;
            event.getEntity().setVelocity(context.player().getEyeLocation().getDirection().multiply(20));
            long now=System.currentTimeMillis();
            empoweredArrows.values().removeIf(expires -> expires <= now);
            if(empoweredArrows.size()>=64) empoweredArrows.remove(empoweredArrows.keySet().iterator().next());
            empoweredArrows.put(event.getEntity().getUniqueId(),now+30000L);
        }
    }

    @Override
    public void onProjectileHit(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player victim) {
        if (!(event.getDamager() instanceof Arrow)) return;
        Long expires=empoweredArrows.remove(event.getDamager().getUniqueId());
        if(expires==null || expires<=System.currentTimeMillis() || event.isCancelled()) return;
        confirmedDamageImpact(context,event,victim);
    }
}
