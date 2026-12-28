package td.ui.paint;

/** How far a ground that sweeps in over another has come, in cells, for the sweep itself and for what runs along its front. */
public final class SweepReach {

    /** How wide its soft edge is. */
    public static final double EDGE = 4.5;

    private SweepReach() {
    }

    /** Where its edge ends {@code swept} of the way over a board whose farthest corner lies {@code farthest} from where it began. */
    public static double of(double swept, double farthest) {
        return (farthest + EDGE) * Easing.out(swept);
    }

    /** How much of it lies over the ground {@code away} from where it began then: 0 before its edge, 1 behind it. */
    public static double share(double swept, double farthest, double away) {
        return Easing.inOut((of(swept, farthest) - away) / EDGE);
    }

    /** The middle of its edge then. */
    public static double front(double swept, double farthest) {
        return of(swept, farthest) - EDGE / 2;
    }
}
