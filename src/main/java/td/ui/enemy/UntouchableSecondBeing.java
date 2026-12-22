package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.List;

/**
 * A double of its boss: the same duellist cut out of one dark rose, drawn taller than it stands, since the eye looks
 * down on it, so that its wide hat, the cape over one shoulder and the blade in its hand tell a person at a few pixels.
 * Only its hat's band and its blade are lit, its cape's edge half as much, and none of them white: that is the boss's own.
 */
final class UntouchableSecondBeing {

    private static final Color COAT = new Color(0x7E2A4C);
    private static final Color CAPE = new Color(0x98365E);
    private static final Color FOLD = new Color(0x6B2140);
    private static final Color EDGE = new Color(0xC4567F);
    private static final Color BOOT = new Color(0x511832);
    private static final Color HAT = new Color(0x3A1024);
    private static final Color MASK = new Color(0xD98BA6);
    private static final Color LIT = new Color(0xFF86AC);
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
        Stance stance = STANCES[UntouchablePoses.stanceOf(pose.body())];
        double lean = stance.lean();
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        boolean walks = UntouchablePoses.walks(pose.body());
        Foot left = walks ? Foot.walking(pose.gait()) : new Foot(stance.stride(), 0);
        Foot right = walks ? Foot.walking(pose.gait() + 0.5) : new Foot(-stance.stride(), 0);
        leg(b, bones, left, 0.22);
        leg(b, bones, right, -0.22);
        double[] hand = stance.blade().hand();
        double[] point = stance.blade().point();
        double side = Math.signum(stance.cape());
        double hangs = Math.signum(hand[1]);
        cape(b, lean, stance.cape());
        b.flow(lean * 0.4, 0, HIP, 0.27, lean, 0, SHOULDER, 0.4, COAT)
                .flow(lean, 0.32 * hangs, SHOULDER, 0.17, hand[0], hand[1], hand[2], 0.09, COAT)
                .flow(hand[0], hand[1], hand[2], 0.1, point[0], point[1], point[2], 0.03, LIT);
        hat(b, lean, -0.22 * side);
        bones.skull(lean + 0.04, 0, HEAD - 0.05, 0.32).cage(0.34, 0.2, lean, 0, SHOULDER, lean * 0.4, 0, HIP + 0.1)
                .bone(0.1, 0, -0.18, HIP, 0, 0.18, HIP).bone(0.1, lean, 0.3 * Math.signum(hand[1]), SHOULDER, hand[0], hand[1], hand[2])
                .hand(hand[0], hand[1], hand[2], 0.2, 0).bone(0.1, lean, -0.3 * Math.signum(hand[1]), SHOULDER, lean - 0.45, stance.cape() * 0.7, 2.1);
        return b.bones(bones.done()).shadow(0.5).done();
    }

    private static void leg(BeingSketch b, BoneSketch bones, Foot foot, double aside) {
        double sole = 0.1 + foot.lifted();
        b.flow(0, aside * 0.5, HIP, 0.24, foot.kneeAhead(), aside, foot.kneeUp(), 0.15, BOOT)
                .flow(foot.kneeAhead(), aside, foot.kneeUp(), 0.17, foot.ahead(), aside, sole, 0.09, BOOT)
                .flow(foot.ahead() - 0.08, aside, sole, 0.12, foot.ahead() + 0.36, aside, sole - 0.02, 0.05, BOOT);
        bones.bone(0.11, 0, aside * 0.5, HIP, foot.kneeAhead(), aside, foot.kneeUp(), foot.ahead(), aside, 0.12 + foot.lifted());
    }

    /** Its cape from its shoulders down {@code flies} aside and behind it: two flat panels that meet in a fold, the outer edge lit. */
    private static void cape(BeingSketch b, double lean, double flies) {
        double side = Math.signum(flies);
        double[] neck = {lean - 0.1, -0.2 * side, SHOULDER + 0.2};
        double[] shoulder = {lean, 0.46 * side, SHOULDER + 0.05};
        double[] fold = {lean - 1.05, 0.55 * flies, 0.75};
        double[] tip = {lean - 0.85, 1.35 * flies, 1.15};
        double[] hem = {lean - 0.75, -0.15 * flies, 1};
        for (int from = -1; from <= 1; from += 2) {
            // Seen from before and from behind alike.
            b.facet(CAPE, true, lean + 9 * from, 0, 2 + from, List.of(neck, shoulder, tip, fold))
                    .facet(FOLD, true, lean + 9 * from, 0, 2 + from, List.of(neck, fold, hem));
        }
        b.flow(shoulder[0], shoulder[1], shoulder[2], 0.05, tip[0], tip[1], tip[2], 0.03, EDGE);
    }

    /** Its head under a brim that lies level to the eye whichever way it faces, as a hat's edge does from the side. */
    private static void hat(BeingSketch b, double x, double tilt) {
        b.lamp(x, 0, HEAD, 0.33, MASK)
                .uprightBeam(x - 0.8, 0, HEAD + 0.5 - tilt, x + 0.8, 0, HEAD + 0.5 + tilt, 0.13, HAT)
                .flow(x, 0, HEAD + 0.75, 0.36, x, 0, HEAD + 1.35, 0.25, HAT)
                .uprightBeam(x - 0.3, 0, HEAD + 1.08 - tilt * 0.4, x + 0.3, 0, HEAD + 1.08 + tilt * 0.4, 0.09, LIT)
                .flow(x - 0.1, 0, HEAD + 0.8, 0.12, x - 0.85, 0.35, HEAD + 1.7, 0.03, LIT);
    }
}
