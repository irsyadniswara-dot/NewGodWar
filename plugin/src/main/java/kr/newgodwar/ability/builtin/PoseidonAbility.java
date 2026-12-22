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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@AbilityInfo(
    id = "poseidon",
    name = "Poseidon",
    description = "Menciptakan air untuk mengubah medan perang, dan kekuatan tempurmu meningkat pesat di dekat air.",
    normalSkill = "Klik kiri Blaze Rod: membuat air asli 3x3 selama 8 detik di tempat yang kamu tatap dalam jarak 10 blok, lalu kamu mendapat Speed II 8 detik dan Regeneration 7 detik. Air memengaruhi sekutu dan musuh.",
    normalStoneCost = 12,
    normalCooldownSeconds = 45,
    advancedSkill = "Klik kanan Blaze Rod: memberi musuh dalam radius 12 blok damage 4, mendorong mereka, serta memberi Slowness III dan Weakness selama 10 detik dan Nausea 8 detik. Air muncul di sekitarmu selama 6 detik.",
    advancedStoneCost = 28,
    advancedCooldownSeconds = 115,
    passiveSkill = "Tidak tenggelam. Saat menyentuh air kamu mendapat Speed II, Regeneration, dan Resistance, dan damage api berkurang setengah. Jika kamu atau musuh menyentuh air, damage serangan naik 25% dan ada peluang 25% memberi Slowness.",
    grade = AbilityGrade.S
)
final class PoseidonAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.WATER)
        .advanced(EffectCue.WATER)
        .hit(EffectCue.WATER)
        .dedicated()
        .effect(EffectCue.WATER, AbilityDesigns.TRIDENT)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private static final int SEA_RADIUS = 1;
    private static final int SEA_DURATION_SECONDS = 8;
    private static final int TIDAL_RANGE = 12;
    private static final double TIDAL_DAMAGE = 4.0D;

    @Override
    public void onAssign(AbilityPlayerContext context) {
        effect(context, context.player(), PotionEffectType.WATER_BREATHING, 24 * 60 * 60, 0);
    }

    @Override
    public void onRemove(AbilityPlayerContext context) {
        context.player().removePotionEffect(PotionEffectType.WATER_BREATHING);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        Block base = targetBlock(player, 10);
        Location center = base.getLocation().add(0, 1, 0);
        if (!canPlaceWater(center.getBlock())) {
            player.sendMessage(ChatColor.RED + "Tidak ada ruang untuk membuat air.");
            return;
        }
        if (useNormal(context, player)) {
            createTemporarySea(context, center, SEA_RADIUS, SEA_DURATION_SECONDS, "Laut menghilang", "Laut menghilang");
            effect(context, player, PotionEffectType.SPEED, 8, 1);
            effect(context, player, PotionEffectType.REGENERATION, 7, 0);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        List<Player> targets = nearbyPlayers(context, player, TIDAL_RANGE, false);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
            return;
        }
        if (useAdvanced(context, player)) {
            createTemporarySea(context, player.getLocation(), 2, 6, "Ombak menghilang", "Ombak menghilang");
            push(context, player, targets, 2.6D, 6L);
            for (Player target : targets) {
                damage(context, target, TIDAL_DAMAGE, player);
                createTemporarySea(context, target.getLocation(), 1, 6, "Ombak menghilang", "Ombak menghilang");
                effect(context, target, "SLOWNESS", "SLOW", 10, 2);
                effect(context, target, PotionEffectType.WEAKNESS, 10, 0);
                effect(context, target, PotionEffectType.CONFUSION, 8, 0);
            }
        }
    }

    @Override
    public void onTick(AbilityPlayerContext context) {
        Player player = context.player();
        effect(context, player, PotionEffectType.WATER_BREATHING, 6, 0);
        if (touchingWater(player)) {
            effect(context, player, PotionEffectType.SPEED, 6, 1);
            effect(context, player, PotionEffectType.REGENERATION, 6, 0);
            effect(context, player, "RESISTANCE", "DAMAGE_RESISTANCE", 6, 0);
        }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (attacker && (touchingWater(context.player()) || touchingWater(opponent))) {
            event.setDamage(event.getDamage() * 1.25D);
            if (oneIn(4)) {
                effect(context, opponent, "SLOWNESS", "SLOW", 6, 0);
            }
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.DROWNING) {
            event.setCancelled(true);
        } else if (fire(event.getCause()) && touchingWater(context.player())) {
            event.setDamage(event.getDamage() * 0.5D);
        }
    }

    @Override
    public void onRespawn(AbilityPlayerContext context, PlayerRespawnEvent event) {
        respawnEffect(context, PotionEffectType.WATER_BREATHING, 24 * 60 * 60, 0);
    }

    private void createTemporarySea(final AbilityPlayerContext context, Location center, int radius, int seconds, String timerName, String triggerText) {
        final Map<Location, Material> oldBlocks = new LinkedHashMap<Location, Material>();
        int bx = center.getBlockX();
        int by = center.getBlockY();
        int bz = center.getBlockZ();
        for (int x = bx - radius; x <= bx + radius; x++) {
            for (int z = bz - radius; z <= bz + radius; z++) {
                Block block = new Location(center.getWorld(), x, by, z).getBlock();
                if (canPlaceWater(block)) {
                    oldBlocks.put(block.getLocation(), block.getType());
                    block.setType(Material.WATER);
                }
            }
        }
        laterCleanup(context, seconds, timerName, triggerText, () -> {
            for (Map.Entry<Location, Material> entry : oldBlocks.entrySet()) {
                Block block = entry.getKey().getBlock();
                if (isWater(block.getType())) {
                    block.setType(entry.getValue());
                }
            }
        });
    }

    private boolean touchingWater(Player player) {
        return isWater(player.getLocation().getBlock().getType())
            || isWater(player.getEyeLocation().getBlock().getType())
            || isWater(player.getLocation().clone().add(0.0D, -0.1D, 0.0D).getBlock().getType());
    }

    private boolean canPlaceWater(Block block) {
        return block.getType() == Material.AIR || isWater(block.getType());
    }

    private boolean isWater(Material material) {
        return material == Material.WATER || material == Material.STATIONARY_WATER;
    }
}
