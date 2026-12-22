package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.*;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.List;

@AbilityInfo(
    id = "echo", name = "Echo Swordsman",
    description = "Meninggalkan serangan tambahan seperti gema di tempat pedang menebas.",
    normalSkill = "Klik kiri Blaze Rod: Merekam serangan pedang langsung berikutnya dalam 6 detik. Setelah 0,75 detik, jika musuh berada dalam 2 blok dari titik pukulan, memberi setengah damage sekali lagi. Damage tambahan maksimal 4.",
    normalStoneCost = 10, normalCooldownSeconds = 25,
    advancedSkill = "Klik kanan Blaze Rod: Menebas lagi titik pukulan dalam 8 detik terakhir. Rekaman harus ada dalam 24 blok. Mulai 1 detik kemudian, 3 kali dengan jeda 0,5 detik, memberi damage 2 pada musuh radius 3 blok.",
    advancedStoneCost = 22, advancedCooldownSeconds = 65,
    passiveSkill = "Serangan langsung dengan pedang merekam lokasi pukulan selama 8 detik. Jika musuh keluar jangkauan, serangan susulan meleset.",
    grade = AbilityGrade.A
)
final class EchoAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ECHO)
        .dedicated()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private long armedUntil;
    private long recordedUntil;
    private Location recorded;
    private boolean replaying;
    private int echoScene;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) armedUntil = System.currentTimeMillis() + 6000L;
    }

    @Override
    public void onDamageByEntity(AbilityPlayerContext context, EntityDamageByEntityEvent event, Player opponent, boolean attacker) {
        if (!attacker || replaying || event.isCancelled() || event.getDamage() <= 0
            || event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
            || !event.getDamager().equals(context.player()) || !isSword(context.player().getItemInHand().getType())
            || !validEnemy(context, opponent, 5)) return;
        recorded = opponent.getLocation();
        recordedUntil = System.currentTimeMillis() + 8000L;
        if (System.currentTimeMillis() >= armedUntil) return;
        armedUntil = 0;
        double amount = Math.min(4, event.getDamage() * 0.5D);
        Location strike = recorded.clone();
        echoSlash(context, strike, 2);
        feedback.affected(context, opponent, "Peringatan gema · jauhi dalam 0,75 detik!", true, true);
        scheduleLater(context, () -> {
            if (!validEnemy(context, opponent, 24) || opponent.getLocation().distanceSquared(strike) > 4
                || event.isCancelled() || !context.player().hasLineOfSight(opponent)) return;
            echoDamage(context, opponent, amount);
            echoSlash(context, strike, 2);
        }, 15L);
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (recorded == null || System.currentTimeMillis() >= recordedUntil
            || !player.getWorld().equals(recorded.getWorld()) || player.getLocation().distanceSquared(recorded) > 24 * 24) {
            sendAbilityMessage(context, player, "failure", ChatColor.YELLOW + "Serang musuh dengan pedang untuk merekam titik pukulan terdekat dulu. Rekaman bertahan 8 detik.");
            return;
        }
        if (!useAdvanced(context, player)) return;
        Location center = recorded.clone();
        recorded = null;
        recordedUntil = 0;
        feedback.pulse(context, center, 3);
        for (int i = 0; i < 3; i++) {
            scheduleLater(context, () -> {
                if (!active(context) || !player.getWorld().equals(center.getWorld())) return;
                echoSlash(context, center, 3);
                for (Player target : enemies(context, center, 3)) echoDamage(context, target, 2);
            }, 20L + i * 10L);
        }
    }

    private void echoDamage(AbilityPlayerContext context, Player target, double amount) {
        replaying = true;
        try { damage(context, target, amount, context.player()); }
        finally { replaying = false; }
    }

    @Override
    public List<String> activeTimerLines() {
        List<String> lines = super.activeTimerLines();
        long now = System.currentTimeMillis();
        if (armedUntil > now) lines.add(ChatColor.AQUA + "Gema siap " + ((armedUntil - now + 999) / 1000) + " detik");
        if (recordedUntil > now) lines.add(ChatColor.AQUA + "Rekaman pukulan " + ((recordedUntil - now + 999) / 1000) + " detik");
        return lines;
    }

    @Override
    protected void clearTransientState() { armedUntil = 0; recordedUntil = 0; recorded = null; }

    private void echoSlash(AbilityPlayerContext context, Location center, double radius) {
        if (center == null || center.getWorld() == null) return;
        List<Player> audience = feedback.effectViewers(context, center);
        Location anchor = center.clone(); anchor.setYaw(0); anchor.setPitch(0);
        // Each replay is its own scene, so its blade sweep plays again from the first frame.
        if (feedback.object(context, "echo:" + (++echoScene), AbilityDesigns.ECHO_SLASH, anchor, 14, radius)) {
            feedback.sound(context, center, audience, AbilityTheme.ECHO.sound(), 0.4F, 1.2F);
            return;
        }
        // SWEEP_ATTACK already draws a full crescent; repeating it made a white disc.
        feedback.particle(context, center.clone().add(0, 1, 0), AbilityTheme.ECHO.particle(), audience, 1, 0);
        feedback.sound(context, center, audience, AbilityTheme.ECHO.sound(), 0.4F, 1.2F);
    }
}
