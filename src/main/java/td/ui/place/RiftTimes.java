package td.ui.place;

/**
 * How the energy under a rift moves: one spot of it that wanders under the whole ground, beating as it goes.
 */
final class RiftTimes {

    /** In seconds: a slow swing and a quicker one to each side, none a multiple of another, so that no way is gone twice. */
    private static final double ACROSS = 67;
    private static final double ACROSS_TOO = 29;
    private static final double DOWN = 53;
    private static final double DOWN_TOO = 23;
    private static final double BEAT = 1.5;

    private RiftTimes() {
    }

    /** How far across the ground the energy is at {@code seconds}, from 0 to 1. */
    static double across(double seconds) {
        return wandered(seconds / ACROSS, seconds / ACROSS_TOO);
    }

    /** How far down the ground it is then. */
    static double down(double seconds) {
        return wandered(seconds / DOWN + 0.3, seconds / DOWN_TOO);
    }

    private static double wandered(double slow, double quick) {
        return 0.5 + 0.3 * Math.sin(2 * Math.PI * slow) + 0.17 * Math.sin(2 * Math.PI * quick);
    }

    /** The beat of the ground {@code out} cells from its middle at {@code seconds}: it runs outward. */
    static double beat(double seconds, double out) {
        return 0.72 + 0.28 * Math.sin(2 * Math.PI * (seconds / BEAT - out * 0.22));
    }
}
