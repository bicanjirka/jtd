package td.ui.paint;

/**
 * When each step comes as a rift takes back the boss that came through it: all by one clock, in seconds from the kill, so
 * that the boss, its stones, the crust that breaks round the mouth and the ground that turns behind them keep together,
 * and with the music and the sound of its fall, which are written to the same times.
 */
public final class RiftFall {

    /** How long all of it takes, for which the game stands still. */
    public static final double LASTS = 7.2;
    /** How many of its stones the rift leaves out, each to be dragged into the mouth. */
    public static final int STONES = 3;
    /** When the rift that takes the boss is gone; it falls shut a little before. */
    private static final double TAKEN_BY = 3.0;
    /** How long its stones take to fly out as it is killed. */
    private static final double FLIES_OUT = 1.0;
    /** The crust round the mouth: it cracks as the rift falls shut, drops, grows again behind the last stone and sinks into the ground. */
    private static final double CRACKS_FROM = 2.7;
    private static final double CRACKS = 0.7;
    private static final double DROPS_FROM = 3.0;
    private static final double DROPS = 3.0;
    private static final double GROWS_FROM = 6.0;
    private static final double GROWS = 1.0;
    private static final double SINKS_FROM = 6.7;
    /** When each stone is swallowed, where a drag of the sound ends, and how long its drag there takes. */
    private static final double[] SWALLOWED_AT = {4.2, 5.1, 6.0};
    private static final double DRAG = 1.5;
    /** How far out the ground has turned once each stone's wave has run, and how long that runs. */
    private static final double[] TURNED_TO = {0.16, 0.4, 1};
    private static final double[] TURNS = {0.75, 0.75, 1.1};
    /** How long the light in the cracks takes to turn with a stone. */
    private static final double LIGHT_TURNS = 0.3;
    /** The ground that is to spread is asked for this long, so that it lies ready; the dark of the fight has lifted by then. */
    private static final double GROUND_COMES_AT = 3.85;
    /** The rent that stays opens under the new crust. */
    private static final double TEARS_FROM = 6.2;
    private static final double TEARS = 0.8;

    private RiftFall() {
    }

    /** How far through taking the boss the rift is, 0 to 1. */
    public static double taken(double seconds) {
        return Easing.clamp01(seconds / TAKEN_BY);
    }

    /** How far out the stones it leaves have flown, 0 to 1. */
    public static double flownOut(double seconds) {
        return Easing.out(seconds / FLIES_OUT);
    }

    /** How far the crust round the mouth has cracked, 0 to 1. */
    public static double cracked(double seconds) {
        return Easing.clamp01((seconds - CRACKS_FROM) / CRACKS);
    }

    /** How far it has dropped, 0 to 1. */
    public static double dropped(double seconds) {
        return Easing.clamp01((seconds - DROPS_FROM) / DROPS);
    }

    /** How far new crust has grown over the hole, 0 to 1. */
    public static double grown(double seconds) {
        return Easing.clamp01((seconds - GROWS_FROM) / GROWS);
    }

    /** How far that has sunk back into the ground, 0 to 1. */
    public static double sunk(double seconds) {
        return Easing.clamp01((seconds - SINKS_FROM) / (LASTS - SINKS_FROM));
    }

    /** How far stone {@code stone} is on its way into the mouth, 0 to 1. */
    public static double dragged(int stone, double seconds) {
        return Easing.clamp01((seconds - SWALLOWED_AT[stone] + DRAG) / DRAG);
    }

    /** How long ago it was swallowed; negative before it is. */
    public static double sinceSwallowed(int stone, double seconds) {
        return seconds - SWALLOWED_AT[stone];
    }

    /** How far the light in the cracks has turned from the boss's to the opened ground's, 0 to 1: a step with each stone. */
    public static double lightTurned(double seconds) {
        double turned = 0;
        for (int stone = 0; stone < STONES; stone++) {
            turned += Easing.inOut(sinceSwallowed(stone, seconds) / LIGHT_TURNS) / STONES;
        }
        return turned;
    }

    /** Whether the ground it opens is asked for yet. */
    public static boolean isGroundDue(double seconds) {
        return seconds >= GROUND_COMES_AT;
    }

    /** How far that has spread over the one before, 0 to 1: a wave farther out with each stone. */
    public static double spread(double seconds) {
        double spread = 0;
        for (int stone = 0; stone < STONES; stone++) {
            double before = stone == 0 ? 0 : TURNED_TO[stone - 1];
            spread += (TURNED_TO[stone] - before) * Easing.clamp01(sinceSwallowed(stone, seconds) / TURNS[stone]);
        }
        return spread;
    }

    /** How far the rent that stays has opened, 0 to 1. */
    public static double torn(double seconds) {
        return Easing.inOut((seconds - TEARS_FROM) / TEARS);
    }

    /** How long ago the ground began to break open; negative before it does. */
    public static double sinceOpening(double seconds) {
        return seconds - CRACKS_FROM;
    }
}
