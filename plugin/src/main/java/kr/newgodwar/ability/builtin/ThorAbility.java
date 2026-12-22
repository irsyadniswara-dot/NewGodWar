package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.ObjectModel;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static kr.newgodwar.ability.feedback.ModelParts.*;

@AbilityInfo(
    id = "thor", name = "Thor",
    description = "Melempar dan menarik kembali palu dewa petir Mjolnir, lalu menurunkan petir dengan muatan yang terkumpul.",
    normalSkill = "Klik kiri Blaze Rod: melempar Mjolnir ke posisi musuh dalam jarak 20 blok. Setelah 0,6 detik, jika musuh berada dalam 1,5 blok dari titik benturan, memberi damage 5 dan Slowness 2 detik, lalu menariknya kembali setelah 1,2 detik dan mendapat 1 muatan.",
    normalStoneCost = 12, normalCooldownSeconds = 18,
    advancedSkill = "Klik kanan Blaze Rod: memakai semua muatan untuk menghantam musuh dalam radius 5 blok dengan sambaran petir. Memberi damage petir 3 + 2 per muatan serta mendorong musuh, dan butuh minimal 1 muatan.",
    advancedStoneCost = 24, advancedCooldownSeconds = 65,
    passiveSkill = "Saat menerima kemampuan, kamu mendapat Mjolnir (Iron Axe). Menyerang langsung dengan kapak menambah damage 15% dan memberi 1 muatan (sekali per detik). Muatan maksimal 3. Kebal damage petir.",
    grade = AbilityGrade.A
)
final class ThorAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.LIGHTNING)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private int hammerFrame;
    private int charges;
    private long nextCharge;
    private boolean hammerDamage;
    private boolean hammerInFlight;
    private static final double HAMMER_GRIP_DISTANCE = 0.65D;

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        ItemStack hammer = new ItemStack(Material.IRON_AXE);
        ItemMeta meta = hammer.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + "Mjolnir");
        meta.setLore(Arrays.asList(ChatColor.GRAY + "Palu Thor, dewa petir", ChatColor.GRAY + "Gunakan Blaze Rod untuk melempar dan menghantam dengan petir."));
        hammer.setItemMeta(meta);
        give(context.player(), hammer);
    }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (hammerInFlight) {
            sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Mjolnir sedang kembali.");
            return;
        }
        Player target = targetPlayerInSight(context, player, 20, false);
        if (target == null || !useNormal(context, player)) return;
        hammerInFlight = true;
        Location impact = target.getEyeLocation();
        Location origin = hammerLaunchPoint(player.getEyeLocation(), impact);
        final Location[] current = {origin.clone()};
        hammer(context, current[0]);
        for (int i = 1; i <= 12; i++) {
            final int frame = i;
            scheduleLater(context, () -> {
                if (frame == 12) hammerInFlight = false;
                if (!active(context) || !player.getWorld().equals(impact.getWorld())) {
                    feedback.removeObject("hammer");
                    return;
                }
                if (frame == 12) {
                    feedback.removeObject("hammer");
                    gainCharge(context);
                    return;
                }
                // Keep the thrown pose on recall: the grip leads back into the hand,
                // while the head remains in front of the caster instead of turning toward them.
                current[0] = frame <= 6 ? hammerPoint(origin, impact, frame / 6.0D)
                    : hammerReturnPoint(current[0], handPosition(player.getEyeLocation()), 1.0D / (12 - frame));
                hammer(context, current[0]);
                if (frame == 6 && validEnemy(context, target, 24) && player.hasLineOfSight(target)
                    && target.getEyeLocation().distanceSquared(impact) <= 2.25D) {
                    thunderbolt(context, impact);
                    hammerHit(context, target, 5);
                    if (validEnemy(context, target, 24)) effect(context, target, "SLOWNESS", "SLOW", 2, 0);
                }
            }, i * 2L);
        }
    }

    static Location hammerPoint(Location from, Location to, double fraction) {
        return projectilePoint(from, to, fraction);
    }

    static Location hammerLaunchPoint(Location eye, Location impact) {
        Location origin = hammerPoint(handPosition(eye), impact, 0);
        // At touching distance the head must not start beyond the target and fly backwards.
        double offset = Math.min(HAMMER_GRIP_DISTANCE, origin.toVector().distance(impact.toVector()) * 0.5D);
        return origin.add(origin.getDirection().multiply(offset));
    }

    static Location hammerReturnPoint(Location from, Location hand, double fraction) {
        // The anchor is the metal head's centre. Offset it ahead of the hand so the
        // trailing grip reaches the fingers without pulling the head into the caster.
        Location catchPoint = hand.clone().add(from.getDirection().multiply(HAMMER_GRIP_DISTANCE));
        return from.clone().add(catchPoint.toVector().subtract(from.toVector()).multiply(fraction));
    }

    static Location handPosition(Location eye) {
        return rightHandPosition(eye);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (charges == 0) {
            sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Tarik kembali palu atau serang musuh dengan kapak untuk mengumpulkan muatan.");
            return;
        }
        List<Player> targets = enemies(context, player.getLocation(), 5);
        if (targets.isEmpty()) {
            sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Tidak ada musuh dalam radius 5 blok.");
            return;
        }
        if (!useAdvanced(context, player)) return;
        int spent = charges;
        charges = 0;
        Location center = player.getLocation();
        for (Player target : targets) {
            thunderbolt(context, target.getLocation());
            hammerHit(context, target, 3 + spent * 2);
            if (validEnemy(context, target, 5)) repel(target, center, 0.5D + spent * 0.15D);
        }
    }

    private void hammerHit(AbilityPlayerContext context, Player target, double amount) {
        hammerDamage = true;
        try { damage(context, target, amount, context.player()); }
        finally { hammerDamage = false; }
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker || hammerDamage || event.isCancelled() || event.getDamage() <= 0
            || event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
            || !event.getDamager().equals(context.player())
            || !context.player().getItemInHand().getType().name().endsWith("_AXE")) return;
        if (!validEnemy(context, opponent, 5)) return;
        event.setDamage(event.getDamage() * 1.15D);
        if (System.currentTimeMillis() >= nextCharge) {
            nextCharge = System.currentTimeMillis() + 1000L;
            gainCharge(context);
        }
    }

    private void gainCharge(AbilityPlayerContext context) {
        if (charges >= 3) return;
        charges = Math.min(3, charges + 1);
        feedback.progress(context, "Muatan palu " + charges + "/3");
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.LIGHTNING) {
            event.setCancelled(true);
            context.player().setFireTicks(0);
        }
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        lines.add(ChatColor.YELLOW + "Muatan palu " + charges + "/3");
        return lines;
    }

    @Override
    protected void clearTransientState() { charges = 0; nextCharge = 0; hammerInFlight = false; }

    static final ObjectModel HAMMER = ObjectModel.animated((phase, detail) -> {
        List<ObjectModel.Part> out = new ArrayList<ObjectModel.Part>();
        // The no-pack model and particle outline use the same head-first profile as the art mesh.
        // The head is centred at the flight anchor, with its grip trailing behind along -Z.
        box(out, "IRON_BLOCK", 0, 0, 0, 0.34, 0.78, 0.34, 0, 0);
        box(out, "POLISHED_ANDESITE", 0, -0.43, 0, 0.28, 0.09, 0.28, 0, 0);
        box(out, "POLISHED_ANDESITE", 0, 0.43, 0, 0.28, 0.09, 0.28, 0, 0);
        box(out, "DARK_OAK_PLANKS", 0, 0, -0.52, 0.11, 0.11, 0.7, 0, 0);
        box(out, "GOLD_BLOCK", 0, 0, -0.22, 0.18, 0.18, 0.09, 0, 0);
        box(out, "GOLD_BLOCK", 0, 0, -0.88, 0.18, 0.18, 0.12, 0, 0);
        return out;
    });

    /** A small hammer silhouette, used along Mjolnir's actual outbound/return path. */
    private void hammer(AbilityPlayerContext context, Location center) {
        if (center == null || center.getWorld() == null || !feedback.visuals(context)) return;
        if (feedback.object(context, "hammer", HAMMER, center, 5, 1)) return;
        feedback.modelOutline(context, center, HAMMER, ++hammerFrame, 1, feedback.effectViewers(context, center));
    }

    /** Cosmetic lightning never ignites blocks or damages teammates. */
    private void thunderbolt(AbilityPlayerContext context, Location center) {
        if (center == null || center.getWorld() == null) return;
        List<Player> audience = feedback.effectViewers(context, center);
        for (int i = 0; i <= 24; i++) {
            double offset = i == 24 ? 0 : Math.sin(i * 1.9D) * 0.35D;
            feedback.particle(context, center.clone().add(offset, 6.0D - i * 0.25D, -offset),
                AbilityTheme.LIGHTNING.particle(), audience, 1, 0);
        }
        if (feedback.allow("thunder-sound", 150L)) feedback.sound(context, center, audience, AbilityTheme.LIGHTNING.sound(), 0.6F, 1.1F);
    }
}
