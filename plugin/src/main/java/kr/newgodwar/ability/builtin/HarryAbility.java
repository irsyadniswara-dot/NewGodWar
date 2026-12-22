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
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;
@AbilityInfo(
    id = "harry",
    name = "Harry Potter",
    description = "Memakai mantra waktu, ledakan, perlindungan, pelucutan, dan kematian instan lewat mantra di chat.",
    normalSkill = "Ketik di chat Lumos (siang), Nox (malam), Bombarda (ledakan kekuatan 1 di 5 blok depan).",
    normalStoneCost = 6,
    normalCooldownSeconds = 8,
    advancedSkill = "Ketik di chat Stupefy (tiap musuh radius 10 blok 50% kemungkinan Slowness II 10 detik), Expecto Patronum (75% kemungkinan kebal 5 detik), Expelliarmus (musuh yang kamu lihat 25% kemungkinan dilucuti), Avada Kedavra (musuh yang kamu lihat 20% kemungkinan mati instan). Biaya dan cooldown tetap berlaku meski gagal.",
    advancedStoneCost = 20,
    advancedCooldownSeconds = 60,
    passiveSkill = "Saat menerima kemampuan, kamu mendapat buku mantra. Selama mantra perlindungan, semua damage diabaikan. Mantra biasa berbagi cooldown dengan sesama mantra biasa, dan mantra lanjutan dengan sesama mantra lanjutan.",
    grade = AbilityGrade.S
)
final class HarryAbility extends BaseAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .normal(EffectCue.ARCANE)
        .advanced(EffectCue.ARCANE)
        .hit(EffectCue.HIT)
        .effect(EffectCue.ARCANE, AbilityDesigns.SPELL_PAGES)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private boolean invincible;

    @Override
    public void onPrepare(AbilityPlayerContext context) {
        giveSpellBook(context.player(), true);
    }

    @Override
    public void onChatMessage(AbilityPlayerContext context, String message) {
        castSpell(context, message, true);
    }

    @Override
    public void onGenericDamage(AbilityPlayerContext context, EntityDamageEvent event) {
        if (invincible) {
            event.setCancelled(true);
        }
    }

    private void giveSpellBook(Player player, boolean harry) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.setTitle("Buku Hafalan Mantra Sihir");
        meta.setAuthor(harry ? "Harry Potter" : "Hermione Jean Granger");
        meta.addPage("Lumos\nNox\nBombarda");
        meta.addPage("Stupefy\nExpecto Patronum");
        meta.addPage("Expelliarmus\nAvada Kedavra");
        book.setItemMeta(meta);
        give(player, book);
    }

    private void castSpell(AbilityPlayerContext context, String spell, boolean harry) {
        final Player player = context.player();
        spell = normalizeSpell(spell);
        if ((spell.equals("\ub8e8\ubaa8\uc2a4") || spell.equals("lumos")) || spell.equalsIgnoreCase("Lumos")) {
            if (useNormal(context, player)) {
                setWorldTime(context, player, 1000);
            }
        } else if ((spell.equals("\ub179\uc2a4") || spell.equals("nox")) || spell.equalsIgnoreCase("Nox")) {
            if (useNormal(context, player)) {
                setWorldTime(context, player, 18000);
            }
        } else if ((spell.equals("\ubd04\ubc14\ub974\ub2e4") || spell.equals("bombarda")) || spell.equalsIgnoreCase("Bombarda")) {
            if (useNormal(context, player)) {
                createExplosion(context, player, targetLocation(player, 5), 1.0F, false, true);
            }
        } else if ((spell.equals("\uc2a4\ud22c\ud398\ud30c\uc774") || spell.equals("stupefy")) || spell.equalsIgnoreCase("Stupefy")) {
            List<Player> targets = nearbyPlayers(context, player, 10, false);
            if (targets.isEmpty()) {
                sendAbilityMessage(context, player, "failure", "Tidak ada target yang bisa dikenai kemampuan ini.");
                return;
            }
            if (useAdvanced(context, player)) {
                for (Player target : targets) {
                    if (RANDOM.nextBoolean()) {
                        effect(context, target, "SLOWNESS", "SLOW", 10, harry ? 1 : 2);
                    }
                }
            }
        } else if ((spell.equals("\uc775\uc2a4\ud399\ud1a0 \ud328\ud2b8\ub85c\ub214") || spell.equals("expecto patronum")) || spell.equalsIgnoreCase("Expecto Patronum")) {
            if (useAdvanced(context, player) && rollChance(harry ? 3 : 2, 4)) {
                invincible = true;
                feedback.cue(context, player, kr.newgodwar.ability.feedback.EffectCue.GUARD);
                laterCleanup(context, 5, "Mantra perlindungan berakhir", "Mantra perlindungan berakhir", () -> invincible = false);
            }
        } else if ((spell.equals("\uc5d1\uc2a4\ud3a0\ub9ac\uc544\ubb34\uc2a4") || spell.equals("expelliarmus")) || spell.equalsIgnoreCase("Expelliarmus")) {
            Player target = targetPlayerInSight(context, player, 20, false);
            if (target != null && useAdvanced(context, player) && rollPercent(harry ? 25 : 20)) {
                boolean equipped = hasEquipment(target);
                dropHeldAndArmor(target);
                if (equipped) feedback.cue(context, target, kr.newgodwar.ability.feedback.EffectCue.ITEM);
            }
        } else if ((spell.equals("\uc544\ubc14\ub2e4 \ucf00\ub2e4\ube0c\ub77c") || spell.equals("avada kedavra")) || spell.equalsIgnoreCase("Avada Kedavra")) {
            Player target = targetPlayerInSight(context, player, 20, false);
            if (target != null && useAdvanced(context, player) && rollPercent(harry ? 20 : 15)) {
                lethalDamage(context, target, player);
            }
        }
    }

    private boolean hasEquipment(Player target) {
        ItemStack held=target.getItemInHand();
        if(held!=null && held.getType()!=Material.AIR && held.getAmount()>0) return true;
        for(ItemStack armor:target.getInventory().getArmorContents())
            if(armor!=null && armor.getType()!=Material.AIR && armor.getAmount()>0) return true;
        return false;
    }

    private String normalizeSpell(String spell) {
        if (spell == null) {
            return "";
        }
        String normalized = ChatColor.stripColor(spell).trim();
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1).trim();
        }
        return normalized;
    }
}
