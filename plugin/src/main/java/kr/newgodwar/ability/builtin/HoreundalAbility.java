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
    id = "horeundal",
    name = "Horeundal",
    description = "Walau terjun ke tempat berbahaya, kamu kembali ke posisi semula setelah 10 detik.",
    normalSkill = "Klik kiri Blaze Rod: Menyimpan posisi saat ini dan kembali ke sana setelah 10 detik. Setelah kembali, kamu tak terlihat selama 6 detik.",
    normalStoneCost = 18,
    normalCooldownSeconds = 100,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "tiada",
    grade = AbilityGrade.B
)
final class HoreundalAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.TIME)
        .normal(EffectCue.PORTAL)
        .hit(EffectCue.PORTAL)
        .effect(EffectCue.PORTAL, AbilityDesigns.RETURN_GATE)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (useNormal(context, player)) {
            recall(context, player);
        }
    }

    private void recall(final AbilityPlayerContext context, final Player player) {
        final Location location = player.getLocation();
        later(context, 10, "Kembali aktif", "Kembali aktif", () -> {
            if (!player.teleport(location)) return;
            feedback.castCue(context, player, kr.newgodwar.ability.feedback.EffectCue.PORTAL);
            effect(context, player, PotionEffectType.INVISIBILITY, 6, 0);
        });
    }
}
