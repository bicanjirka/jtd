package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.List;
import java.util.Optional;

/**
 * What a Scorcher's gun stands on, which is its fuel: an oil drum chained to its footing, a can of spare fuel beside a
 * bigger one, or the captive chained in its place, bent under the gun with its face to the viewer. A Daemon hunches,
 * horned, its wings folded; the Dragon and the Yeti are cut in {@link ScorcherCaptives}. Every captive shares one kit:
 * its eyes, its horns' colour, its leather and its chains.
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

    static final Color DAEMON_SKIN = new Color(0x6e40bc);
    static final Color DAEMON_WING = new Color(0x432878);
    /** Every captive's horns, spikes and fangs. */
    static final Color HORN = new Color(0xe6dcf0);
    /** Every captive's eye, pale and cold, never warm: a lit eye is kept for the moment it may break loose. */
    static final Color EYE = new Color(0xcfc4e6);
    static final Color PUPIL = new Color(0x1c1426);
    /** Every saddle, belt and strap. */
    static final Color LEATHER = new Color(0x6a4632);
    /** How far from down the screen a captive turns toward the viewer's left, in degrees, so its face stays clear of the gun. */
    static final double FACING = 30;
    /** How many flat faces a captive's lump has round its middle, and a limb round its length. */
    static final int LUMP_SIDES = 8;
    static final int LIMB_SIDES = 6;

    private ScorcherBodies() {
    }

    /**
     * The footing and what stands on it under the gun, with the mount and its hose; while its captive is {@code loose}, a
     * bare stand with the chains it broke.
     */
    static Being of(Kind kind, boolean loose, ScorcherCut c) {
        BeingSketch b = new BeingSketch();
        Color inlay = kind == Kind.DAEMON ? SOUL_INLAY : OIL;
        WorkFooting.lay(b, c.tier(), inlay, inlay);
        if (loose) {
            stand(b, c);
            return WorkFooting.finished(b);
        }
        switch (kind) {
            case OIL -> drum(b, c);
            case DAEMON -> daemon(b, c);
            case DRAGON -> ScorcherCaptives.dragon(b, c, top(c));
            case YETI -> ScorcherCaptives.yeti(b, c, top(c));
        }
        return WorkFooting.finished(b);
    }

    /** Where its top is, under the mount. */
    private static double top(ScorcherCut c) {
        return c.h() - c.wide(0.2);
    }

    private static void drum(BeingSketch b, ScorcherCut c) {
        double z = c.z();
        double top = top(c);
        CaptiveCut d = CaptiveCut.of(c, FACING, top);
        double r = c.wide(0.175);
        // A bigger drum stands back a little to make room for a can of spare fuel chained in front of it.
        BeingPoint at = c.big() ? d.at(-0.025, 0, 0) : d.at(0, 0, 0);
        can(b, at.x(), at.y(), z, top, r, c.big() ? new double[] {0.18, 0.5, 0.82} : new double[] {0.25, 0.75});
        WorkCut.post(b, at.x() - r * 0.5, at.y() + r * 0.45, top, c.wide(0.03), top + 0.025, c.wide(0.03), WorkCut.SMALL_SIDES,
                HOOP);
        d.chain(b, new BeingPoint(at.x() - r * 0.1, at.y() + r * 0.99, z + (top - z) * 0.25), d.at(0.18, 0.15, 0));
        if (c.big()) {
            BeingPoint spare = d.at(0.165, -0.07, 0);
            double sr = c.wide(0.065);
            double st = z + (top - z) * 0.55;
            can(b, spare.x(), spare.y(), z, st, sr, new double[] {0.3, 0.7});
            d.chain(b, new BeingPoint(spare.x() + sr * 0.3, spare.y() + sr * 0.95, z + (st - z) * 0.5), d.at(0.22, 0.04, 0));
        }
        c.mount(b, top, new BeingPoint(at.x() + r * 0.85, at.y() + r * 0.45, z + (top - z) * 0.6));
    }

    /** An iron stand where the captive knelt, the gun on it, and the two chains it broke lying on the footing. */
    private static void stand(BeingSketch b, ScorcherCut c) {
        double z = c.z();
        double top = top(c);
        CaptiveCut d = CaptiveCut.of(c, FACING, top);
        for (int s = -1; s <= 1; s += 2) {
            WorkCut.bar(b, d.at(0.13, 0.13 * s, 0), c.wide(0.022), new BeingPoint(0, 0, z + (top - z) * 0.55), c.wide(0.018),
                    WorkCut.SMALL_SIDES, ScorcherCut.GUN_DARK);
            d.chain(b, d.at(0.1, 0.2 * s, 0), d.at(0.24, 0.08 * s, 0));
        }
        WorkCut.post(b, 0, 0, z, c.wide(0.045), top, c.wide(0.035), WorkCut.SMALL_SIDES, ScorcherCut.GUN_DARK);
        c.mount(b, top, d.at(0.12, 0.05, 0));
    }

    /** A drum of oil on ({@code x, y}) from {@code z} to {@code top}, {@code r} wide, hooped {@code hoops} of the way up. */
    private static void can(BeingSketch b, double x, double y, double z, double top, double r, double[] hoops) {
        WorkCut.post(b, x, y, z, r, top, r, WorkCut.GREAT_SIDES, OIL);
        for (double at : hoops) {
            double m = z + (top - z) * at;
            WorkCut.post(b, x, y, m - 0.018, r + 0.01, m + 0.018, r + 0.01, WorkCut.GREAT_SIDES, HOOP);
        }
    }

    private static void daemon(BeingSketch b, ScorcherCut c) {
        double top = top(c);
        CaptiveCut d = CaptiveCut.of(c, FACING, top);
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
        CaptiveCut.Mass head = daemonHead(d);
        CaptiveCut.lump(b, head, LUMP_SIDES, DAEMON_SKIN);
        for (int s = -1; s <= 1; s += 2) {
            horn(b, d, head, s, 1, 0);
            if (big) {
                horn(b, d, head, s, 0.6, 0.35);
            }
            eye(b, d, head, 27 * s, 12);
        }
        c.mount(b, d.at(0, 0, 0.42).z(), d.at(-0.04, 0.15, 0.34));
    }

    /** The Daemon's head, turned toward the viewer. */
    private static CaptiveCut.Mass daemonHead(CaptiveCut d) {
        return d.mass(0.17, -0.01, 0.23, new double[] {0.085, 0.08, 0.08}, FACING, 28);
    }

    /** Between its eyes, a little before them: where they light while it may break loose. Oil has no eyes. */
    static Optional<BeingPoint> eyesOf(Kind kind, ScorcherCut c) {
        CaptiveCut d = CaptiveCut.of(c, FACING, top(c));
        return switch (kind) {
            case OIL -> Optional.empty();
            case DAEMON -> Optional.of(daemonHead(d).point(1.1, 0, 0.25));
            case DRAGON -> Optional.of(ScorcherCaptives.dragonSkull(d).point(0.45, 0, 0.45));
            case YETI -> Optional.of(ScorcherCaptives.yetiFace(d).point(1.1, 0, 0.3));
        };
    }

    /** Every captive's eye, laid on {@code head} {@code lon} degrees round from ahead and {@code lat} up, its pupil over it. */
    static void eye(BeingSketch b, CaptiveCut d, CaptiveCut.Mass head, double lon, double lat) {
        CaptiveCut.eye(b, head, lon, lat, d.r(0.028), d.r(0.015), 4, EYE);
        CaptiveCut.eye(b, head, lon, lat, d.r(0.006), d.r(0.013), 4, PUPIL, 2);
    }

    /** A daemon's horn on side {@code s} of its head, {@code size} of a full one, rooted {@code ahead} toward its brow. */
    private static void horn(BeingSketch b, CaptiveCut d, CaptiveCut.Mass head, int s, double size, double ahead) {
        CaptiveCut.spine(b, List.of(head.point(ahead - 0.1, 0.55 * s, 0.75), head.point(ahead - 0.1, (0.55 + 0.8 * size) * s, 0.75 + 0.45 * size),
                head.point(ahead - 0.25 * size, (0.55 + 1.25 * size) * s, 0.75 + 1.25 * size),
                head.point(ahead - 0.45 * size, (0.55 + 1.15 * size) * s, 0.75 + 2.1 * size)),
                new double[] {d.r(0.036 * size), d.r(0.03 * size), d.r(0.018 * size), d.r(0.002)}, LIMB_SIDES, HORN);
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
        CaptiveCut.limb(b, wrist, d.r(0.022), claw, d.r(0.002), 4, HORN);
    }

    /**
     * A point of the wing on side {@code s}. The Daemon is turned aside, so its far wing would be seen edge on: that one
     * reaches forward as it reaches out, to spread across the screen as the near one does.
     */
    private static BeingPoint wingAt(CaptiveCut d, int s, double fwd, double side, double up) {
        return d.at(fwd + (s < 0 ? 0.3 * side : 0), side * s, up);
    }

    private static double[] xyz(BeingPoint p) {
        return new double[] {p.x(), p.y(), p.z()};
    }
}
