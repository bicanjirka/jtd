package td.tower.burst;

/** What the Stormcaller's abilities may make the Burst do; each cast says whether it found a target and cast. */
interface StormCasts {

    /** Charges the next stone with an Arc. */
    boolean primeArc();

    /** Discharges into every enemy in range, each for {@code points} of magic damage. */
    boolean shockwave(float points);

    /**
     * Calls lightning onto the healthiest enemy in range, for {@code points} of magic damage, and dazes it
     * for {@code dazeSeconds}.
     */
    boolean thunderstrike(float points, float dazeSeconds);

    /**
     * Forms a Storm Cloud over the enemy in range with the most visible others round it, {@code radiusCells} wide, which
     * for {@code seconds} strikes the healthiest enemy under it for {@code boltPoints} of magic damage every
     * {@code paceSeconds}.
     */
    boolean stormCloud(float boltPoints, float seconds, float paceSeconds, float radiusCells);
}
