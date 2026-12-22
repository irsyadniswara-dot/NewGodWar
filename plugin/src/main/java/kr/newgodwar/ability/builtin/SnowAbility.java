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
    id = "snow",
    name = "Psycho Snow",
    description = "Melukai musuh dengan Snowball sambil menumbuhkan indeks serangan.",
    normalSkill = "Klik kiri Blaze Rod: membuat 1 Snowball.",
    normalStoneCost = 2,
    normalCooldownSeconds = 3,
    advancedSkill = "Klik kanan Blaze Rod: memeriksa indeks serangan saat ini.",
    advancedStoneCost = 0,
    passiveSkill = "Saat menerima kemampuan, kamu mendapat 8 Snowball. Indeks serangan dimulai dari 1 dan naik 1 setiap kali Snowball mengurangi HP musuh 4 kali, hingga maksimal 5. Hit pertumbuhan dihitung sekali per detik dan pertumbuhan tetap ada meski kamu mati. Damage api yang diterima menjadi 2 kali lipat.",
    grade = AbilityGrade.A
)
final class SnowAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FROST)
        .normal(EffectCue.ITEM)
        .hit(EffectCue.FROST)
        .effect(EffectCue.ITEM, AbilityDesigns.SNOWFLAKE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private int snowAttack = 1;
    private int growthHits;
    private long nextGrowthAt;

    @Override
    public void saveSession(org.bukkit.configuration.ConfigurationSection data) {
        super.saveSession(data);
        data.set("snow-attack", snowAttack);
        data.set("snow-growth-hits", growthHits);
    }

    @Override
    public void loadSession(org.bukkit.configuration.ConfigurationSection data) {
        super.loadSession(data);
        snowAttack = Math.max(1, Math.min(5, data.getInt("snow-attack", 1)));
        growthHits = snowAttack == 5 ? 0 : Math.max(0, Math.min(3, data.getInt("snow-growth-hits", 0)));
        nextGrowthAt = 0;
    }

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        give(context.player(), material("SNOWBALL", "SNOW_BALL"), 8);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            give(player, material("SNOWBALL", "SNOW_BALL"), 1);
        }
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        player.sendMessage("Indeks serangan: " + snowAttack);
        if (snowAttack < 5) player.sendMessage("Hit pertumbuhan: " + growthHits + "/4");
    }

    @Override
    public void onProjectileHit(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player victim) {
        if (event.isCancelled()) return;
        Projectile projectile = (Projectile) event.getDamager();
        if (projectile.getType().name().contains("SNOW")) {
            event.setCancelled(true);
            double before = victim.getHealth();
            damage(context, victim, snowAttack, context.player());
            long now = System.currentTimeMillis();
            if (victim.getHealth() < before && snowAttack < 5 && now >= nextGrowthAt) {
                nextGrowthAt = now + 1000L;
                growthHits++;
                if (growthHits == 4) {
                    growthHits = 0;
                    snowAttack++;
                    context.player().sendMessage("Indeks serangan naik menjadi " + snowAttack + ". (Maksimal 5)");
                }
                feedback.progress(context, "Serangan Snowball " + snowAttack + (snowAttack < 5 ? " · Pertumbuhan " + growthHits + "/4" : " · Pertumbuhan maksimal"));
            }
        }
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (fire(event.getCause())) {
            event.setDamage(event.getDamage() * 2.0D);
        }
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = new java.util.ArrayList<String>(super.activeTimerLines());
        lines.add(ChatColor.AQUA + "Serangan Snowball " + snowAttack + (snowAttack < 5 ? " · Pertumbuhan " + growthHits + "/4" : " · Pertumbuhan maksimal"));
        return lines;
    }
}
