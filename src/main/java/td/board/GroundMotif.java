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
    FLAGSTONES;

    /** Whether the place on a ground of this motif draws what stands or lies there: no other ground bears a {@link Landmark}. */
    public boolean drawsLandmarks() {
        return switch (this) {
            case COMB -> true;
            case NONE, RAIN, DUNES, PLATES, FISSURES, FLAGSTONES -> false;
        };
    }
}
