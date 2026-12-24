package td.ui.render;

/** A Scorcher's captive passing into its element or out of it, {@code share} of the way through (0 to 1). */
public record CaptivePass(Way way, float share) {

    /** Which way a captive passes. */
    public enum Way {
        /** It flashes and falls in on itself, and its element bursts off it: gone well before the end. */
        VANISHING,
        /** The other way round: it bursts out of its element. */
        APPEARING,
        /** Its element goes over its stand, and it is there again wherever that has been. */
        FORMING
    }
}
