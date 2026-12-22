package kr.newgodwar.ability.builtin;

import kr.newgodwar.ability.api.AbilityGrade;
import kr.newgodwar.ability.api.AbilityInfo;
import kr.newgodwar.ability.api.AbilityPlayerContext;
import kr.newgodwar.ability.feedback.AbilityStyle;
import kr.newgodwar.ability.feedback.AbilityTheme;
import kr.newgodwar.ability.feedback.EffectCue;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

@AbilityInfo(
    id = "voodoo",
    name = "Voodoo Master",
    description = "Menghubungkan target dengan papan tanda untuk memberi damage jarak jauh.",
    normalSkill = "Pasang papan tanda lalu tulis nama musuh di baris pertama: menghubungkan musuh yang online dengan papan tanda. Klik kiri papan tanda yang terhubung untuk memberi damage ke musuh itu. Tidak bisa dihubungkan jika serangan antar pemain diblokir oleh kill time.",
    normalStoneCost = 5,
    normalCooldownSeconds = 180,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Koneksi putus setelah 7 detik dan papan tanda menghilang. Damage pukulan (default 0,5) dan intervalnya (default 1 detik) mengikuti pengaturan server.",
    grade = AbilityGrade.B
)
final class VoodooAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.SHADOW)
        .hit(EffectCue.POISON)
        .received(EffectCue.POISON, AbilityDesigns.VOODOO_DOLL)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private Block postSign;
    private UUID linkedTarget;
    private long lastPulseMillis;

    @Override
    public void onInteract(AbilityPlayerContext context, PlayerInteractEvent event) {
        if (postSign != null && event.getAction() == Action.LEFT_CLICK_BLOCK && postSign.equals(event.getClickedBlock())) {
            if (!isSign(postSign)) {
                return;
            }
            event.setCancelled(true);
            Player target = linkedTarget == null ? null : Bukkit.getPlayer(linkedTarget);
            if (target != null && target.getWorld().equals(context.player().getWorld())
                && canAffectEnemy(context, context.player(), target) && readyPulse(context)) {
                damage(context, target, damagePerPulse(context), context.player());
            }
            return;
        }
        if (postSign == null && holdingSign(context.player()) && isLeft(event.getAction())) {
            Player player = context.player();
            if (readyNormal(context, player, 1) && hasNormalCost(context, player)) {
                player.sendMessage("Kamu bisa menggunakan skill.");
            }
        }
    }

    @Override
    public void onBlockPlace(AbilityPlayerContext context, BlockPlaceEvent event) {
        if (isSign(event.getBlock()) && (!readyNormal(context, context.player(), 1) || !hasNormalCost(context, context.player()))) {
            event.setCancelled(true);
        }
    }

    @Override
    public void onSignChange(final AbilityPlayerContext context, SignChangeEvent event) {
        Player player = context.player();
        if (postSign != null) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Sudah ada papan tanda yang terhubung. Gunakan lagi setelah koneksinya selesai.");
            return;
        }
        String line = event.getLine(0);
        String name = line == null ? "" : line.trim();
        if (name.isEmpty()) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Tulis nama persis musuh yang online di baris pertama papan tanda.");
            return;
        }
        Player target = Bukkit.getPlayerExact(name);
        if (target == null || !target.isOnline()) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Pemain online tidak ditemukan. Tulis nama yang persis: " + name);
            return;
        }
        if (!target.getWorld().equals(player.getWorld())) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Hanya musuh di world yang sama yang bisa dihubungkan dengan papan tanda.");
            return;
        }
        if (context.plugin().game().isPlayerCombatProtectedByKilltime()) {
            sendKilltimeTargetMessage(context, player);
            return;
        }
        if (!canAffectEnemy(context, player, target)) {
            sendAbilityMessage(context, player, "failure", ChatColor.RED + "Hanya musuh yang ikut bermain yang bisa dihubungkan dengan papan tanda. Diri sendiri, sekutu, observer, dan pemain yang tereliminasi tidak bisa dihubungkan.");
            return;
        }
        if (!useNormal(context, player)) {
            return;
        }
        linkedTarget = target.getUniqueId();
        postSign = event.getBlock();
        lastPulseMillis = 0L;
        final Block sign = postSign;
        player.sendMessage(ChatColor.RED + target.getName() + ChatColor.WHITE + " telah dihubungkan dengan papan tanda.");
        target.sendMessage(ChatColor.RED + "Voodoo Master mengancammu.");
        laterCleanup(context, 7, "Koneksi voodoo terputus", "Koneksi voodoo terputus", () -> {
            if (sign.equals(postSign)) {
                clearLink();
                if (isSign(sign)) {
                    sign.breakNaturally();
                }
            }
        });
    }

    private void clearLink() {
        postSign = null;
        linkedTarget = null;
        lastPulseMillis = 0L;
    }

    private boolean holdingSign(Player player) {
        ItemStack item = player.getItemInHand();
        if (item == null) {
            return false;
        }
        // Legacy plugin remapping turns newer sign materials into AIR; read the raw API value.
        try {
            return isSignMaterial((Material) ItemStack.class.getMethod("getType").invoke(item));
        } catch (ReflectiveOperationException ex) {
            return isSignMaterial(item.getType());
        }
    }

    private boolean isSign(Block block) {
        return block != null && block.getState() instanceof Sign;
    }

    private boolean isSignMaterial(Material material) {
        if (material == null) {
            return false;
        }
        String name = ((Enum<?>) material).name();
        return "SIGN".equals(name) || "SIGN_POST".equals(name) || "LEGACY_SIGN".equals(name) || "LEGACY_SIGN_POST".equals(name)
            || name.endsWith("_SIGN") || name.endsWith("_WALL_SIGN") || name.endsWith("_HANGING_SIGN") || name.endsWith("_WALL_HANGING_SIGN");
    }

    private boolean readyPulse(AbilityPlayerContext context) {
        long interval = Math.max(0L, context.plugin().getConfig().getLong(context.configPath("hit-interval-millis"), 1000L));
        long now = System.currentTimeMillis();
        if (lastPulseMillis > 0L && now - lastPulseMillis < interval) {
            return false;
        }
        lastPulseMillis = now;
        return true;
    }

    private double damagePerPulse(AbilityPlayerContext context) {
        return Math.max(0.0D, context.plugin().getConfig().getDouble(context.configPath("damage"), 0.5D));
    }
}
