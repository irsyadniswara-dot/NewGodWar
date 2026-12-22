package kr.newgodwar.gui;

import org.bukkit.ChatColor;
import org.junit.Test;
import static org.junit.Assert.*;

public final class GuiTitleTest {
    @Test
    public void packedAndFallbackTitlesRouteToTheSamePage() {
        for (SettingsView view : SettingsView.values()) {
            assertTrue(GuiTitle.matches(view.title, view.title, 54));
            assertTrue(GuiTitle.matches(view.title, GuiTitle.panel(view.title, 54), 54));
            assertFalse(GuiTitle.matches(view.title, GuiTitle.panel(view.title, 45), 54));
            assertFalse(GuiTitle.matches(view.title, GuiTitle.panel("Layar lain", 54), 54));
        }
    }

    @Test
    public void backgroundIsUntintedAndUsesTheCorrectChestHeight() {
        String plain = ChatColor.BLACK + "Info Kemampuan";
        assertEquals(ChatColor.WHITE + "\uE100\uE101\uE10B\uE110\uE10B\uE10A\uE111\uE10B\uE112\uE10B\uE103" + ChatColor.WHITE + "Info Kemampuan",
            GuiTitle.panel(plain, 45));
        assertTrue(GuiTitle.panel(plain, 54).contains("\uE102"));
        assertEquals(plain, GuiTitle.panel(plain, 27));
    }

    @Test
    public void drawTitleShowsBalanceCostAndInsufficientFundsState() {
        assertTrue(GuiTitle.gambling(64, 32).contains("\uE105"));
        assertTrue(GuiTitle.gambling(32, 32).contains("\uE105"));
        assertTrue(GuiTitle.gambling(31, 32).contains("\uE106"));
        assertTrue(GuiTitle.gambling(31, 32).endsWith("Punya 31 · 1x 32"));
        assertTrue(GuiTitle.panel("Hadiah dan Peluang", 54).contains("\uE107"));
        assertTrue(GuiTitle.panel("Daftar Kemampuan", 54).contains("\uE108"));
        assertTrue(GuiTitle.panel("Detail Kemampuan", 45).contains("\uE109"));
    }
}
