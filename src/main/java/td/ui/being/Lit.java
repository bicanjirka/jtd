package td.ui.being;

/**
 * A being lit from one side: the rim toward a light that lies at bearing {@code bearingStep} of {@link #BEARINGS}, alone,
 * laid over the being's own picture.
 */
public record Lit(int bearingStep) implements Coat {

    /** How many bearings a light may lie at round a being: a light between two lights the nearer one's side. */
    public static final int BEARINGS = 8;

    /** The side lit by a light that lies {@code radians} from the being on the board, x right and y down. */
    public static Lit toward(double radians) {
        return new Lit(Math.floorMod(Math.round((float) (radians / (2 * Math.PI) * BEARINGS)), BEARINGS));
    }

    /** The bearing of the light, in radians on the board. */
    double towardRadians() {
        return this.bearingStep * 2 * Math.PI / BEARINGS;
    }

    @Override
    public float reach() {
        return 0f;
    }
}
