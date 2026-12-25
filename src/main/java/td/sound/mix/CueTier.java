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
    /** What a voice of the crowd is heard for at least, or half its length if that is less. */
    private static final int CROWD_HEARD_FRAMES = Sample.framesIn(0.25);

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

    /** The part of the mix a cue of it is on, where its row names no other. */
    SoundBus bus() {
        return switch (this) {
            case ALWAYS, ANNOUNCE -> SoundBus.SIGNALS;
            case OWN_ACT -> SoundBus.OWN;
            case CROWD_FEW, CROWD_MANY, LOOP -> SoundBus.EFFECTS;
        };
    }

    /** Whether a cue of it is heard more seldom at {@code speed} times the normal one. */
    boolean isThinnedAt(double speed) {
        return this.isCrowd() && speed > TOO_FAST_FOR_THE_CROWD;
    }

    /** The least gap between two starts of a cue at {@code speed} times the normal one, in frames. */
    int gapAt(double speed) {
        return this.isThinnedAt(speed) ? this.gapWhenThinned : this.gap;
    }

    /** Whether a cue of it is heard at all at {@code speed} times the normal one. */
    boolean isHeardAt(double speed) {
        return this != CROWD_MANY || !this.isThinnedAt(speed);
    }

    /** Whether it is one of many that sound alike, which may be left out and are varied a little. */
    boolean isCrowd() {
        return this == CROWD_FEW || this == CROWD_MANY;
    }

    /** Whether each start of a cue of it is answered: by a voice of its own, or by the one it falls together with. */
    boolean isNeverDropped() {
        return this == ALWAYS || this == OWN_ACT;
    }

    /** Whether a start inside the gap begins once the gap is over. */
    boolean waitsOutItsGap() {
        return this == ALWAYS;
    }

    /** Whether music and ambience give way to it. */
    boolean isCalling() {
        return this == ALWAYS || this == ANNOUNCE;
    }

    /** Whether a voice of it that has played {@code played} of its {@code length} frames makes room for a newer one of its cue. */
    boolean givesWayAfter(long played, int length) {
        return switch (this) {
            case ALWAYS, OWN_ACT, LOOP -> true;
            case CROWD_FEW, CROWD_MANY -> played >= Math.min(CROWD_HEARD_FRAMES, length / 2);
            case ANNOUNCE -> false;
        };
    }
}
