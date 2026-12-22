package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.List;

@AbilityInfo(
    id = "demeter", name = "Demeter",
    description = "Membagikan gandum dan roti, lalu memberi makan dan memulihkan sekutu dengan musim panen.",
    normalSkill = "Klik kiri Blaze Rod: Membuat 10 Bread yang bisa dibagikan.",
    normalStoneCost = 12, normalCooldownSeconds = 25,
    advancedSkill = "Klik kanan Blaze Rod: Membuat area panen radius 5 blok di bawah kakimu selama 6 detik. Setiap 2 detik, memulihkan 2 HP dan 4 lapar sekutu di dalam area.",
    advancedStoneCost = 22, advancedCooldownSeconds = 70,
    passiveSkill = "Lapar selalu terjaga di 20. Area panen tumbuh selama 2 detik pertama lalu dipanen tiga kali, tanpa mengubah medan sebenarnya.",
    grade = AbilityGrade.A
)
final class DemeterAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.NATURE)
        .normal(EffectCue.ITEM)
        .dedicated()
        .effect(EffectCue.ITEM, AbilityDesigns.WHEAT)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean harvesting;

    @Override
    public void onAssign(AbilityPlayerContext context) { context.player().setFoodLevel(20); }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            give(player, Material.BREAD, 10);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (harvesting || !useAdvanced(context, player)) return;
        harvesting = true;
        Location center = player.getLocation();
        harvest(context, center, 0);
        for (int i = 1; i <= 3; i++) {
            final int stage = i;
            scheduleLater(context, () -> {
                if (stage == 3) harvesting = false;
                if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
                harvest(context, center, stage);
                for (Player target : alliesInRange(context, center, 5)) {
                    restoreHealth(context, target, 2);
                    target.setFoodLevel(Math.min(20, target.getFoodLevel() + 4));
                    feedback.affected(context, target, "Panen Melimpah · HP dan lapar pulih", false);
                }
            }, i * 40L);
        }
    }

    @Override
    public void onFoodLevelChange(AbilityPlayerContext context, FoodLevelChangeEvent event) {
        event.setCancelled(true); context.player().setFoodLevel(20);
    }

    @Override
    public void onRespawn(AbilityPlayerContext context, PlayerRespawnEvent event) { respawnFoodLevel(context, 20); }

    @Override
    protected void clearTransientState() { harvesting = false; }

    private void harvest(AbilityPlayerContext context, Location center, int stage) {
        if (center == null || center.getWorld() == null) return;
        List<Player> audience = feedback.effectViewers(context, center);
        Location anchor = center.clone(); anchor.setYaw(0); anchor.setPitch(0);
        // The pack scene marks the real 5-block healing radius and ripens across all three stages.
        if (feedback.object(context, "harvest", AbilityDesigns.HARVEST, anchor, 40, stage)) {
            feedback.sound(context, center, audience, AbilityTheme.NATURE.sound(), 0.4F, 0.8F + stage * 0.2F);
            return;
        }
        double height = 0.2D + Math.min(3, Math.max(0, stage)) * 0.3D;
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            Location stalk = center.clone().add(Math.cos(angle) * 3, 0.2D, Math.sin(angle) * 3);
            feedback.segment(context, stalk, stalk.clone().add(0, height, 0), AbilityTheme.NATURE, audience);
            feedback.particle(context, stalk.clone().add(0, height, 0), AbilityTheme.SWARM.particle(), audience, 3, 0.1D);
        }
        feedback.sound(context, center, audience, AbilityTheme.NATURE.sound(), 0.4F, 0.8F + stage * 0.2F);
    }
}
