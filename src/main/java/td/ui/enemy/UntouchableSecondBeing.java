package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;

import java.awt.Color;

/**
 * A double of the Untouchable: the same duellist drawn taller than it stands, since the eye looks down on it, so that
 * its head, its wide hat, the cape over one shoulder and the blade in its hand tell a person at a few pixels.
 */
final class UntouchableSecondBeing {

    private static final Color COAT = new Color(0xA63A62);
    private static final Color CAPE = new Color(0xD65C82);
    private static final Color BOOT = new Color(0x571B38);
    private static final Color HAT = new Color(0x35101F);
    private static final Color BAND = new Color(0xFF9DBB);
    private static final Color MASK = new Color(0xFBEBF0);
    private static final Color STEEL = new Color(0xFFE6EE);
    private static final double HIP = 1.9;
    private static final double SHOULDER = 3.5;
    private static final double HEAD = 4.35;
    /** How far ahead of it and behind it a step reaches: what it walks while a foot stands. */
    private static final double STEP = 0.6;

    /**
     * How one stands.
     *
     * @param stride how far apart its feet are where it stands
     * @param lean   how far forward its shoulders are
     * @param cape   the side its cape hangs on, and how far out it flies
     * @param blade  where its sword is
     */
    private record Stance(double stride, double lean, double cape, Blade blade) {
    }

    /** A sword from the hand that holds it to its point. */
    private record Blade(double[] hand, double[] point) {
    }

    /** Where a foot is: how far ahead of the hip, and how far off the ground. */
    private record Foot(double ahead, double lifted) {

        /** One {@code gait} of the way through its stride: it stays on the ground it was set on, then swings on to the next. */
        static Foot walking(double gait) {
            double half = 2 * (gait % 1);
            return half < 1 ? new Foot(STEP * (1 - 2 * half), 0)
                    : new Foot(STEP * (2 * half - 3), 0.45 * Math.sin(Math.PI * (half - 1)));
        }

        double kneeAhead() {
            return this.ahead * 0.65 + this.lifted * 0.4;
        }

        double kneeUp() {
            return HIP * 0.5 + this.lifted * 0.4;
        }
    }

    private static final Stance[] STANCES = {
        new Stance(0.5, 0.1, -0.9, new Blade(new double[] {0.75, 0.35, 3.2}, new double[] {2.5, 0.6, 4.0})),
        new Stance(0.35, -0.1, 1.0, new Blade(new double[] {0.35, -0.55, 4.4}, new double[] {1.0, -1.0, 7.4})),
        new Stance(0.6, 0.2, 0.8, new Blade(new double[] {0.6, -0.65, 2.4}, new double[] {1.5, -2.1, 1.4})),
        new Stance(0.3, 0, -1.1, new Blade(new double[] {0.5, 0.85, 3.3}, new double[] {0.9, 2.3, 5.6})),
        new Stance(0.55, -0.15, 0.9, new Blade(new double[] {-0.4, -0.7, 3.8}, new double[] {-2.0, -1.5, 5.0})),
        new Stance(1.1, 0.75, -1.0, new Blade(new double[] {1.7, 0.2, 3.0}, new double[] {3.9, 0.2, 3.2}))};

    private UntouchableSecondBeing() {
    }

    static Being drawn(BeingPose pose) {
        Stance stance = STANCES[UntouchablePoses.stanceOf(pose.phase())];
        double lean = stance.lean();
        BeingSketch b = new BeingSketch();
        boolean walks = UntouchablePoses.walks(pose.phase());
        Foot left = walks ? Foot.walking(pose.gait()) : new Foot(stance.stride(), 0);
        Foot right = walks ? Foot.walking(pose.gait() + 0.5) : new Foot(-stance.stride(), 0);
        leg(b, left, 0.22);
        leg(b, right, -0.22);
        double[] hand = stance.blade().hand();
        double[] point = stance.blade().point();
        double side = Math.signum(stance.cape());
        b.limb(lean * 0.8 - 0.15, 0.2 * side, SHOULDER, 0.24, lean - 0.75, stance.cape(), 1, 0.4, CAPE)
                .limb(lean * 0.4, 0, HIP, 0.3, lean, 0, SHOULDER, 0.34, COAT)
                .limb(lean, 0.3 * Math.signum(hand[1]), SHOULDER, 0.15, hand[0], hand[1], hand[2], 0.12, COAT)
                .flow(hand[0], hand[1], hand[2], 0.11, point[0], point[1], point[2], 0.03, STEEL);
        hat(b, lean, -0.22 * side);
        BoneSketch bones = new BoneSketch().skull(lean + 0.04, 0, HEAD - 0.05, 0.32).cage(0.34, 0.2, lean, 0, SHOULDER, lean * 0.4, 0, HIP + 0.1)
                .bone(0.1, 0, -0.18, HIP, 0, 0.18, HIP).bone(0.1, lean, 0.3 * Math.signum(hand[1]), SHOULDER, hand[0], hand[1], hand[2])
                .hand(hand[0], hand[1], hand[2], 0.2, 0).bone(0.1, lean, -0.3 * Math.signum(hand[1]), SHOULDER, lean - 0.45, stance.cape() * 0.7, 2.1);
        legBone(bones, left, 0.22);
        legBone(bones, right, -0.22);
        return b.bones(bones.done()).shadow(0.5).done();
    }

    private static void leg(BeingSketch b, Foot foot, double aside) {
        b.limb(0, aside * 0.5, HIP, 0.18, foot.kneeAhead(), aside, foot.kneeUp(), 0.14, BOOT)
                .limb(foot.kneeAhead(), aside, foot.kneeUp(), 0.14, foot.ahead(), aside, 0.12 + foot.lifted(), 0.15, BOOT);
    }

    private static void legBone(BoneSketch bones, Foot foot, double aside) {
        bones.bone(0.11, 0, aside * 0.5, HIP, foot.kneeAhead(), aside, foot.kneeUp(), foot.ahead(), aside, 0.12 + foot.lifted());
    }

    /** Its head under a brim that lies level to the eye whichever way it faces, as a hat's edge does from the side. */
    private static void hat(BeingSketch b, double x, double tilt) {
        b.ball(x, 0, HEAD, 0.34, MASK)
                .uprightBeam(x - 0.72, 0.1, HEAD + 0.55 - tilt, x + 0.72, 0.1, HEAD + 0.55 + tilt, 0.13, HAT)
                .limb(x, 0, HEAD + 0.75, 0.34, x - 0.05, 0, HEAD + 1.3, 0.24, HAT)
                .flow(x - 0.1, 0, HEAD + 1, 0.12, x - 0.85, 0.35, HEAD + 2, 0.03, BAND);
    }
}
