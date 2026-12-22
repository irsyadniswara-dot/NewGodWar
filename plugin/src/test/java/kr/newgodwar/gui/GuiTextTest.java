package kr.newgodwar.gui;

import org.bukkit.ChatColor;
import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public final class GuiTextTest {
    @Test
    public void koreanTooltipWrapsWithoutLosingTextOrColors() {
        String text = "Klik kiri sambil memegang Blaze Rod untuk menjatuhkan petir di tempat yang kamu lihat. Siapkan Cobblestone yang dibutuhkan.";
        List<String> lines = GuiText.wrap(Arrays.asList(ChatColor.AQUA + text));
        assertTrue(lines.size() > 1);
        StringBuilder restored = new StringBuilder();
        for (String line : lines) {
            assertTrue(line.startsWith(ChatColor.AQUA.toString()));
            String plain = ChatColor.stripColor(line);
            assertTrue(plain.codePoints().map(cp -> cp >= 0x2E80 ? 2 : 1).sum() <= 48);
            restored.append(plain);
        }
        assertEquals(text, restored.toString());
    }

    @Test
    public void keepsExplicitParagraphsAndSupplementaryCharacters() {
        String text = "Katalog\n\n" + new String(Character.toChars(0x1F30D)) + " World";
        assertEquals(Arrays.asList("katalog", "", "🌍 World"), GuiText.wrap(Arrays.asList(text)));
    }

    @Test
    public void wrapsAtWordsAndKeepsColorsAfterTheBreak() {
        String first = ChatColor.GRAY + "Kumpulkan 10 Cobblestone untuk memberi sekutu di sekitar ";
        List<String> lines = GuiText.wrap(Arrays.asList(first + ChatColor.AQUA + "efekregenerasi."));
        assertEquals(first, lines.get(0));
        assertTrue(lines.get(1).startsWith(ChatColor.GRAY.toString() + ChatColor.AQUA));
        assertEquals("efekregenerasi.", ChatColor.stripColor(lines.get(1)));
    }

    @Test
    public void skillLayoutPreservesControlsNumbersAndConditions() {
        List<String> lines = GuiText.skill("Klik kiri Blaze Rod: 0,75 detik kemudian beri damage 2. Meleset jika lebih dari 1,5 blok.");
        assertEquals(3, lines.size());
        assertEquals("Klik kiri Blaze Rod", ChatColor.stripColor(lines.get(0)));
        assertEquals("0,75 detik kemudian beri damage 2.", ChatColor.stripColor(lines.get(1)));
        assertEquals("Meleset jika lebih dari 1,5 blok.", ChatColor.stripColor(lines.get(2)));
        assertEquals(Arrays.asList(ChatColor.WHITE + "Jawab dengan benar lewat chat."), GuiText.skill("Jawab dengan benar lewat chat."));
    }
}
