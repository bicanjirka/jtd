package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.render.SplashDraw;

import java.util.Optional;

/**
 * The water a body may stand in: the pond, and what a splash throws out of it. The rule wets them all at once, but no body
 * shows it before the swell is there.
 *
 * @param pond the pond's middle in board pixels
 * @param wide how far its water reaches to either side, and {@code tall} up and down
 * @param splash the water out of it now
 */
public record Drenching(Vec2 pond, double wide, double tall, Optional<SplashDraw> splash) {

    /** In seconds: how long the water takes to come over a body once it is there. */
    private static final double COMES_OVER = 0.12;
    /** In seconds: how long before it runs back it gathers round the feet of whom it takes. */
    private static final double GATHERS = 0.1;
    /** In cells: how much of its edge is too shallow to wade in. */
    private static final double SHALLOW = 0.6;
    /** The shares of its cells that the pond's water fills. */
    private static final double FILLS_WIDE = 0.85;
    private static final double FILLS_TALL = 0.76;
    private static final Drenching NONE = new Drenching(new Vec2(0, 0), 0, 0, Optional.empty());

    /** No water on the ground. */
    public static Drenching none() {
        return NONE;
    }

    /** A pond of {@code wide} by {@code tall} cells of {@code cell} pixels, lying still. */
    public static Drenching of(Vec2 pond, int wide, int tall, double cell) {
        return new Drenching(pond, wide * cell / 2 * FILLS_WIDE, tall * cell / 2 * FILLS_TALL, Optional.empty());
    }

    /** This with {@code water} thrown out of it. */
    public Drenching under(SplashDraw water) {
        return new Drenching(this.pond, this.wide, this.tall, Optional.of(water));
    }

    /** How far a splash has come over a body at {@code x, y}, 0 to 1: all over whom none reaches any more. */
    float share(double x, double y) {
        if (this.splash.isEmpty() || this.splash.get().seconds() > SplashDraw.RUNS + COMES_OVER) {
            return 1f;
        }
        SplashDraw water = this.splash.get();
        return (float) Easing.inOut((water.seconds() - water.reachedAt(this.out(water, x, y))) / COMES_OVER);
    }

    /** How deep a body at {@code x, y} stands in water, 0 on the ground to 1 as deep as it wades. */
    float depth(double x, double y) {
        double still = this.wide <= 0 ? 0 : 1 - Easing.inOut(0.85, 1.15, Math.hypot((x - this.pond.x()) / this.wide, (y - this.pond.y()) / this.tall));
        if (this.splash.isEmpty() || this.splash.get().seconds() >= this.splash.get().home()) {
            return (float) still;
        }
        SplashDraw water = this.splash.get();
        double gathered = Easing.inOut(water.ebbs() - GATHERS, water.ebbs() + GATHERS, water.seconds());
        return (float) Math.max(still, gathered * Easing.inOut(-SHALLOW, 0, water.edge() - this.out(water, x, y)));
    }

    /** How far from its middle {@code x, y} is, in cells. */
    private double out(SplashDraw water, double x, double y) {
        return Math.hypot(x - water.x(), y - water.y()) / water.cell();
    }
}
