package kr.newgodwar.ability.api;

public enum AbilityGrade {
    UNRATED("?", "Belum dinilai"),
    S("S", "Teratas"),
    A("A", "Kuat"),
    B("B", "Sedang"),
    C("C", "Lemah"),
    D("D", "Rendah");

    private final String symbol;
    private final String label;

    AbilityGrade(String symbol, String label) {
        this.symbol = symbol;
        this.label = label;
    }

    public String symbol() {
        return symbol;
    }

    public String label() {
        return label;
    }

    public String displayText() {
        return symbol + " (" + label + ")";
    }
}
