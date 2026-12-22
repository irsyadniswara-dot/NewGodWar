package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@AbilityInfo(
    id = "hermione", name = "Hermione",
    description = "Mengangkat musuh dengan mantra yang presisi, memperbaiki perlengkapan, dan melindungi sekutu dengan perisai.",
    normalSkill = "Ketik di chat Wingardium Leviosa (angkat musuh 16 blok selama 2 detik), Reparo (perbaiki 40 durability perlengkapan di tangan utama dan armor yang dipakai untuk dirimu dan sekutu 6 blok), atau Finite (hapus Poison, Wither, Slowness, Blindness dalam jangkauan yang sama).",
    normalStoneCost = 10, normalCooldownSeconds = 22,
    advancedSkill = "Ketik Protego di chat. Membuat lingkaran sihir pelindung radius 5 blok di posisimu selama 6 detik dan memperbarui Resistance II untuk sekutu di dalamnya.",
    advancedStoneCost = 26, advancedCooldownSeconds = 90,
    passiveSkill = "Kamu mendapat buku mantra dukungan. Mantra biasa berbagi satu cooldown.",
    grade = AbilityGrade.A
)
final class HermioneAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean shieldActive;

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.setTitle("Mantra Dukungan Hermione");
        meta.setAuthor("Hermione");
        meta.addPage("Umum: Batu 10 / cooldown 22 dtk bersama\nWingardium Leviosa\nWingardium Leviosa\nAngkat musuh 16 blok, 2 dtk\n\nReparo\nPerbaiki 40 perlengkapan\ntangan utama dan armor\nuntukmu dan sekutu 6 blok");
        meta.addPage("Finite\nHapus Poison, Wither,\nSlowness, Blindness\nuntukmu dan sekutu 6 blok\n\nProtego\nBatu 26 / 90 dtk\nLingkaran 5 blok, 6 dtk\nSekutu di dalam: Resistance II");
        book.setItemMeta(meta);
        give(context.player(), book);
    }

    @Override
    public void onChatMessage(AbilityPlayerContext context, String message) {
        if (message == null || !active(context)) return;
        String spell = ChatColor.stripColor(message).trim().replaceFirst("^/", "")
            .replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        Player player = context.player();
        if (("\uc719\uac00\ub974\ub514\uc6c0\ub808\ube44\uc624\uc0ac".equals(spell) || "wingardiumleviosa".equals(spell)) || "wingardiumleviosa".equals(spell)) {
            Player target = targetPlayerInSight(context, player, 16, false);
            if (target == null || !useNormal(context, player)) return;
            if (!appliedEffect(context, target, "LEVITATION", "LEVITATION", 2, 0)) return;
            if (!feedback.followObject("levitate:" + target.getUniqueId(), context, AbilityDesigns.LEVITATE, () -> {
                    if (!target.isOnline() || target.isDead()) return null;
                    Location at = target.getLocation(); at.setYaw(0); at.setPitch(0); return at;
                }, () -> feedback.targetViewers(context, target, target.getLocation()), 40, 1))
                feedback.spiral(context, target.getLocation(), 0.8D);
            feedback.affected(context, target, "Mantra Angkat · 2 detik", true);
        } else if (("\ub808\ud30c\ub85c".equals(spell) || "reparo".equals(spell)) || "reparo".equals(spell)) {
            List<Player> recipients = allies(context, player.getLocation(), 6);
            recipients.removeIf(ally -> !hasDamagedGear(ally));
            if (recipients.isEmpty()) {
                sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Tidak ada perlengkapan tangan utama atau armor yang bisa diperbaiki di sekitar.");
                return;
            }
            if (!useNormal(context, player)) return;
            for (Player ally : recipients) {
                repairGear(ally);
                feedback.cue(context, ally, kr.newgodwar.ability.feedback.EffectCue.FORGE);
                feedback.affected(context, ally, "Reparo · Perbaiki 40 durability perlengkapan", false);
            }
        } else if (("\ud53c\ub2c8\ud14c".equals(spell) || "finite".equals(spell)) || "finite".equals(spell)) {
            if (!useNormal(context, player)) return;
            for (Player ally : allies(context, player.getLocation(), 6)) {
                boolean changed = ally.hasPotionEffect(PotionEffectType.POISON) || ally.hasPotionEffect(PotionEffectType.WITHER)
                    || ally.hasPotionEffect(PotionEffectType.BLINDNESS) || ally.hasPotionEffect(effectType("SLOWNESS", "SLOW"));
                ally.removePotionEffect(PotionEffectType.POISON);
                ally.removePotionEffect(PotionEffectType.WITHER);
                ally.removePotionEffect(PotionEffectType.BLINDNESS);
                removeEffect(ally, "SLOWNESS", "SLOW");
                if (changed) {
                    feedback.cue(context, ally, kr.newgodwar.ability.feedback.EffectCue.CLEANSE);
                    feedback.notice(context, ally, "Finite · Hapus status buruk", false);
                }
            }
        } else if (("\ud504\ub85c\ud14c\uace0".equals(spell) || "protego".equals(spell)) || "protego".equals(spell)) {
            if (shieldActive) {
                sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Lingkaran sihir pelindung sudah aktif.");
                return;
            }
            if (!useAdvanced(context, player)) return;
            shieldActive = true;
            final Location center = player.getLocation();
            for (int i = 0; i < 6; i++) {
                scheduleLater(context, () -> {
                    if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
                    shield(context, center, 5);
                    for (Player ally : allies(context, center, 5)) {
                        effectTicks(ally, "RESISTANCE", "DAMAGE_RESISTANCE", 20, 1);
                    }
                }, i * 20L);
            }
            scheduleLater(context, () -> shieldActive = false, 120L);
        }
    }

    @Override
    protected void clearTransientState() { shieldActive = false; }

    private boolean damaged(ItemStack item) {
        return item != null && item.getType().getMaxDurability() > 0 && item.getDurability() > 0;
    }

    private boolean hasDamagedGear(Player player) {
        if (damaged(player.getItemInHand())) return true;
        for (ItemStack armor : player.getInventory().getArmorContents()) if (damaged(armor)) return true;
        return false;
    }

    private ItemStack repaired(ItemStack item) {
        ItemStack result = item.clone();
        result.setDurability((short) Math.max(0, result.getDurability() - 40));
        return result;
    }

    private void repairGear(Player player) {
        if (damaged(player.getItemInHand())) player.setItemInHand(repaired(player.getItemInHand()));
        ItemStack[] armor = player.getInventory().getArmorContents();
        boolean changed = false;
        for (int i = 0; i < armor.length; i++) {
            if (damaged(armor[i])) { armor[i] = repaired(armor[i]); changed = true; }
        }
        if (changed) player.getInventory().setArmorContents(armor);
    }

    private List<Player> allies(AbilityPlayerContext context, Location center, double radius) {
        List<Player> result = new ArrayList<Player>();
        for (Player ally : alliedPlayers(context, context.player(), true)) {
            if (!ally.isDead() && center.getWorld().equals(ally.getWorld())
                && ally.getLocation().distanceSquared(center) <= radius * radius) result.add(ally);
        }
        return result;
    }

    private void shield(AbilityPlayerContext context, Location center, double radius) {
        if (center == null || center.getWorld() == null) return;
        Location anchor = center.clone(); anchor.setYaw(0); anchor.setPitch(0);
        if (feedback.object(context, "protego", AbilityDesigns.PROTEGO, anchor, 24, radius)) return;
        if (!feedback.enabled(context, "particles")) return;
        List<Player> audience = feedback.effectViewers(context, center);
        double size = Math.max(0.5D, Math.min(5, radius));
        for (int layer = 0; layer < 3; layer++) {
            double elevation = layer * Math.PI / 6.0D;
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8.0D;
                feedback.particle(context, center.clone().add(Math.cos(angle) * Math.cos(elevation) * size,
                    0.2D + Math.sin(elevation) * size, Math.sin(angle) * Math.cos(elevation) * size),
                    AbilityTheme.GUARD.particle(), audience, 1, 0);
            }
        }
    }
}
