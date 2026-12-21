package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * The parts every Aerie is cut from, and the measures of each tier, in cells: crystals of six flat faces, as ice grows,
 * drawn to a point; the hard rime Tier II grows at the foot; the finer point of Tier III; Tier IV's window, the Alarm's.
 * Each look builds its own body of them, so that a tier reads alike on all five.
 */
record AerieCut(int tier, double z, double k) {

    /** Ice grows in six faces. */
    static final int ICE_SIDES = 6;
    /** How high a geode's floor lies over the footing it is broken out of. */
    static final double CUP = 0.03;
    private static final int SIDES = WorkCut.GREAT_SIDES;
    /** A point ends this wide, so that its last faces still turn toward the light. */
    private static final double POINT = 0.003;

    private static final int LONG_FROM = 1;
    private static final int RIME_FROM = 2;
    private static final int FINE_FROM = 3;
    private static final int ALARM_FROM = 4;

    /** The rime's crystals stand round the foot at these bearings, in degrees, the front (+y) open for the gauge. */
    private static final double[] RIME_BEARINGS = {20, 150, 205, 270, 335};
    private static final double[] RIME_HIGH = {0.15, 0.17, 0.13, 0.19, 0.12};
    /** Tier IV's window: how wide its frame and its glass, and half its height, in cells. */
    private static final double WINDOW_FRAME = 0.062;
    private static final double WINDOW_GLASS = 0.034;
    private static final double WINDOW_HALF = 0.1;

    static AerieCut of(int tier) {
        return new AerieCut(tier, WorkFooting.top(tier), WorkFooting.thick(tier));
    }

    /** How much taller a look's spire stands at this tier: a long step at Tier I, then a little a tier. */
    double grown() {
        int tall = Math.min(this.tier, WorkPose.TIERS - 2);
        return this.tier >= LONG_FROM ? 0.3 + 0.08 * (tall - 1) : 0;
    }

    /** Whether its point is the fine one of Tier III. */
    boolean fine() {
        return this.tier >= FINE_FROM;
    }

    /** Whether it marks the Alarm. */
    boolean alarmed() {
        return this.tier >= ALARM_FROM;
    }

    /**
     * A crystal of {@code sides} faces from {@code foot}, leaning {@code lean} radians from upright toward
     * {@code bearing}, {@code r} wide, its shaft {@code shaft} long, then drawn to a point {@code length} long in
     * {@code point}: finer and longer from Tier III when it is {@code main}. Returns its tip.
     */
    BeingPoint crystal(BeingSketch b, BeingPoint foot, double lean, double bearing, double r, double shaft, double length,
            int sides, boolean main, Color color, Color point) {
        double ux = Math.sin(lean) * Math.cos(bearing);
        double uy = Math.sin(lean) * Math.sin(bearing);
        double uz = Math.cos(lean);
        BeingPoint shoulder = along(foot, ux, uy, uz, shaft);
        WorkCut.bar(b, foot, r, shoulder, r * 0.92, sides, color);
        if (!main || !fine()) {
            BeingPoint tip = along(shoulder, ux, uy, uz, length);
            WorkCut.bar(b, shoulder, r * 0.92, tip, POINT, sides, point);
            return tip;
        }
        BeingPoint neck = along(shoulder, ux, uy, uz, length * 0.5);
        BeingPoint tip = along(shoulder, ux, uy, uz, length * 1.9);
        WorkCut.bar(b, shoulder, r * 0.92, neck, r * 0.3, sides, point);
        WorkCut.bar(b, neck, r * 0.3, tip, POINT, sides, BeingPainter.mix(point, Color.WHITE, 0.4));
        return tip;
    }

    private static BeingPoint along(BeingPoint from, double ux, double uy, double uz, double far) {
        return new BeingPoint(from.x() + ux * far, from.y() + uy * far, from.z() + uz * far);
    }

    /**
     * Tier II's rime: hard crystals on the footing round the foot, {@code out} from the middle, in the look's own matter:
     * {@code color}, drawn to points of {@code point}.
     */
    void rime(BeingSketch b, double out, Color color, Color point) {
        if (this.tier < RIME_FROM) {
            return;
        }
        for (int i = 0; i < RIME_BEARINGS.length; i++) {
            double a = Math.toRadians(RIME_BEARINGS[i]);
            double h = RIME_HIGH[i] * this.k;
            BeingPoint foot = new BeingPoint(out * Math.cos(a), out * Math.sin(a), this.z);
            crystal(b, foot, Math.toRadians(14 + 8 * (i % 3)), a, 0.024 * this.k, h * 0.8, h * 0.75, ICE_SIDES, false,
                    color, point);
        }
    }

    /**
     * Tier IV's window up a mass whose face stands {@code wide} out toward the viewer at {@code at}: an arched pane of
     * {@code glass} in a frame of {@code frame}, alike on every look so that the tier reads alike; lit, the glass takes
     * the frame's light. Only Tier IV has it.
     */
    void window(BeingSketch b, double at, double wide, Color glass, Color frame) {
        if (!alarmed()) {
            return;
        }
        double[] normal = {0, 1, 0.05};
        b.mark(frame, WINDOW_FRAME * this.k, normal, 0, wide + 0.004, at - WINDOW_HALF, 0, wide + 0.004,
                at + WINDOW_HALF);
        double inner = WINDOW_HALF - (WINDOW_FRAME - WINDOW_GLASS) / 2 * this.k;
        b.mark(glass, WINDOW_GLASS * this.k, normal, 0, wide + 0.008, at - inner, 0, wide + 0.008, at + inner);
    }

    /**
     * A shell of rock broken open round a cup, seen from above: its wall rises in jagged breaks, low at the front and
     * high behind, lined inside in {@code lining}, its floor {@code floor}. Returns the height of the floor.
     */
    double geode(BeingSketch b, double r, double high, Color rock, Color lining, Color floor) {
        double[] corner = {0.2, 0.06, 0.08, 0.2, 0.3, 0.42, 0.36, 0.26};
        double[] middle = {0.12, 0.1, 0.12, 0.32, 0.2, 0.3, 0.46, 0.16};
        double z0 = this.z;
        double in = r * 0.78;
        double cup = z0 + CUP;

        List<double[]> plan = new ArrayList<>(SIDES);
        for (int i = 0; i < SIDES; i++) {
            double a = 2 * Math.PI * (i + 0.5) / SIDES;
            plan.add(new double[] {Math.cos(a), Math.sin(a)});
        }
        List<double[]> bottom = new ArrayList<>(SIDES);
        for (double[] p : plan) {
            bottom.add(new double[] {in * p[0], in * p[1], cup});
        }
        b.litFacet(floor, new BeingPoint(0, 0, z0 - 1), bottom);
        Color rim = BeingPainter.mix(rock, Color.WHITE, 0.12);
        for (int i = 0; i < SIDES; i++) {
            double[] p = plan.get(i);
            double[] q = plan.get((i + 1) % SIDES);
            double[] m = {(p[0] + q[0]) / 2, (p[1] + q[1]) / 2};
            double hp = corner[i] * high * this.k;
            double hq = corner[(i + 1) % SIDES] * high * this.k;
            double hm = middle[i] * high * this.k;
            b.flatFacet(lining, new BeingPoint(0, 0, z0 + 2), List.of(new double[] {in * p[0], in * p[1], cup},
                    new double[] {in * q[0], in * q[1], cup}, new double[] {in * q[0], in * q[1], z0 + hq},
                    new double[] {in * m[0], in * m[1], z0 + hm}, new double[] {in * p[0], in * p[1], z0 + hp}));
            b.flatFacet(rock, new BeingPoint(0, 0, z0 + 0.05), List.of(new double[] {r * p[0], r * p[1], z0},
                    new double[] {r * q[0], r * q[1], z0}, new double[] {r * q[0], r * q[1], z0 + hq},
                    new double[] {r * m[0] * 1.02, r * m[1] * 1.02, z0 + hm}, new double[] {r * p[0], r * p[1], z0 + hp}));
            b.flatFacet(rim, new BeingPoint(0, 0, z0 - 1), List.of(new double[] {r * p[0], r * p[1], z0 + hp},
                    new double[] {r * m[0] * 1.02, r * m[1] * 1.02, z0 + hm}, new double[] {in * m[0], in * m[1], z0 + hm},
                    new double[] {in * p[0], in * p[1], z0 + hp}));
            b.flatFacet(rim, new BeingPoint(0, 0, z0 - 1), List.of(new double[] {r * m[0] * 1.02, r * m[1] * 1.02, z0 + hm},
                    new double[] {r * q[0], r * q[1], z0 + hq}, new double[] {in * q[0], in * q[1], z0 + hq},
                    new double[] {in * m[0], in * m[1], z0 + hm}));
        }
        return cup;
    }
}
