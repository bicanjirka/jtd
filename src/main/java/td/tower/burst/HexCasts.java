package td.tower.burst;

/** What the Hexer's abilities may make the Burst do; each cast says whether it found a target and cast. */
interface HexCasts {

    /** Sends {@code hex} at the enemies its rule picks. */
    boolean hex(Hex hex);
}
