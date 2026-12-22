package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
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
    id = "megumin",
    name = "Megumin",
    description = "Menggunakan sihir ledakan dahsyat, dan mengisi mana untuk menyiapkan ledakan berikutnya.",
    normalSkill = "Klik kiri Blaze Rod: Memicu ledakan berkekuatan 5 dalam 3 detik di posisi yang kamu lihat dalam 25 blok, lalu kamu mati. Garis peringatan luar adalah jarak damage maksimum 10 blok, dan damage sebenarnya bergantung pada jarak dan penghalang.",
    normalStoneCost = 32,
    normalCooldownSeconds = 90,
    advancedSkill = "Klik kanan Blaze Rod: Mengisi mana untuk memangkas sisa cooldown sihir ledakan sebanyak 30 detik. Di URF, pengali cooldown juga berlaku pada jumlah pemangkasan. Tidak terpakai jika ledakan sedang disiapkan atau sudah bisa dipakai.",
    advancedStoneCost = 12,
    advancedCooldownSeconds = 20,
    passiveSkill = "Cooldown sihir ledakan tetap berjalan walau kamu mati, dan pengisian serta pemakaian ulang bisa diulang.",
    grade = AbilityGrade.C
)
final class MeguminAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean charging;

    @Override
    public void loadSession(org.bukkit.configuration.ConfigurationSection data) {
        // Old saves marked explosion as spent forever. Retain all other session data.
        org.bukkit.configuration.MemoryConfiguration migrated = new org.bukkit.configuration.MemoryConfiguration();
        for (java.util.Map.Entry<String, Object> entry : data.getValues(true).entrySet())
            if (!(entry.getValue() instanceof org.bukkit.configuration.ConfigurationSection))
                migrated.set(entry.getKey(), entry.getValue());
        java.util.List<Integer> consumed = new java.util.ArrayList<Integer>(data.getIntegerList("consumed-skills"));
        if (consumed.remove(Integer.valueOf(1))) migrated.set("cooldowns.1", 90000L);
        migrated.set("consumed-skills", consumed);
        super.loadSession(migrated);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, final Player player, PlayerInteractEvent event) {
        if (charging || !useNormal(context, player)) {
            return;
        }
        charging = true;
        final Location location = targetLocation(player, 25);
        charge(context, location, 2.0D);
        scheduleLater(context, () -> charge(context, location, 3.0D), 20L);
        scheduleLater(context, () -> charge(context, location, 4.0D), 40L);
        player.sendMessage(ChatColor.RED + "Explosion!");
        later(context, 3, "meledak", "Sihir Ledakan Aktif", () -> {
            charging = false;
            if (!active(context) || !player.getWorld().equals(location.getWorld())) return;
            createExplosion(context, player, location, 5.0F, false, true);
            player.setHealth(0.0D);
        });
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        long remaining = cooldownRemainingMillis(1);
        if (charging || remaining == 0) {
            sendAbilityMessage(context, player, "failure", charging ? "Tidak bisa mengisi saat ledakan sedang disiapkan." : "Sihir ledakan sudah siap.");
            return;
        }
        if (useAdvanced(context, player)) {
            long reduction = context.plugin().abilities().scaleCooldownMillis(30000L);
            setRawCooldown(context, 1, Math.max(0L, remaining - reduction));
            feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.CHARGE);
            feedback.progress(context, "Isi Mana · Ledakan dalam " + ((cooldownRemainingMillis(1) + 999) / 1000) + " detik");
        }
    }

    @Override
    protected void clearTransientState() { charging = false; }
    private void charge(AbilityPlayerContext context, Location center, double radius) {
        // Vanilla entity damage reaches up to power * 2; the growing core is charge progress, not the hit boundary.
        feedback.pulse(context, center, 10.0D);
        Location anchor = center.clone(); anchor.setPitch(0); anchor.setYaw(0);
        if (!feedback.object(context, "explosion-charge", AbilityDesigns.EXPLOSION_CHARGE, anchor, 22, radius))
            feedback.modelOutline(context, anchor, AbilityDesigns.EXPLOSION_CHARGE, radius * 5, radius, feedback.effectViewers(context, anchor));
    }

}
