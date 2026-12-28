package td.board;

/** The closed set of patterns a board's floor can carry; the renderer owns how each one is drawn. */
public enum GroundMotif {
    NONE,
    /** A hive's comb beside a village. */
    COMB,
    /** Wet rock under a storm. */
    RAIN,
    /** Dunes. */
    DUNES,
    /** Steel plates. */
    PLATES,
    /** A broken crust over a rift. */
    FISSURES,
    /** Rows of uneven paving stones. */
    FLAGSTONES
}
