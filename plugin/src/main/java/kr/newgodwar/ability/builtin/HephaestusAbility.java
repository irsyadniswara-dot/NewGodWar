package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

@AbilityInfo(
    id = "hephaestus", name = "Hephaestus",
    description = "Memperkuat senjata dengan panas, atau melindungi tubuh dengan sisa panasnya.",
    normalSkill = "Klik kiri Blaze Rod: Mendapat panas tungku selama 8 detik yang menambah damage 2 pada 3 serangan jarak dekat berikutnya dengan pedang dan kapak.",
    normalStoneCost = 10, normalCooldownSeconds = 30,
    advancedSkill = "Klik kanan Blaze Rod: Menghabiskan semua sisa panas untuk mendapat Absorption selama 6 detik. Setiap 1 panas memberi tambahan HP 4.",
    advancedStoneCost = 16, advancedCooldownSeconds = 60,
    passiveSkill = "Kebal damage api, tetapi damage tenggelam menjadi 2 kali lipat. Panas dipakai untuk memperkuat serangan atau menempa armor.",
    grade = AbilityGrade.A
)
final class HephaestusAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.CRAFT)
        .dedicated()
        .effect(EffectCue.FORGE, AbilityDesigns.ANVIL)
        .effect(EffectCue.CLEANSE, AbilityDesigns.QUENCH)
        .effect(EffectCue.FIRE, AbilityDesigns.EMBERS)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private int heat;
    private int heatTask = -1;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (heat > 0 || !useNormal(context, player)) return;
        heat = 3;
        forge(context, player.getLocation(), false);
        heatTask = scheduleLater(context, () -> { heat = 0; heatTask = -1; }, 160);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (heat == 0) {
            sendAbilityMessage(context, player, "failure", "Dapatkan panas dari tungku dulu.");
            return;
        }
        if (!useAdvanced(context, player)) return;
        int strength = heat;
        heat = 0;
        cancelScheduledTask(heatTask); heatTask = -1;
        effect(context, player, "ABSORPTION", "ABSORPTION", 6, strength - 1);
        forge(context, player.getLocation(), true);
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (heat == 0 || !directAttack(context, event, opponent, attacker) || context.player().getItemInHand() == null) return;
        String weapon = context.player().getItemInHand().getType().name();
        if (!isSword(context.player().getItemInHand().getType()) && !weapon.endsWith("_AXE")) return;
        heat--;
        event.setDamage(event.getDamage() + 2);
        confirmedAttack(context, event, opponent, kr.newgodwar.ability.feedback.EffectCue.FIRE);
        if (heat == 0) { cancelScheduledTask(heatTask); heatTask = -1; }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (fire(event.getCause())) {
            event.setCancelled(true);
            context.player().setFireTicks(0);
        } else if (event.getCause() == EntityDamageEvent.DamageCause.DROWNING && !event.isCancelled()) {
            event.setDamage(event.getDamage() * 2);
        }
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        if (heat > 0) lines.add("Panas Tungku · " + heat + "/3");
        return lines;
    }

    @Override
    protected void clearTransientState() { heat = 0; heatTask = -1; }

    private void forge(AbilityPlayerContext context, Location center, boolean quenched) {
        if (center == null || center.getWorld() == null) return;
        List<Player> audience = feedback.effectViewers(context, center);
        if (quenched) {
            feedback.drawCue(context, center, EffectCue.CLEANSE, audience);
            double yaw = Math.toRadians(center.getYaw());
            Location hand = center.clone().add(-0.38D * Math.cos(yaw) - 0.4D * Math.sin(yaw), 1.1D,
                -0.38D * Math.sin(yaw) + 0.4D * Math.cos(yaw));
            feedback.particle(context, hand, AbilityTheme.WIND.particle(), audience, 4, 0.1D);
            feedback.sound(context, hand, audience, AbilityTheme.sound("BLOCK_FIRE_EXTINGUISH"), 0.3F, 1.5F);
        } else feedback.drawCue(context, center, EffectCue.FORGE, audience);
    }
}
