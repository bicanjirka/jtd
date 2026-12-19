package td.tower.burst;

/** What the Hexer's abilities may make the Burst do; each cast says whether it found a target and cast. */
interface HexCasts {

    /** Sends {@code hex} at the enemies its rule picks. */
    boolean hex(Hex hex);

    /**
     * Binds the highest rank in range that has another enemy within {@code radiusCells} in an Effigy for
     * {@code seconds}: it loses {@code share} of what those round it lose.
     */
    boolean effigy(float seconds, float share, float radiusCells);
}
