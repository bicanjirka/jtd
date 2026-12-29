package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.render.SplashDraw;

/**
 * How far a splash has soaked whom it wet: the rule wets them all at once, but no body shows it before the swell is there.
 *
 * @param at      the splash's middle, and how far it wets, in board pixels
 * @param seconds since it was made
 */
public record Drenching(Vec2 at, double radius, double cell, double seconds) {

    /** In seconds: how long the water takes to come over a body once it is there. */
    private static final double COMES_OVER = 0.12;
    private static final Drenching NONE = new Drenching(new Vec2(0, 0), 0, 1, Double.MAX_VALUE);

    /** No splash runs: who is wet has been for long. */
    public static Drenching none() {
        return NONE;
    }

    /** How wet a body at {@code x, y} shows, 0 to 1. */
    float share(double x, double y) {
        if (this.seconds > SplashDraw.RUNS + COMES_OVER) {
            return 1f;
        }
        double out = Math.hypot(x - this.at.x(), y - this.at.y()) / this.cell;
        return (float) Easing.inOut((this.seconds - SplashDraw.reachedAt(out, this.radius / this.cell)) / COMES_OVER);
    }
}
