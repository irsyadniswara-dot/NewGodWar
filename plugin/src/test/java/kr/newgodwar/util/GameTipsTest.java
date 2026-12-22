package kr.newgodwar.util;

import org.junit.Test;
import static org.junit.Assert.*;

public final class GameTipsTest {
    @Test public void upgradesOnlyExactBundledTipsAndIsIdempotent() {
        String legacy = "&fPengaturan tim: di menu tim &b/gw settings&7 kamu bisa mengelola penambahan tim, nama, warna, spawn, dan jantung.";
        String updated = GameTips.conciseDefaultTip(legacy);
        assertNotEquals(legacy, updated);
        assertFalse(updated.contains("/gw settings"));
        assertEquals(updated, GameTips.conciseDefaultTip(updated));
        String custom = legacy + " Atur tim Hijau dulu di server kita.";
        assertEquals(custom, GameTips.conciseDefaultTip(custom));
        assertEquals("", GameTips.conciseDefaultTip(""));
        assertNull(GameTips.conciseDefaultTip(null));
    }
}
