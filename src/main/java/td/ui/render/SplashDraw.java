package td.ui.render;

/**
 * A pond leaping over its banks, its middle at {@code x, y} in board pixels and its cells {@code wide} by {@code tall},
 * {@code seconds} after it was made to.
 *
 * @param lies   whether this is the water on the ground and the bank it bares, rather than what is thrown up
 * @param radius how far it wets, in board pixels
 * @param ebbs   in seconds: when its water starts to run back
 * @param home   in seconds: when it is in the pond again, with whom it has taken along
 */
public record SplashDraw(boolean lies, float x, float y, int wide, int tall, float radius, float seconds, float ebbs, float home, int seed,
                         float cell) implements LevelSpellDraw {

    /** In seconds: how long the swell runs to its reach. */
    public static final double RUNS = 0.32;
    /** In cells: how far from its middle the water stands once it is home. */
    private static final double HOME = 1;

    /** How far it wets, in cells. */
    public double reach() {
        return this.radius / this.cell;
    }

    /** In seconds: when its swell is {@code out} from its middle, in cells. */
    public double reachedAt(double out) {
        return RUNS * (1 - Math.sqrt(1 - Math.clamp((out - 1) / (this.reach() - 1), 0, 1)));
    }

    /** How far its water has run back, 0 to 1. */
    public double back() {
        double share = Math.clamp((this.seconds - this.ebbs) / (this.home - this.ebbs), 0, 1);
        return share * share * (3 - 2 * share);
    }

    /** How far from its middle the edge of the water running back is, in cells. */
    public double edge() {
        return HOME + (this.reach() - HOME) * (1 - this.back());
    }

    /** What is thrown up over this water. */
    public SplashDraw thrown() {
        return new SplashDraw(false, this.x, this.y, this.wide, this.tall, this.radius, this.seconds, this.ebbs, this.home, this.seed, this.cell);
    }
}
