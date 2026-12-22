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
    id = "examinee",
    name = "Examinee",
    description = "Jika menjawab soal matematika dengan benar, kemampuanmu berubah jadi acak.",
    normalSkill = "Klik kiri Blaze Rod: Mendapat soal penjumlahan atau perkalian singkat di chat. Jika diklik lagi saat mengerjakan, soal yang sama ditampilkan tanpa biaya.",
    normalStoneCost = 5,
    normalCooldownSeconds = 5,
    advancedSkill = "tiada",
    advancedStoneCost = 0,
    passiveSkill = "Ketik angka jawaban di chat untuk berubah jadi kemampuan acak. Jika salah, kamu bisa langsung menjawab soal yang sama lagi tanpa biaya tambahan.",
    grade = AbilityGrade.C
)
final class ExamineeAbility extends TransientAbility {
    private static final AbilityStyle STYLE = AbilityStyle.builder(AbilityTheme.ARCANE)
        .normal(EffectCue.ARCANE)
        .effect(EffectCue.ARCANE, AbilityDesigns.EXAM)
        .effect(EffectCue.SEAL, AbilityDesigns.EXAM_WRONG)
        .build();

    @Override
    public AbilityStyle style() { return STYLE; }

    private String pendingQuestion;
    private int pendingAnswer = -1;

    @Override
    protected void onStaffLeft(AbilityPlayerContext context, Player player, PlayerInteractEvent event) {
        if (pendingAnswer >= 0) {
            player.sendMessage(pendingQuestion);
            return;
        }
        if (useNormal(context, player)) {
            askQuestion(player);
        }
    }

    @Override
    public void onChatMessage(AbilityPlayerContext context, String message) {
        answerQuestion(context, message);
    }

    private void askQuestion(Player player) {
        int first = 2 + RANDOM.nextInt(11), second = 2 + RANDOM.nextInt(11);
        boolean multiply = RANDOM.nextBoolean();
        pendingQuestion = first + (multiply ? " × " : " + ") + second + " = ? Ketik jawabannya di chat.";
        pendingAnswer = multiply ? first * second : first + second;
        player.sendMessage(pendingQuestion);
    }

    private void answerQuestion(AbilityPlayerContext context, String message) {
        if (pendingAnswer < 0) {
            return;
        }
        try {
            int answer = Integer.parseInt(message.trim());
            if (answer == pendingAnswer) {
                pendingAnswer = -1;
                pendingQuestion = null;
                context.plugin().abilities().assignRandom(context.player());
                context.player().sendMessage(ChatColor.AQUA + "Soal terjawab dan kamu mendapat kemampuan baru!");
            } else {
                context.player().sendMessage("Coba sekali lagi. Kamu bisa menjawab lagi tanpa biaya tambahan. " + pendingQuestion);
                feedback.castCue(context, context.player(), kr.newgodwar.ability.feedback.EffectCue.SEAL);
            }
        } catch (NumberFormatException ex) {
            // Ordinary team conversation is not an attempted answer.
        }
    }

    @Override
    protected void clearTransientState() { pendingQuestion = null; pendingAnswer = -1; }
}
