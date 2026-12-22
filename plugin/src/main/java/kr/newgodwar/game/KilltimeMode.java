package kr.newgodwar.game;

import java.util.Locale;

public enum KilltimeMode {
    PLAYER_COMBAT("player-combat", "Larang serangan antar pemain"),
    CORE_ONLY("core-only", "Larang penghancuran Core");

    private final String configValue;
    private final String displayName;

    KilltimeMode(String configValue, String displayName) {
        this.configValue = configValue;
        this.displayName = displayName;
    }

    public String configValue() {
        return configValue;
    }

    public String displayName() {
        return displayName;
    }

    public static KilltimeMode parse(String value) {
        if (value == null) {
            return PLAYER_COMBAT;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if ("core".equals(normalized) || "core-only".equals(normalized)) {
            return CORE_ONLY;
        }
        return PLAYER_COMBAT;
    }
}
