package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@AbilityInfo(
    id = "artemis", name = "Artemis",
    description = "Menumpuk tanda dengan busur, dan panah ketiga memberi damage besar.",
    normalSkill = "Blaze Rod klik kiri: membuat 6 Arrow dan memberimu Speed 5 detik.",
    normalStoneCost = 8, normalCooldownSeconds = 25,
    advancedSkill = "Blaze Rod klik kanan: memberi 2 tanda pada musuh dalam 30 blok yang kamu lihat. Jika terkena panah dalam 8 detik, perburuan selesai.",
    advancedStoneCost = 20, advancedCooldownSeconds = 65,
    passiveSkill = "Saat mendapat kemampuan ini kamu menerima Busur Berburu Perak dan 12 Arrow. Jika 3 panah mengenai musuh yang sama dalam 8 detik, ia terkena tambahan damage 4 dan Slowness 3 detik. Jika mengenai musuh lain, tandanya berpindah.",
    grade = AbilityGrade.A
)
final class ArtemisAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.HUNT)
        .normal(EffectCue.ITEM)
        .dedicated()
        .trail(AbilityTheme.LIGHTNING)
        .effect(EffectCue.ITEM, AbilityDesigns.MOON_BOW)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private UUID prey;
    private int marks;
    private long expiresAt;
    private int markTask = -1;

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        ItemStack bow = new ItemStack(Material.BOW);
        ItemMeta meta = bow.getItemMeta();
        meta.setDisplayName(ChatColor.WHITE + "Busur Berburu Perak");
        meta.setLore(Arrays.asList(ChatColor.GRAY + "Perburuan Cahaya Bulan Artemis", ChatColor.GRAY + "Kenai musuh yang sama dengan panah ketiga untuk menyelesaikan perburuan."));
        bow.setItemMeta(meta);
        give(context.player(), bow);
        give(context.player(), Material.ARROW, 12);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (!useNormal(context, player)) return;
        give(player, Material.ARROW, 6);
        effect(context, player, "SPEED", "SPEED", 5, 0);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Player target = targetPlayerInSight(context, player, 30, false);
        if (target == null || !useAdvanced(context, player)) return;
        mark(context, target, 2);
        feedback.affected(context, target, "Tanda Buruan 2/3 · Hindari panahnya!", true, true);
    }

    @Override
    public void onProjectileHit(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player victim) {
        if (!(event.getDamager() instanceof Arrow) || event.isCancelled() || event.getDamage() <= 0
            || !validEnemy(context, victim, 64)) return;
        int next = victim.getUniqueId().equals(prey) && System.currentTimeMillis() < expiresAt ? marks + 1 : 1;
        if (next >= 3) {
            clearTransientState();
            event.setDamage(event.getDamage() + 4);
            effect(context, victim, "SLOWNESS", "SLOW", 3, 1);
            huntMark(context, victim, 3);
            feedback.affected(context, victim, "Perburuan Selesai · damage tambahan / Slowness 3 detik", true, true);
        } else {
            mark(context, victim, next);
            feedback.progress(context, "Tanda Buruan " + next + "/3");
        }
    }

    private void mark(AbilityPlayerContext context, Player target, int count) {
        cancelScheduledTask(markTask);
        prey = target.getUniqueId();
        marks = count;
        expiresAt = System.currentTimeMillis() + 8000L;
        huntMark(context, target, marks);
        final int[] remaining = {8};
        markTask = scheduleRepeating(context, () -> {
            if (--remaining[0] <= 0 || System.currentTimeMillis() >= expiresAt || !validEnemy(context, target, 64)) {
                clearTransientState();
                return;
            }
            huntMark(context, target, marks);
        }, 20L, 20L);
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        long remaining = expiresAt - System.currentTimeMillis();
        if (remaining > 0) lines.add(ChatColor.GREEN + "Tanda Buruan " + marks + "/3 · " + ((remaining + 999) / 1000) + " detik");
        return lines;
    }

    @Override
    public void onDeath(AbilityPlayerContext context, PlayerDeathEvent event) {
        super.onDeath(context, event);
        if (event.getEntity().getUniqueId().equals(prey)) clearTransientState();
    }

    @Override
    protected void clearTransientState() {
        cancelScheduledTask(markTask);
        markTask = -1;
        prey = null; marks = 0; expiresAt = 0;
    }

    /** Silver crescent and one star per mark, attached to the hunted player's position. */
    private void huntMark(AbilityPlayerContext context, Player target, int marks) {
        if (target == null || !target.isOnline()) return;
        if (feedback.followObject("hunt:" + target.getUniqueId(), context, AbilityDesigns.HUNT_MARK, () -> {
                if (!target.isOnline() || target.isDead()) return null;
                Location at = target.getLocation(); at.setYaw(0); at.setPitch(0); return at;
            }, () -> feedback.targetViewers(context, target, target.getLocation()), 24, marks)) return;
        if (!feedback.enabled(context, "particles")) return;
        Location center = target.getLocation().add(0, 2.3D, 0);
        List<Player> audience = feedback.targetViewers(context, target, center);
        for (int i = 0; i < 15; i++) {
            double angle = Math.PI * (0.25D + i * 1.5D / 14.0D);
            feedback.particle(context, center.clone().add(Math.cos(angle) * 0.4D, Math.sin(angle) * 0.4D, 0),
                AbilityTheme.LIGHTNING.particle(), audience, 1, 0);
        }
        for (int i = 0; i < Math.min(3, Math.max(0, marks)); i++) {
            feedback.particle(context, center.clone().add((i - 1) * 0.3D, 0.65D, 0), AbilityTheme.HUNT.particle(), audience, 2, 0);
        }
    }
}
