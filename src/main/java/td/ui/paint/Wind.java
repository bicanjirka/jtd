package td.ui.paint;

/**
 * The one wind on the board: a light breeze from the west, and a gust that crosses the board west to east now and then.
 * What streams (a ribbon, a flame, smoke, a flock) leans with it as the gust passes, so the board moves as one place
 * rather than each thing to its own clock.
 */
public final class Wind {

    /** How long one gust takes to come round again, in seconds. */
    private static final double PERIOD = 7;
    /** How fast a gust travels, in cells a second: one gust is on a board of usual width at a time. */
    private static final double SPEED = 4;
    /** How wide a gust is, in cells. */
    private static final double WIDTH = 3;
    /** How far the gust's front slants back down the board, in cells across a cell down. */
    private static final double SLANT = 0.3;
    private static final double BREEZE = 0.2;

    private Wind() {
    }

    /**
     * How far what streams at {@code x, y} (in cells from the board's top left) leans east at {@code seconds} on the wall
     * clock: -1 fully west, 1 fully east.
     */
    public static float at(float x, float y, double seconds) {
        double front = (seconds % PERIOD) * SPEED;
        double span = PERIOD * SPEED;
        double behind = ((front - (x - SLANT * y)) % span + span) % span;
        double off = Math.min(behind, span - behind);
        double gust = off >= WIDTH / 2 ? 0 : 0.5 * (1 + Math.cos(Math.PI * off / (WIDTH / 2)));
        return (float) Math.clamp(BREEZE + (1 - BREEZE) * gust, -1, 1);
    }
}
