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
    id = "bomber",
    name = "Bomber",
    description = "Menyembunyikan bom di lokasi jarak dekat dan meledakkannya dari jauh.",
    normalSkill = "Klik kiri Blaze Rod: Memasang bom di atas lokasi yang kamu lihat dalam 5 blok. Jika dipasang lagi, hanya lokasinya yang berpindah tanpa biaya.",
    normalStoneCost = 0,
    advancedSkill = "Klik kanan Blaze Rod: Meledakkan bom yang terpasang dengan kekuatan 2.",
    advancedStoneCost = 30,
    advancedCooldownSeconds = 50,
    passiveSkill = "tiada",
    grade = AbilityGrade.A
)
final class BomberAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.FIRE)
        .dedicated()
        .privateCast()
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private Location bombLocation;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        bombLocation = targetLocation(player, 5).add(0, 1, 0);
        if (feedback.allow("bomb-placement", 700L)) {
            feedback.activated(context, player, false);
            if (!feedback.object(context, "hidden-bomb", AbilityDesigns.BOMB, bombLocation, 18, 1))
                feedback.modelOutline(context, bombLocation, AbilityDesigns.BOMB, 0, 1, feedback.effectViewers(context, bombLocation));
        }
        player.sendMessage("Bom dipasang di lokasi yang kamu lihat.");
    }

    @Override
    protected void onStaffRight(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (bombLocation == null) {
            player.sendMessage("Belum ada bom terpasang. Pasang dulu dengan klik kiri.");
            return;
        }
        if (useAdvanced(context, player)) {
            createExplosion(context, player, bombLocation, 2.0F, true, true);
            bombLocation = null;
            player.sendMessage("Bom meledak!");
        }
    }
}
