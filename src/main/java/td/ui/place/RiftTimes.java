package td.ui.place;

import td.ui.paint.Easing;

/**
 * How the energy under a rift moves: one spot of it that wanders under the whole ground, beating as it goes, and the tear
 * that opens once the round that broke the ground is over.
 */
final class RiftTimes {

    /** In seconds: a slow swing and a quicker one to each side, none a multiple of another, so that no way is gone twice. */
    private static final double ACROSS = 67;
    private static final double ACROSS_TOO = 29;
    private static final double DOWN = 53;
    private static final double DOWN_TOO = 23;
    private static final double BEAT = 1.5;
    /** In seconds: what the fallen boss leaves is dragged into the tear and lands there first. */
    private static final double TEARS_AFTER = 6.2;
    /** In seconds: how long it takes to open. */
    static final double TEARS = 1.8;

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

    /** How long ago the tear began to open {@code since} seconds after the round that opened the ground was over; negative before it does. */
    static double tears(double since) {
        return since - TEARS_AFTER;
    }

    /** How far it stands open then. */
    static double torn(double since) {
        return Easing.inOut(tears(since) / TEARS);
    }
}
