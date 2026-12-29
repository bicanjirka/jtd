package td.ui.render;

/**
 * A pond leaping over its banks, its middle at {@code x, y} in board pixels and its cells {@code wide} by {@code tall},
 * {@code seconds} after it was made to.
 *
 * @param lies   whether this is the water on the ground and the bank it bares, rather than what is thrown up
 * @param radius how far it wets, in board pixels
 */
public record SplashDraw(boolean lies, float x, float y, int wide, int tall, float radius, float seconds, int seed, float cell)
        implements LevelSpellDraw {

    /** In seconds: how long the swell runs to its reach. */
    public static final double RUNS = 0.32;

    /** In seconds: when the swell of a splash that reaches {@code reach} is {@code out} from its middle, both in cells. */
    public static double reachedAt(double out, double reach) {
        return RUNS * (1 - Math.sqrt(1 - Math.clamp((out - 1) / (reach - 1), 0, 1)));
    }

    /** What is thrown up over this water. */
    public SplashDraw thrown() {
        return new SplashDraw(false, this.x, this.y, this.wide, this.tall, this.radius, this.seconds, this.seed, this.cell);
    }
}
