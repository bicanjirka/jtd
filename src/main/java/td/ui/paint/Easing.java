package td.ui.paint;

/**
 * The board's easing curves. Every timed visual shapes its 0..1 progress through these, so a moment on one tower moves
 * like a moment on any other. Each clamps its input, so a progress a little past its end stays at the end.
 */
public final class Easing {

    /** How many radii a growing mark walks from nothing to its full size. */
    private static final int GROWTH_STEPS = 8;

    private Easing() {
    }

    /** {@code share} of a growth held to one of a few steps, so what grows walks few kept pictures. */
    public static double stepped(double share) {
        return Math.round(Math.clamp(share, 0, 1) * GROWTH_STEPS) / (double) GROWTH_STEPS;
    }

    public static double clamp01(double t) {
        return Math.clamp(t, 0, 1);
    }

    /** Starts fast and settles: what is thrown or released. */
    public static double out(double t) {
        double s = 1 - clamp01(t);
        return 1 - s * s;
    }

    /** Starts and ends slowly: what is moved on purpose. */
    public static double inOut(double t) {
        double s = clamp01(t);
        return s * s * (3 - 2 * s);
    }

    /** 0 below {@code from}, 1 above {@code to}, {@link #inOut} between. */
    public static double inOut(double from, double to, double t) {
        return inOut((t - from) / (to - from));
    }
}
