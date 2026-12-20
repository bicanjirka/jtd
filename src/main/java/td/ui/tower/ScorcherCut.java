package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.render.TowerCue;

import java.awt.Color;
import java.util.List;

/**
 * A Scorcher's one gun and the measures its body is built on, in cells: how high its footing stands, how thick Tier IV
 * makes its masses, how much the tier grows it, how high the gun rides, how far out its tip lies and how far it drops
 * there as it aims up the screen. The gun lies along {@code +x} and is measured along it, across it and up from its
 * middle. Each tier changes one part: a copper ring at the nozzle, a thicker hose, a bigger body, a second ring.
 */
record ScorcherCut(int tier, double z, double k, double g, double h, double tip, double drop, boolean wide) {

    static final Color GUN = MortarWorks.GUN;
    static final Color GUN_DARK = new Color(0x353a47);
    static final Color STEEL = MortarWorks.STEEL;
    private static final Color COPPER = new Color(0xb86c40);
    private static final Color HOSE = new Color(0x4a3a34);

    private static final int FIRST_RING = 1;
    private static final int THICK_HOSE = 2;
    /** The tier whose bigger tank, or bigger captive, its body grows by. */
    static final int BIG = 3;
    private static final int SECOND_RING = 4;

    private static final double SHORT = 0.47;
    private static final double LONG = 0.6;
    private static final double BREECH = -0.09;
    private static final double PIPE = 0.05;
    private static final double MOUTH = 0.1;

    static ScorcherCut of(int tier, boolean longNozzle, boolean wide, int north) {
        double g = 1 + 0.06 * Math.min(tier, WorkPose.TIERS - 2);
        double z = WorkFooting.top(tier);
        double up = north / (double) (ScorcherPoses.NORTH_STEPS - 1);
        return new ScorcherCut(tier, z, WorkFooting.thick(tier), g, z + (0.68 + (tier >= BIG ? 0.08 : 0)) * g,
                (longNozzle ? LONG : SHORT) * (1 - 0.3 * up), 0.06 * up, wide);
    }

    static ScorcherCut of(WorkPose pose, int north) {
        return of(pose.tier(), pose.has(TowerCue.LONG_BARREL), pose.has(TowerCue.WIDE_NOZZLE), north);
    }

    /** Whether its body is the bigger one of Tier III and IV. */
    boolean big() {
        return this.tier >= BIG;
    }

    /** How wide {@code r} is at its tier. */
    double wide(double r) {
        return r * this.g * this.k;
    }

    /** The point {@code along} the gun, {@code across} it to its right and {@code up} from its middle. */
    BeingPoint at(double along, double across, double up) {
        return new BeingPoint(along * this.g, wide(across), this.h + wide(up) - this.drop * Math.max(0, along) / this.tip);
    }

    /** Where the stream leaves the gun. */
    BeingPoint muzzle() {
        return at(this.tip, 0, 0);
    }

    WorkAnchors anchors() {
        BeingPoint muzzle = muzzle();
        return WorkAnchors.topped(this.h + wide(0.1)).withMuzzle(muzzle.x(), muzzle.z(), this.h);
    }

    /** The gun from its breech to its mouth, laid over what {@code b} holds: a dark pipe, its rings, and a steel mouth, round or a flat fan. */
    Being gun(BeingSketch b) {
        WorkCut.steadyBar(b, at(BREECH, 0, 0), wide(0.07), at(PIPE, 0, 0), wide(0.07), WorkCut.GREAT_SIDES, GUN);
        WorkCut.steadyBar(b, at(PIPE, 0, 0), wide(0.042), at(this.tip - MOUTH, 0, 0), wide(0.04), WorkCut.GREAT_SIDES,
                GUN_DARK);
        if (this.tier >= FIRST_RING) {
            ring(b, this.tip - MOUTH - 0.07);
        }
        if (this.tier >= SECOND_RING) {
            ring(b, this.tip - MOUTH - 0.17);
        }
        if (this.wide) {
            fan(b);
        } else {
            WorkCut.steadyBar(b, at(this.tip - MOUTH, 0, 0), wide(0.048), at(this.tip, 0, 0), wide(0.075),
                    WorkCut.GREAT_SIDES, STEEL);
            WorkCut.cap(b, at(0, 0, 0), at(this.tip, 0, 0), wide(0.052), 0.004, WorkCut.GREAT_SIDES, MortarWorks.BORE);
        }
        return WorkFooting.finished(b);
    }

    private void ring(BeingSketch b, double along) {
        WorkCut.steadyBar(b, at(along, 0, 0), wide(0.068), at(along + 0.04, 0, 0), wide(0.068), WorkCut.GREAT_SIDES,
                COPPER);
    }

    /** A flat fan of a mouth, flaring from the pipe to its slot. */
    private void fan(BeingSketch b) {
        double from = this.tip - MOUTH - 0.03;
        double[][] spread = {{0.042, 0.04}, {0.1, 0.022}};
        List<double[]> top = List.of(p(from, -spread[0][0], spread[0][1]), p(from, spread[0][0], spread[0][1]),
                p(this.tip, spread[1][0], spread[1][1]), p(this.tip, -spread[1][0], spread[1][1]));
        List<double[]> under = List.of(p(from, -spread[0][0], -spread[0][1]), p(this.tip, -spread[1][0], -spread[1][1]),
                p(this.tip, spread[1][0], -spread[1][1]), p(from, spread[0][0], -spread[0][1]));
        BeingPoint middle = at(this.tip - MOUTH / 2, 0, 0);
        b.litFacet(STEEL, middle, top);
        b.flatFacet(STEEL, middle, under);
        for (int side = -1; side <= 1; side += 2) {
            b.flatFacet(STEEL, middle, List.of(p(from, side * spread[0][0], spread[0][1]), p(this.tip, side * spread[1][0], spread[1][1]),
                    p(this.tip, side * spread[1][0], -spread[1][1]), p(from, side * spread[0][0], -spread[0][1])));
        }
        b.facet(MortarWorks.BORE, true, middle.x(), middle.y(), middle.z(), List.of(p(this.tip + 0.002, -spread[1][0] * 0.85, spread[1][1] * 0.4),
                p(this.tip + 0.002, spread[1][0] * 0.85, spread[1][1] * 0.4), p(this.tip + 0.002, spread[1][0] * 0.85, -spread[1][1] * 0.4),
                p(this.tip + 0.002, -spread[1][0] * 0.85, -spread[1][1] * 0.4)));
    }

    private double[] p(double along, double across, double up) {
        BeingPoint point = at(along, across, up);
        return new double[] {point.x(), point.y(), point.z()};
    }

    /** The mount the gun turns on, from {@code from} up, and the hose from {@code hose} on the body to the mount's right. */
    void mount(BeingSketch b, double from, BeingPoint hose) {
        double ring = this.h - wide(0.07);
        WorkCut.post(b, 0, 0, from, wide(0.08), ring - 0.03, wide(0.075), WorkCut.GREAT_SIDES, GUN_DARK);
        WorkCut.post(b, 0, 0, ring - 0.03, wide(0.115), ring + 0.005, wide(0.105), WorkCut.GREAT_SIDES, GUN);
        double r = this.tier >= THICK_HOSE ? 0.045 : 0.018;
        BeingPoint end = new BeingPoint(wide(0.07), wide(0.06), ring - 0.05);
        BeingPoint bend = new BeingPoint(Math.max(hose.x(), end.x()) + wide(0.07), (hose.y() + end.y()) / 2, (hose.z() + end.z()) / 2);
        BeingPoint last = hose;
        int lengths = 10;
        for (int i = 1; i <= lengths; i++) {
            double t = i / (double) lengths;
            BeingPoint next = bezier(hose, bend, end, t);
            WorkCut.steadySides(b, last, wide(r), next, wide(r), WorkCut.GREAT_SIDES, HOSE);
            last = next;
        }
    }

    private static BeingPoint bezier(BeingPoint a, BeingPoint c, BeingPoint e, double t) {
        double u = 1 - t;
        return new BeingPoint(u * u * a.x() + 2 * u * t * c.x() + t * t * e.x(), u * u * a.y() + 2 * u * t * c.y() + t * t * e.y(),
                u * u * a.z() + 2 * u * t * c.z() + t * t * e.z());
    }
}
