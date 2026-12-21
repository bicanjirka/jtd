package td.ui.tower;

import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * The frame a captive under a Scorcher's gun is cut in when it is turned aside, and its cuts: a creature faces a way on
 * the ground turned from down the screen, and is measured along it, to its side and up from the footing, in cells of a
 * Tier II body; the frame grows them with the tier, so a creature stays on its footing and its back stays under the
 * mount. Its masses are lumps of flat faces round a middle, limbs of straight sides, sheets of skin seen from either side,
 * and eyes laid flat on a lump.
 */
record CaptiveCut(ScorcherCut c, double fx, double fy, double span, double rise, double thick) {

    /** How high a creature's back stands under the mount, in its own cells. */
    private static final double SEAT = 0.5;
    /** A bigger captive's span is this much wider. */
    private static final double BIGGER = 1.08;
    /** The rings of a lump, as heights round its middle in degrees, lowest first. */
    private static final double[] RINGS = {-40, 10, 52};
    private static final double EYE_AHEAD = 0.004;
    private static final double LINK = 0.024;

    /** A mass's middle and the three ways it reaches, in cells. */
    record Mass(BeingPoint middle, double[] along, double[] across, double[] up) {

        /** The point {@code a} of its reach ahead, {@code s} aside and {@code u} up from its middle. */
        BeingPoint point(double a, double s, double u) {
            return new BeingPoint(this.middle.x() + this.along[0] * a + this.across[0] * s + this.up[0] * u,
                    this.middle.y() + this.along[1] * a + this.across[1] * s + this.up[1] * u,
                    this.middle.z() + this.along[2] * a + this.across[2] * s + this.up[2] * u);
        }

        /** A mass {@code a} ahead, {@code s} aside and {@code u} up in this one, turned as it is, as much of its reach each way. */
        Mass part(double a, double s, double u, double ra, double rs, double ru) {
            return new Mass(point(a, s, u), scaled(this.along, ra), scaled(this.across, rs), scaled(this.up, ru));
        }

        private static double[] scaled(double[] way, double by) {
            return new double[] {way[0] * by, way[1] * by, way[2] * by};
        }
    }

    /** The frame of a creature facing {@code degrees} from down the screen toward its left, its back at {@code top}. */
    static CaptiveCut of(ScorcherCut c, double degrees, double top) {
        double a = Math.toRadians(degrees);
        return new CaptiveCut(c, -Math.sin(a), Math.cos(a), c.g() * (c.big() ? BIGGER : 1), (top - c.z()) / SEAT, c.k());
    }

    /** The point {@code fwd} ahead, {@code side} to its right as the viewer sees it facing them, and {@code up} high. */
    BeingPoint at(double fwd, double side, double up) {
        return new BeingPoint((this.fx * fwd + this.fy * side) * this.span, (this.fy * fwd - this.fx * side) * this.span,
                this.c.z() + up * this.rise);
    }

    /** How wide {@code r} is at its tier: a limb's or a link's thickness. */
    double r(double r) {
        return r * this.span * this.thick;
    }

    /** A way in the frame, grown as a mass's reach is. */
    private double[] way(double fwd, double side, double up) {
        double s = this.span * this.thick;
        return new double[] {(this.fx * fwd + this.fy * side) * s, (this.fy * fwd - this.fx * side) * s, up * this.rise};
    }

    /** A mass upright in the frame, reaching {@code rf} ahead, {@code rs} aside and {@code ru} up. */
    Mass mass(double fwd, double side, double up, double rf, double rs, double ru) {
        return new Mass(at(fwd, side, up), way(rf, 0, 0), way(0, rs, 0), way(0, 0, ru));
    }

    /** A mass turned {@code turn} degrees to its right and tipped {@code pitch} degrees up, reaching as {@link #mass}. */
    Mass mass(double fwd, double side, double up, double[] reach, double turn, double pitch) {
        double t = Math.toRadians(turn);
        double p = Math.toRadians(pitch);
        double[] a = way(Math.cos(t) * Math.cos(p) * reach[0], Math.sin(t) * Math.cos(p) * reach[0], Math.sin(p) * reach[0]);
        double[] s = way(-Math.sin(t) * reach[1], Math.cos(t) * reach[1], 0);
        double[] u = way(-Math.cos(t) * Math.sin(p) * reach[2], -Math.sin(t) * Math.sin(p) * reach[2], Math.cos(p) * reach[2]);
        return new Mass(at(fwd, side, up), a, s, u);
    }

    /** A lump of {@code sides} flat faces round {@code m}, one face straight ahead, its caps cut in fans so each piece sorts where it lies. */
    static void lump(BeingSketch b, Mass m, int sides, Color color) {
        double[][][] rings = new double[RINGS.length][sides][];
        for (int i = 0; i < RINGS.length; i++) {
            for (int j = 0; j < sides; j++) {
                rings[i][j] = on(m, 2 * Math.PI * (j + 0.5) / sides, Math.toRadians(RINGS[i]));
            }
        }
        double[] bottom = on(m, 0, -Math.PI / 2);
        double[] top = on(m, 0, Math.PI / 2);
        for (int j = 0; j < sides; j++) {
            int n = (j + 1) % sides;
            b.flatFacet(color, m.middle(), List.of(bottom, rings[0][n], rings[0][j]));
            for (int i = 0; i + 1 < RINGS.length; i++) {
                b.flatFacet(color, m.middle(), List.of(rings[i][j], rings[i][n], rings[i + 1][n], rings[i + 1][j]));
            }
            b.flatFacet(color, m.middle(), List.of(rings[RINGS.length - 1][j], rings[RINGS.length - 1][n], top));
        }
    }

    /** The point of {@code m}'s skin {@code lon} round from ahead and {@code lat} up. */
    private static double[] on(Mass m, double lon, double lat) {
        double a = Math.cos(lat) * Math.cos(lon);
        double s = Math.cos(lat) * Math.sin(lon);
        double u = Math.sin(lat);
        BeingPoint o = m.middle();
        return new double[] {o.x() + m.along()[0] * a + m.across()[0] * s + m.up()[0] * u,
            o.y() + m.along()[1] * a + m.across()[1] * s + m.up()[1] * u,
            o.z() + m.along()[2] * a + m.across()[2] * s + m.up()[2] * u};
    }

    /** A limb of {@code sides} straight sides, closed at both ends. */
    static void limb(BeingSketch b, BeingPoint from, double r0, BeingPoint to, double r1, int sides, Color color) {
        WorkCut.bar(b, from, r0, to, r1, sides, color);
        WorkCut.end(b, to, from, r0, sides, color);
    }

    /** Limbs through {@code points}, each {@code radii} thick, a lump at each joint so no bend opens. */
    static void spine(BeingSketch b, List<BeingPoint> points, double[] radii, int sides, Color color) {
        for (int i = 0; i + 1 < points.size(); i++) {
            WorkCut.bar(b, points.get(i), radii[i], points.get(i + 1), radii[i + 1], sides, color);
            if (i == 0) {
                WorkCut.end(b, points.get(1), points.get(0), radii[0], sides, color);
            }
        }
        for (int i = 1; i + 1 < points.size(); i++) {
            BeingPoint p = points.get(i);
            double r = radii[i];
            lump(b, new Mass(p, new double[] {r, 0, 0}, new double[] {0, r, 0}, new double[] {0, 0, r}), sides, color);
        }
    }

    /** A flat sheet through {@code corners}, a convex outline, seen from either side. */
    static void sheet(BeingSketch b, Color color, List<double[]> corners) {
        double[] n = normal(corners);
        double[] o = middle(corners);
        b.flatFacet(color, new BeingPoint(o[0] - n[0], o[1] - n[1], o[2] - n[2]), corners);
        b.flatFacet(color, new BeingPoint(o[0] + n[0], o[1] + n[1], o[2] + n[2]), corners);
    }

    /**
     * An eye laid flat on {@code m}'s skin {@code lon} degrees round from ahead and {@code lat} up: an outline of
     * {@code points} corners {@code wide} across and {@code tall} up the skin, in its own colour whatever the light.
     */
    static void eye(BeingSketch b, Mass m, double lon, double lat, double wide, double tall, int points, Color color) {
        eye(b, m, lon, lat, wide, tall, points, color, 1);
    }

    /** An {@link #eye} laid {@code ahead} times as far over the skin, as a pupil over its eye. */
    static void eye(BeingSketch b, Mass m, double lon, double lat, double wide, double tall, int points, Color color,
            double ahead) {
        eye(b, m, lon, lat, wide, tall, points, color, ahead, 0);
    }

    /** An {@link #eye} laid {@code ahead} times as far over the skin, its outline turned {@code tilt} degrees on it. */
    static void eye(BeingSketch b, Mass m, double lon, double lat, double wide, double tall, int points, Color color,
            double ahead, double tilt) {
        double l = Math.toRadians(lon);
        double p = Math.toRadians(lat);
        double[] at = on(m, l, p);
        double[] n = add(add(scale(cross(m.across(), m.up()), Math.cos(p) * Math.cos(l)),
                scale(cross(m.up(), m.along()), Math.cos(p) * Math.sin(l))), scale(cross(m.along(), m.across()), Math.sin(p)));
        if (dot(n, new double[] {at[0] - m.middle().x(), at[1] - m.middle().y(), at[2] - m.middle().z()}) < 0) {
            n = scale(n, -1);
        }
        n = unit(n);
        double[] side = unit(cross(new double[] {0, 0, 1}, n));
        double[] up = cross(n, side);
        List<double[]> corners = new ArrayList<>(points);
        double t = Math.toRadians(tilt);
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            double across = wide * Math.cos(a);
            double high = tall * Math.sin(a);
            corners.add(add(add(at, scale(n, EYE_AHEAD * ahead)), add(scale(side, across * Math.cos(t) - high * Math.sin(t)),
                    scale(up, across * Math.sin(t) + high * Math.cos(t)))));
        }
        b.facet(color, true, at[0] - n[0], at[1] - n[1], at[2] - n[2], corners);
    }

    /** A chain of links from {@code from} on the captive down to a ring at {@code peg} on the footing. */
    void chain(BeingSketch b, BeingPoint from, BeingPoint peg) {
        WorkCut.post(b, peg.x(), peg.y(), peg.z(), r(0.034), peg.z() + 0.018, r(0.03), WorkCut.SMALL_SIDES,
                ScorcherCut.GUN);
        int links = 3;
        BeingPoint end = new BeingPoint(peg.x(), peg.y(), peg.z() + 0.018);
        for (int i = 0; i < links; i++) {
            BeingPoint a = WorkCut.between(from, end, (i + 0.06) / links);
            BeingPoint e = WorkCut.between(from, end, (i + 0.94) / links);
            WorkCut.bar(b, a, r(LINK), e, r(LINK), 4, i % 2 == 0 ? ScorcherCut.STEEL : ScorcherCut.GUN);
        }
    }

    private static double[] normal(List<double[]> corners) {
        double[] a = corners.get(0);
        double[] e1 = minus(corners.get(1), a);
        double[] e2 = minus(corners.get(2), a);
        return scale(unit(cross(e1, e2)), 0.01);
    }

    private static double[] middle(List<double[]> corners) {
        double[] sum = new double[3];
        for (double[] p : corners) {
            sum = add(sum, p);
        }
        return scale(sum, 1.0 / corners.size());
    }

    private static double[] cross(double[] a, double[] e) {
        return new double[] {a[1] * e[2] - a[2] * e[1], a[2] * e[0] - a[0] * e[2], a[0] * e[1] - a[1] * e[0]};
    }

    private static double dot(double[] a, double[] e) {
        return a[0] * e[0] + a[1] * e[1] + a[2] * e[2];
    }

    private static double[] add(double[] a, double[] e) {
        return new double[] {a[0] + e[0], a[1] + e[1], a[2] + e[2]};
    }

    private static double[] minus(double[] a, double[] e) {
        return new double[] {a[0] - e[0], a[1] - e[1], a[2] - e[2]};
    }

    private static double[] scale(double[] a, double by) {
        return new double[] {a[0] * by, a[1] * by, a[2] * by};
    }

    private static double[] unit(double[] a) {
        double length = Math.sqrt(dot(a, a));
        return length < 1e-9 ? new double[] {1, 0, 0} : scale(a, 1 / length);
    }
}
