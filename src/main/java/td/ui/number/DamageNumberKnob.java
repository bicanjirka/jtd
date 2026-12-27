package td.ui.number;

/**
 * Every parameter of the damage numbers: its typed word, the value the game plays with and the range it takes. A cap
 * that may be lifted takes {@code off}.
 */
public enum DamageNumberKnob {
    PER_ENEMY("enemy", 4, 1, 9, true, "rising numbers one enemy carries at once"),
    REGION_CELLS("cells", 3, 1, 8, true, "a region's side in cells; off makes the whole board one region"),
    PER_REGION("region", 7, 1, 40, true, "rising numbers a region holds at once"),
    COUNTERS_PER_REGION("counters", 4, 1, 40, true, "counters of damage over time a region shows at once"),
    BOARD("board", 40, 1, DamageNumbers.MOST_ON_SCREEN, false, "rising numbers on the whole board at once"),
    BAR_FLOOR("floor", 0, 0, 1000, false, "the bar a hit must reach on a quiet board"),
    BAR_CEILING("ceiling", 0, 0, 1000, false, "the bar a hit must reach on a full board"),
    RISE_SECONDS("rise", 0.3f, 0.05f, 5, false, "seconds the bar takes to rise toward a fuller board"),
    FALL_SECONDS("fall", 3, 0.05f, 30, false, "seconds the bar takes to fall toward a quieter board"),
    MEASURE("measure", 0, 0, 1, false, "what the bar measures: 0 a share of max health in percent, 1 points"),
    CRITS("crits", 1, 0, 1, false, "1: a crit always shows; 0: as any hit"),
    KILLS("kills", 1, 0, 2, false, "0: a kill as any hit; 1: first, but under the caps; 2: always"),
    LIFE_SECONDS("life", 0.7f, 0.3f, 3, false, "seconds a number rises and fades"),
    GAP_SECONDS("gap", 0.5f, 0.1f, 3, false, "seconds without damage after which a counter leaves"),
    APART("apart", 0.5f, 0, 3, false, "clear space beside a number as it starts, in digit heights"),
    SIZE_PERCENT("size", 16, 10, 60, false, "a regular number's digit height, in percent of a cell"),
    LEAST_PIXELS("least", 8, 4, 24, false, "the least a regular number's digits are tall on screen, in pixels");

    private final String word;
    private final float initial;
    private final float least;
    private final float most;
    private final boolean offAllowed;
    private final String what;

    DamageNumberKnob(String word, float initial, float least, float most, boolean offAllowed, String what) {
        this.word = word;
        this.initial = initial;
        this.least = least;
        this.most = most;
        this.offAllowed = offAllowed;
        this.what = what;
    }

    /** The word it is typed as. */
    public String word() {
        return this.word;
    }

    float initial() {
        return this.initial;
    }

    float least() {
        return this.least;
    }

    float most() {
        return this.most;
    }

    boolean offAllowed() {
        return this.offAllowed;
    }

    String what() {
        return this.what;
    }
}
