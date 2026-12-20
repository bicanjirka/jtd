package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.List;

/**
 * What a Scorcher's gun stands on, which is its fuel: an oil drum, or the captive chained in its place, bent under the
 * gun with its face to the viewer. A Daemon hunches, horned, its wings folded; a Dragon lies coiled round the footing
 * under a saddle, its head at the front; a Yeti stands on its fists, the gun strapped to its back. Each is chained to
 * its footing's edge.
 */
final class ScorcherBodies {

    /** What stands under the gun. */
    enum Kind {
        OIL,
        DAEMON,
        DRAGON,
        YETI
    }

    private static final Color OIL = TowerLooks.color(TowerLook.SCORCHER);
    private static final Color HOOP = BeingPainter.mix(OIL, Color.BLACK, 0.5);
    private static final Color SOUL_INLAY = new Color(0x8a6ad8);

    private static final Color DAEMON_SKIN = new Color(0x6e40bc);
    private static final Color DAEMON_WING = new Color(0x432878);
    private static final Color DAEMON_HORN = new Color(0xe6dcf0);
    /** Pale and cold, never warm: a lit eye is kept for the moment it may break loose. */
    private static final Color DAEMON_EYE = new Color(0xcfc4e6);
    private static final Color PUPIL = new Color(0x1c1426);
    /** How far from down the screen the Daemon turns toward the viewer's left, in degrees, so its face stays clear of the gun. */
    private static final double DAEMON_FACING = 30;
    private static final int LUMP_SIDES = 8;
    private static final int LIMB_SIDES = 6;
    private static final Color HORN = new Color(0xe8dcc0);
    private static final Color EYE = new Color(0x161626);

    private static final Color DRAGON = new Color(0xc0442c);
    private static final Color DRAGON_DARK = new Color(0x7c2a22);
    private static final Color SPIKE = new Color(0xf0a63c);
    private static final Color SADDLE = new Color(0x6a4632);

    private static final Color FUR = new Color(0xe6edf4);
    private static final Color FUR_SHADE = new Color(0xb6c6d8);
    private static final Color YETI_FACE = new Color(0x4a78aa);
    private static final Color FANG = new Color(0xf4f0e4);
    private static final Color STRAP = new Color(0x6a4a34);

    private static final Color CHAIN = ScorcherCut.STEEL;
    private static final Color CHAIN_DARK = ScorcherCut.GUN;
    /** A bigger captive's span is this much wider. */
    private static final double BIGGER = 1.08;

    private ScorcherBodies() {
    }

    /** The footing and what stands on it under the gun, with the mount and its hose. */
    static Being of(Kind kind, ScorcherCut c) {
        BeingSketch b = new BeingSketch();
        Color inlay = kind == Kind.DAEMON ? SOUL_INLAY : OIL;
        WorkFooting.lay(b, c.tier(), inlay, inlay);
        switch (kind) {
            case OIL -> drum(b, c);
            case DAEMON -> daemon(b, c);
            case DRAGON -> dragon(b, c);
            case YETI -> yeti(b, c);
        }
        return WorkFooting.finished(b);
    }

    /** Where its top is, under the mount. */
    private static double top(ScorcherCut c) {
        return c.h() - c.wide(0.2);
    }

    /** How far out {@code r} reaches at its tier: a span grows with the tier but not with Tier IV's thickness, so it stays on its footing. */
    private static double out(ScorcherCut c, double r) {
        return r * c.g() * (c.big() ? BIGGER : 1);
    }

    private static void drum(BeingSketch b, ScorcherCut c) {
        double z = c.z();
        double top = top(c);
        double r = c.wide(c.big() ? 0.2 : 0.175);
        WorkCut.post(b, 0, 0, z, r, top, r, WorkCut.GREAT_SIDES, OIL);
        double[] hoops = c.big() ? new double[] {0.18, 0.5, 0.82} : new double[] {0.25, 0.75};
        for (double at : hoops) {
            double m = z + (top - z) * at;
            WorkCut.post(b, 0, 0, m - 0.018, r + 0.01, m + 0.018, r + 0.01, WorkCut.GREAT_SIDES, HOOP);
        }
        WorkCut.post(b, -r * 0.5, r * 0.45, top, c.wide(0.03), top + 0.025, c.wide(0.03), WorkCut.SMALL_SIDES, HOOP);
        c.mount(b, top, new BeingPoint(r * 0.85, r * 0.45, z + (top - z) * 0.6));
    }

    private static void daemon(BeingSketch b, ScorcherCut c) {
        double top = top(c);
        CaptiveCut d = CaptiveCut.of(c, DAEMON_FACING, top);
        boolean big = c.big();
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.lump(b, d.mass(-0.08, 0.11 * s, 0.09, 0.09, 0.06, 0.08), LIMB_SIDES, DAEMON_SKIN);
            CaptiveCut.limb(b, d.at(-0.07, 0.12 * s, 0.04), d.r(0.038), d.at(-0.2, 0.11 * s, 0.03), d.r(0.026), LIMB_SIDES,
                    DAEMON_WING);
        }
        if (big) {
            CaptiveCut.spine(b, List.of(d.at(-0.18, 0, 0.16), d.at(-0.24, 0.1, 0.08), d.at(-0.16, 0.2, 0.04),
                    d.at(-0.02, 0.23, 0.03)), new double[] {d.r(0.04), d.r(0.03), d.r(0.022), d.r(0.012)}, LIMB_SIDES, DAEMON_SKIN);
            CaptiveCut.sheet(b, DAEMON_WING, List.of(xyz(d.at(0.0, 0.2, 0.03)), xyz(d.at(-0.04, 0.27, 0.03)),
                    xyz(d.at(0.05, 0.25, 0.03))));
        }
        CaptiveCut.lump(b, d.mass(-0.11, 0, 0.2, 0.09, 0.11, 0.1), LUMP_SIDES, DAEMON_SKIN);
        CaptiveCut.lump(b, d.mass(0.02, 0, 0.29, 0.12, 0.15, 0.13), LUMP_SIDES, DAEMON_SKIN);
        for (int s = -1; s <= 1; s += 2) {
            CaptiveCut.spine(b, List.of(d.at(0.04, 0.15 * s, 0.33), d.at(0.02, 0.2 * s, 0.15), d.at(0.16, 0.16 * s, 0.04)),
                    new double[] {d.r(0.045), d.r(0.036), d.r(0.03)}, LIMB_SIDES, DAEMON_SKIN);
            CaptiveCut.lump(b, d.mass(0.17, 0.16 * s, 0.03, 0.045, 0.04, 0.025), LIMB_SIDES, DAEMON_WING);
            d.chain(b, d.at(0.15, 0.16 * s, 0.05), d.at(0.24, 0.08 * s, 0));
            wing(b, d, s, big);
        }
        CaptiveCut.Mass head = d.mass(0.17, -0.01, 0.23, new double[] {0.085, 0.08, 0.08}, DAEMON_FACING, 28);
        CaptiveCut.lump(b, head, LUMP_SIDES, DAEMON_SKIN);
        for (int s = -1; s <= 1; s += 2) {
            horn(b, d, head, s, 1, 0);
            if (big) {
                horn(b, d, head, s, 0.6, 0.35);
            }
            CaptiveCut.eye(b, head, 27 * s, 12, d.r(0.028), d.r(0.015), 4, DAEMON_EYE);
            CaptiveCut.eye(b, head, 27 * s, 12, d.r(0.006), d.r(0.013), 4, PUPIL, 2);
        }
        c.mount(b, d.at(0, 0, 0.42).z(), d.at(-0.04, 0.15, 0.34));
    }

    /** A daemon's horn on side {@code s} of its head, {@code size} of a full one, rooted {@code ahead} toward its brow. */
    private static void horn(BeingSketch b, CaptiveCut d, CaptiveCut.Mass head, int s, double size, double ahead) {
        CaptiveCut.spine(b, List.of(head.point(ahead - 0.1, 0.55 * s, 0.75), head.point(ahead - 0.1, (0.55 + 0.8 * size) * s, 0.75 + 0.45 * size),
                head.point(ahead - 0.25 * size, (0.55 + 1.25 * size) * s, 0.75 + 1.25 * size),
                head.point(ahead - 0.45 * size, (0.55 + 1.15 * size) * s, 0.75 + 2.1 * size)),
                new double[] {d.r(0.036 * size), d.r(0.03 * size), d.r(0.018 * size), d.r(0.002)}, LIMB_SIDES, DAEMON_HORN);
    }

    /** A daemon's wing on side {@code s}, folded high over its back, or half spread when it is bigger. */
    private static void wing(BeingSketch b, CaptiveCut d, int s, boolean big) {
        BeingPoint shoulder = wingAt(d, s, -0.02, 0.12, 0.4);
        BeingPoint wrist = big ? wingAt(d, s, -0.02, 0.3, 0.68) : wingAt(d, s, -0.04, 0.25, 0.64);
        BeingPoint hip = wingAt(d, s, -0.15, 0.16, 0.18);
        BeingPoint finger = big ? wingAt(d, s, -0.1, 0.36, 0.28) : wingAt(d, s, -0.12, 0.31, 0.26);
        CaptiveCut.sheet(b, DAEMON_WING, List.of(xyz(shoulder), xyz(wrist), xyz(finger)));
        CaptiveCut.sheet(b, DAEMON_WING, List.of(xyz(shoulder), xyz(finger), xyz(hip)));
        CaptiveCut.limb(b, shoulder, d.r(0.032), wrist, d.r(0.024), LIMB_SIDES, DAEMON_SKIN);
        CaptiveCut.limb(b, wrist, d.r(0.016), finger, d.r(0.01), 4, DAEMON_SKIN);
        BeingPoint claw = big ? wingAt(d, s, -0.01, 0.31, 0.76) : wingAt(d, s, -0.03, 0.26, 0.72);
        CaptiveCut.limb(b, wrist, d.r(0.022), claw, d.r(0.002), 4, DAEMON_HORN);
    }

    /**
     * A point of the wing on side {@code s}. The Daemon is turned aside, so its far wing would be seen edge on: that one
     * reaches forward as it reaches out, to spread across the screen as the near one does.
     */
    private static BeingPoint wingAt(CaptiveCut d, int s, double fwd, double side, double up) {
        return d.at(fwd + (s < 0 ? 0.3 * side : 0), side * s, up);
    }

    private static void dragon(BeingSketch b, ScorcherCut c) {
        double z = c.z();
        int lengths = 22;
        double from = Math.toRadians(70);
        // A bigger dragon lies in a longer coil, its tail further round.
        double turn = Math.toRadians(c.big() ? 640 : 560);
        BeingPoint last = coil(c, from, 0);
        for (int i = 1; i <= lengths; i++) {
            double t = i / (double) lengths;
            BeingPoint next = coil(c, from + turn * t, t);
            double r = c.wide(0.07 - 0.04 * t * t);
            WorkCut.bar(b, last, r, next, r, WorkCut.SMALL_SIDES, DRAGON);
            last = next;
        }
        for (double t : new double[] {0.12, 0.28, 0.44}) {
            BeingPoint on = coil(c, from + turn * t, t);
            double r = c.wide(0.07 - 0.04 * t * t);
            WorkCut.bar(b, new BeingPoint(on.x(), on.y(), on.z() + r * 0.5), c.wide(0.04),
                    new BeingPoint(on.x() * 1.08, on.y() * 1.08, on.z() + r + c.wide(0.08)), c.wide(0.004), 4, SPIKE);
        }
        if (c.big()) {
            // A bigger dragon's tail hangs from under the saddle out over the footing's back.
            BeingPoint end = coil(c, from + turn, 1);
            BeingPoint tail = new BeingPoint(out(c, 0.27), -out(c, 0.2), z + 0.03);
            WorkCut.bar(b, end, c.wide(0.03), WorkCut.between(end, tail, 0.6), c.wide(0.022), WorkCut.SMALL_SIDES, DRAGON);
            WorkCut.bar(b, WorkCut.between(end, tail, 0.6), c.wide(0.022), tail, c.wide(0.004), WorkCut.SMALL_SIDES, DRAGON);
        }
        double seat = coil(c, from, 1).z() + c.wide(0.06);
        WorkCut.box(b, 0, 0, seat - 0.04, seat + 0.03, c.wide(0.1), c.wide(0.085), SADDLE);
        BeingPoint neck = coil(c, from, 0);
        BeingPoint head = new BeingPoint(neck.x() - out(c, 0.09), neck.y() + out(c, 0.06), neck.z() + c.wide(0.12));
        BeingPoint snout = new BeingPoint(head.x() - out(c, 0.15), head.y() + out(c, 0.03), head.z() - c.wide(0.03));
        WorkCut.bar(b, neck, c.wide(0.065), head, c.wide(0.07), WorkCut.SMALL_SIDES, DRAGON);
        WorkCut.bar(b, head, c.wide(0.085), snout, c.wide(0.045), WorkCut.SMALL_SIDES, DRAGON);
        WorkCut.bar(b, new BeingPoint(head.x(), head.y() + c.wide(0.01), head.z() - c.wide(0.05)), c.wide(0.05),
                new BeingPoint(snout.x(), snout.y(), snout.z() - c.wide(0.04)), c.wide(0.025), 4, DRAGON_DARK);
        for (int side = -1; side <= 1; side += 2) {
            BeingPoint root = new BeingPoint(head.x() + c.wide(0.04), head.y() + side * c.wide(0.04), head.z() + c.wide(0.06));
            WorkCut.bar(b, root, c.wide(0.022), new BeingPoint(root.x() + out(c, 0.13), root.y() + side * c.wide(0.02),
                    root.z() + c.wide(0.07)), c.wide(0.003), 4, HORN);
        }
        double e = c.wide(0.024);
        double ex = head.x() - c.wide(0.03);
        double ey = head.y() + c.wide(0.05);
        double ez = head.z() + c.wide(0.06);
        b.facet(EYE, true, ex, ey - 1, ez - 1, List.of(new double[] {ex - e, ey, ez - e * 0.3}, new double[] {ex + e, ey - e * 0.5, ez + e * 0.5},
                new double[] {ex + e, ey - e * 0.2, ez + e * 0.1}, new double[] {ex - e, ey + e * 0.3, ez - e * 0.7}));
        BeingPoint collar = WorkCut.between(neck, head, 0.4);
        WorkCut.bar(b, new BeingPoint(collar.x() + c.wide(0.03), collar.y() - c.wide(0.01), collar.z()), c.wide(0.075),
                new BeingPoint(collar.x() - c.wide(0.03), collar.y() + c.wide(0.01), collar.z()), c.wide(0.075),
                WorkCut.SMALL_SIDES, CHAIN_DARK);
        chain(b, c, new BeingPoint(collar.x() + c.wide(0.05), collar.y(), collar.z() - c.wide(0.03)),
                new BeingPoint(out(c, 0.18), out(c, 0.32), z));
        c.mount(b, seat + 0.03, new BeingPoint(c.wide(0.1), c.wide(0.04), seat));
    }

    /** A point of the coil {@code t} of the way from its neck to its tail, at {@code angle}: it narrows and rises inward. */
    private static BeingPoint coil(ScorcherCut c, double angle, double t) {
        double r = out(c, 0.24 - 0.12 * t);
        return new BeingPoint(r * Math.cos(angle), r * Math.sin(angle), c.z() + c.wide(0.07 + 0.2 * t));
    }

    private static void yeti(BeingSketch b, ScorcherCut c) {
        double z = c.z();
        double top = top(c);
        double belt = z + (top - z) * 0.45;
        WorkCut.post(b, 0, -out(c, 0.03), z + 0.04, c.wide(0.17), top, c.wide(0.13), WorkCut.GREAT_SIDES, FUR);
        // Its chest and belly fill the front down to the footing, between its arms.
        WorkCut.post(b, 0, out(c, 0.07), z + 0.03, c.wide(0.13), belt, c.wide(0.135), WorkCut.GREAT_SIDES, FUR);
        WorkCut.bar(b, new BeingPoint(0, out(c, 0.06), belt), c.wide(0.13), new BeingPoint(0, out(c, 0.03), top - 0.05),
                c.wide(0.12), WorkCut.GREAT_SIDES, FUR);
        WorkCut.steadySides(b, new BeingPoint(0, out(c, 0.02), belt - 0.022), c.wide(0.185), new BeingPoint(0, out(c, 0.02), belt + 0.022),
                c.wide(0.185), WorkCut.GREAT_SIDES, STRAP);
        // It squats: knees up in front of its belly, big feet flat on the footing.
        for (int side = -1; side <= 1; side += 2) {
            BeingPoint hip = new BeingPoint(side * out(c, 0.08), out(c, 0.04), z + 0.1);
            BeingPoint knee = new BeingPoint(side * out(c, 0.11), out(c, 0.17), z + 0.15);
            BeingPoint foot = new BeingPoint(side * out(c, 0.12), out(c, 0.22), z);
            WorkCut.bar(b, hip, c.wide(0.075), knee, c.wide(0.065), WorkCut.SMALL_SIDES, FUR);
            WorkCut.bar(b, knee, c.wide(0.06), new BeingPoint(foot.x(), foot.y(), z + 0.04), c.wide(0.055), WorkCut.SMALL_SIDES, FUR);
            WorkCut.post(b, foot.x(), foot.y(), z, c.wide(0.065), z + 0.035, c.wide(0.06), WorkCut.SMALL_SIDES, FUR_SHADE);
        }
        // One strap from its belt over its shoulder to the gun on its back.
        WorkCut.bar(b, new BeingPoint(out(c, 0.1), out(c, 0.17), belt), c.wide(0.024), new BeingPoint(-out(c, 0.13), out(c, 0.05),
                top + 0.01), c.wide(0.024), 4, STRAP);
        for (int side = -1; side <= 1; side += 2) {
            BeingPoint shoulder = new BeingPoint(side * out(c, 0.16), out(c, 0.02), top - 0.03);
            BeingPoint elbow = new BeingPoint(side * out(c, 0.26), out(c, 0.08), z + 0.24);
            BeingPoint fist = new BeingPoint(side * out(c, 0.22), out(c, 0.22), z + 0.05);
            WorkCut.bar(b, shoulder, c.wide(0.075), elbow, c.wide(0.065), WorkCut.SMALL_SIDES, FUR);
            WorkCut.bar(b, elbow, c.wide(0.065), fist, c.wide(0.06), WorkCut.SMALL_SIDES, FUR);
            WorkCut.post(b, fist.x(), fist.y(), z, c.wide(0.07), z + 0.06, c.wide(0.06), WorkCut.SMALL_SIDES, FUR_SHADE);
            chain(b, c, WorkCut.between(elbow, fist, 0.55), new BeingPoint(side * out(c, 0.31), out(c, 0.3), z));
        }
        // Its head low under the gun, a mass of fur over a small blue muzzle turned up to the viewer, two fangs under it.
        double hz = top - 0.12;
        double hy = out(c, 0.15);
        double r = c.wide(0.1);
        BeingPoint back = new BeingPoint(0, hy - 0.08, hz - 0.03);
        BeingPoint front = new BeingPoint(0, hy + 0.01, hz + 0.04);
        WorkCut.bar(b, back, r, front, r * 0.9, WorkCut.GREAT_SIDES, FUR);
        eyes(b, back, front, r * 0.9, r * 0.3, EYE);
        BeingPoint snout = new BeingPoint(0, front.y() - 0.01, front.z() - r * 0.45);
        BeingPoint nose = new BeingPoint(0, front.y() + 0.05, front.z() - r * 0.35);
        WorkCut.bar(b, snout, r * 0.5, nose, r * 0.42, WorkCut.GREAT_SIDES, YETI_FACE);
        for (int side = -1; side <= 1; side += 2) {
            BeingPoint root = new BeingPoint(side * r * 0.25, nose.y(), nose.z() - r * 0.3);
            WorkCut.bar(b, root, c.wide(0.016), new BeingPoint(root.x(), root.y() + 0.015, root.z() - c.wide(0.06)), c.wide(0.004), 4,
                    FANG);
        }
        c.mount(b, top, new BeingPoint(out(c, 0.15), -out(c, 0.06), top - 0.1));
    }

    /** Two slanted eyes {@code lift} up a face over the front end of a head from {@code back} to {@code front}, {@code r} wide. */
    private static void eyes(BeingSketch b, BeingPoint back, BeingPoint front, double r, double lift, Color eye) {
        double dy = front.y() - back.y();
        double dz = front.z() - back.z();
        double length = Math.hypot(dy, dz);
        double[] ahead = {0, dy / length, dz / length};
        double[] up = {0, -dz / length, dy / length};
        double e = r * 0.34;
        for (int side = -1; side <= 1; side += 2) {
            double x = side * r * 0.45;
            List<double[]> corners = List.of(on(front, ahead, up, x - e, lift - e * 0.4 * side),
                    on(front, ahead, up, x + e, lift + e * 0.4 * side), on(front, ahead, up, x + e, lift + e * 0.4 * side - e * 0.75),
                    on(front, ahead, up, x - e, lift - e * 0.4 * side - e * 0.75));
            b.facet(eye, true, back.x(), back.y(), back.z(), corners);
        }
    }

    /** The point {@code x} across and {@code y} up a face at {@code front} that looks along {@code ahead}, just off it. */
    private static double[] on(BeingPoint front, double[] ahead, double[] up, double x, double y) {
        double off = 0.006;
        return new double[] {front.x() + x, front.y() + ahead[1] * off + up[1] * y, front.z() + ahead[2] * off + up[2] * y};
    }

    /** A chain of links from {@code from} on the captive down to a ring at {@code peg} on the footing. */
    private static void chain(BeingSketch b, ScorcherCut c, BeingPoint from, BeingPoint peg) {
        WorkCut.post(b, peg.x(), peg.y(), peg.z(), c.wide(0.035), peg.z() + 0.016, c.wide(0.03), WorkCut.SMALL_SIDES, CHAIN_DARK);
        int links = 3;
        BeingPoint end = new BeingPoint(peg.x(), peg.y(), peg.z() + 0.016);
        for (int i = 0; i < links; i++) {
            BeingPoint a = WorkCut.between(from, end, (i + 0.08) / links);
            BeingPoint e = WorkCut.between(from, end, (i + 0.92) / links);
            WorkCut.bar(b, a, c.wide(0.02), e, c.wide(0.02), 4, i % 2 == 0 ? CHAIN : CHAIN_DARK);
        }
    }

    private static double[] xyz(BeingPoint p) {
        return new double[] {p.x(), p.y(), p.z()};
    }
}
