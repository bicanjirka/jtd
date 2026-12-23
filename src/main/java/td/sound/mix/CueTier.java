package td.sound.mix;

/**
 * How much of a cue may be heard at once. Each tier has so many voices for a cue and so long a least gap between two of
 * its starts, in real time, since it is the ear that the crowd would tire. What the game's speed does to the crowd is
 * decided here alone.
 */
enum CueTier {
    /** What the player must not miss. */
    ALWAYS(1, 0.25, 0.25),
    /** The answer to what the player just did. */
    OWN_ACT(2, 0.04, 0.04),
    /** What the game tells now and then. */
    ANNOUNCE(1, 0.25, 0.25),
    /** What the fight does every few seconds. */
    CROWD_FEW(2, 0.12, 0.4),
    /** What the fight does many times a second. */
    CROWD_MANY(3, 0.07, 0.07),
    /** What goes on for as long as it is listed, however many have it. */
    LOOP(1, 0, 0);

    /** From above this many times the normal speed on, the crowd is thinned. */
    private static final double TOO_FAST_FOR_THE_CROWD = 8;

    private final int voices;
    private final int gap;
    private final int gapWhenThinned;

    CueTier(int voices, double gapSeconds, double thinnedGapSeconds) {
        this.voices = voices;
        this.gap = Sample.framesIn(gapSeconds);
        this.gapWhenThinned = Sample.framesIn(thinnedGapSeconds);
    }

    /** How many voices a cue of it may have at once. */
    int voices() {
        return this.voices;
    }

    /** The least gap between two starts of a cue at {@code speed} times the normal one, in frames. */
    int gapAt(double speed) {
        return speed > TOO_FAST_FOR_THE_CROWD ? this.gapWhenThinned : this.gap;
    }

    /** Whether a cue of it is heard at all at {@code speed} times the normal one. */
    boolean isHeardAt(double speed) {
        return this != CROWD_MANY || speed <= TOO_FAST_FOR_THE_CROWD;
    }

    /** Whether it is one of many that sound alike, which may be left out and are varied a little. */
    boolean isCrowd() {
        return this == CROWD_FEW || this == CROWD_MANY;
    }
}
