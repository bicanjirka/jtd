package td.ui.tower;

import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * What each fire is shaped like on its {@link FlameWedge}: oil licks in long tongues, a dragon's breath rolls in
 * billows behind a torn front, a daemon's fire closes in hooked talons, and a yeti's breath drives a front of ice needles
 * before gusts of mist. Every shape fills its band at its true width, and moves by less than it shows in every frame.
 */
final class FlameShapes {

    private static final int EDGE_POINTS = 10;

    private FlameShapes() {
    }

    private static double hash(long seed, long i) {
        return TowerLifeArt.hash(seed, i);
    }

    private static double wave(double phase) {
        return Math.sin(phase);
    }

    // ---- tongues: oil, and every band

    /** A front of {@code n} licking tongues on a band, dipping to {@code valley} of the reach between their tips at {@code tip}. */
    static void tongues(Path2D path, FlameWedge w, double band, int n, double valley, double tip, double t, double ripple) {
        double slot = 2 * band / n;
        edge(path, w, band, valley, t, ripple, -1);
        for (int i = 0; i < n; i++) {
            double phase = t * 6.5 + hash(w.seed(), i) * 6.28;
            double centre = -band + slot * (i + 0.5);
            double lean = slot * (0.2 * wave(phase) + 0.08 * wave(phase * 1.7 + 1));
            // The outermost tips lean no further than the band is wide.
            double at = Math.clamp(centre + lean, -band, band);
            double out = w.at(tip * (1 + 0.035 * wave(phase * 1.3 + i * 2.1)));
            double left = -band + slot * i;
            double right = left + slot;
            double next = w.at(valley * (1 + 0.04 * wave(phase * 0.9 + 2)));
            double belly = w.at(valley + (tip - valley) * 0.55);
            w.quad(path, belly, left + slot * 0.04 + lean * 0.2, out, at);
            w.quad(path, belly, right - slot * 0.04 + lean * 0.2, i == n - 1 ? w.at(valley) : next, right);
        }
        edge(path, w, band, valley, t, ripple, 1);
        path.closePath();
    }

    /** One side of a band: from the nozzle out to {@code end} for side -1, and back for side 1. */
    private static void edge(Path2D path, FlameWedge w, double band, double end, double t, double ripple, int side) {
        for (int k = 0; k <= EDGE_POINTS; k++) {
            double s = end * (side < 0 ? k : EDGE_POINTS - k) / EDGE_POINTS;
            double r = w.at(s);
            double a = side * w.angle(r, band) * (1 - ripple * s * (0.5 + 0.5 * wave(s * 11 - t * 9 + side)));
            if (side < 0 && k == 0) {
                w.move(path, r, a);
            } else {
                w.line(path, r, a);
            }
        }
    }

    /** One tongue as wide as its band, closing to a point at the reach. */
    static void tongue(Path2D path, FlameWedge w, double band, double closes, double tip, double t) {
        double sway = band * 0.35 * wave(t * 7 + w.seed());
        double out = w.at(tip * (1 + 0.02 * wave(t * 8.3 + w.seed())));
        edge(path, w, band, closes, t, 0.1, -1);
        double belly = w.at(closes + (tip - closes) * 0.6);
        w.quad(path, belly, -band * 0.95, out, sway);
        w.quad(path, belly, band * 0.95, w.at(closes), band);
        edge(path, w, band, closes, t, 0.1, 1);
        path.closePath();
    }

    /** The lit petals inside oil's tongues: one up each, from the nozzle, so the flame reads as a few long tongues. */
    static void petals(Path2D path, FlameWedge w, double band, int n, double width, double tip, double t) {
        double slot = 2 * band / n;
        for (int i = 0; i < n; i++) {
            double phase = t * 6.5 + hash(w.seed(), i) * 6.28;
            double centre = -band + slot * (i + 0.5);
            double lean = slot * (0.2 * wave(phase) + 0.08 * wave(phase * 1.7 + 1));
            petal(path, w, centre, lean, slot * width * (0.84 + 0.3 * hash(w.seed() + 3, i)) / 2,
                    tip * (0.8 + 0.2 * hash(w.seed() + 4, i)) * (1 + 0.05 * wave(phase * 1.3 + i * 2.1)), phase);
        }
    }

    private static void petal(Path2D path, FlameWedge w, double centre, double lean, double half, double tip, double phase) {
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k <= EDGE_POINTS; k++) {
                double u = (side < 0 ? k : EDGE_POINTS - k) / (double) EDGE_POINTS;
                double r = w.at(tip * u);
                double full = w.angle(r, w.half()) / w.half();
                double fat = Math.sin(Math.PI * Math.pow(u, 0.62)) * (0.35 + 0.65 * u);
                double a = (centre + lean * u * u + half * 0.25 * u * wave(phase - u * 5)) * full + side * half * fat * full;
                if (side < 0 && k == 0) {
                    w.move(path, r, a);
                } else {
                    w.line(path, r, a);
                }
            }
        }
        path.closePath();
    }

    // ---- a dragon's billows

    private static final int ROWS = 5;
    /** How far out the billows roll before only the torn front goes on. */
    private static final double BILLOWS_OUT = 0.8;

    /** Which part of each rolling puff is drawn: its body, or the crescent of light on its crown. */
    enum Puff {
        BODY,
        CROWN
    }

    /** The rolling puffs of a dragon's breath across a band, each about {@code cells} wide. */
    static void billows(Path2D path, FlameWedge w, double band, double cells, double t, Puff part) {
        int n = w.across(band, cells, 2);
        double slot = 2 * band / n;
        for (int k = 0; k < ROWS; k++) {
            double run = (double) k / ROWS + t * 0.7;
            double s = run - Math.floor(run);
            // A row keeps its puffs for its whole way out: every second row lies between the puffs of the one before.
            int roll = (int) Math.floor(run) * ROWS - k;
            boolean between = n > 1 && Math.floorMod(roll, 2) == 1;
            int count = between ? n + 1 : n;
            for (int i = 0; i < count; i++) {
                double big = 0.82 + 0.3 * hash(w.seed() + roll * 31L, i);
                double centre = between ? -band + slot * i : -band + slot * (i + 0.5);
                billow(path, w, band, s + 0.05 * (hash(w.seed() + roll * 13L, i) - 0.5), centre, slot * big, part);
            }
        }
    }

    private static void billow(Path2D path, FlameWedge w, double band, double s, double centre, double slot, Puff part) {
        double r = w.at(Math.clamp(BILLOWS_OUT * (0.06 + 0.98 * s), 0, 1));
        double open = w.angle(r, band) / band;
        // It rolls up as it leaves the nozzle and is spent as it breaks on the front.
        double grown = Math.min(1, Math.max(0, s) * 5) * Math.min(1, Math.max(0, 1 - s) * 6);
        double puff = 0.7 * slot * open * r * Math.sqrt(grown);
        if (puff <= 0) {
            return;
        }
        r = Math.min(r, w.at(BILLOWS_OUT) - puff * 0.98);
        double widest = Math.max(0, w.angle(r, band) - puff * 0.98 / r);
        double a = Math.clamp(centre * open, -widest, widest);
        double cx = w.px(r, a);
        double cy = w.py(r, a);
        switch (part) {
            case BODY -> disc(path, cx - puff * 0.1, cy - puff * 0.16, puff * 0.86);
            case CROWN -> crescent(path, cx - puff * 0.1, cy - puff * 0.16, puff * 0.76);
        }
    }

    private static void disc(Path2D path, double x, double y, double radius) {
        path.append(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2), false);
    }

    /** A crescent of light along the top left of a puff. */
    private static void crescent(Path2D path, double x, double y, double radius) {
        double from = Math.toRadians(172);
        double to = Math.toRadians(318);
        int points = 9;
        for (int k = 0; k <= points; k++) {
            double a = from + (to - from) * k / points;
            double px = x + Math.cos(a) * radius;
            double py = y + Math.sin(a) * radius;
            if (k == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        double middle = (from + to) / 2;
        path.quadTo(x + Math.cos(middle) * radius * 0.25, y + Math.sin(middle) * radius * 0.25,
                x + Math.cos(from) * radius, y + Math.sin(from) * radius);
        path.closePath();
    }

    /** What lies under the billows, so no floor shows between them: the cone, its front bulging. */
    static void swell(Path2D path, FlameWedge w, double band, double tip, double t) {
        edge(path, w, band, tip, t, 0.08, -1);
        int n = w.across(band, 0.5, 2);
        double slot = 2 * band / n;
        for (int i = 0; i < n; i++) {
            double out = w.at(tip * (1.1 + 0.03 * wave(t * 5 + i * 2.3 + w.seed())));
            w.quad(path, out, -band + slot * (i + 0.5), w.at(tip), -band + slot * (i + 1));
        }
        edge(path, w, band, tip, t, 0.08, 1);
        path.closePath();
    }

    // ---- a daemon's talons

    /** Hooked talons along the front, closing on the axis and opening again, and thorns running out along the sides. */
    static void talons(Path2D path, FlameWedge w, double band, int n, double valley, double tip, double t) {
        double slot = 2 * band / n;
        thorns(path, w, band, valley, t, -1);
        double grasp = 0.5 + 0.5 * wave(t * 4.2 + w.seed());
        for (int i = 0; i < n; i++) {
            double left = -band + slot * i;
            double right = left + slot;
            double centre = left + slot / 2;
            double toAxis = Math.abs(centre) < slot * 0.1 ? (w.seed() % 2 == 0 ? 0.7 : -0.7) : -Math.signum(centre);
            double hook = toAxis * slot * (0.22 + 0.26 * grasp);
            double out = w.at(tip * (1 - 0.05 * grasp + 0.02 * wave(t * 5 + i * 1.9)));
            double cut = w.at(valley * (1 + 0.05 * wave(t * 4.2 + i * 1.3)));
            double shoulder = w.at(valley + (tip - valley) * 0.7);
            double inside = w.at(valley + (tip - valley) * 0.22);
            // The back of a talon bows out and its inside is hollow, so its point hooks toward the axis.
            boolean hooksRight = toAxis > 0;
            w.quad(path, hooksRight ? shoulder : inside, hooksRight ? left + slot * 0.08 : centre + slot * 0.12, out, centre + hook);
            w.quad(path, hooksRight ? inside : shoulder, hooksRight ? centre - slot * 0.12 : right - slot * 0.08,
                    i == n - 1 ? w.at(valley) : cut, right);
        }
        thorns(path, w, band, valley, t, 1);
        path.closePath();
    }

    private static final int THORNS = 3;

    private static void thorns(Path2D path, FlameWedge w, double band, double end, double t, int side) {
        int points = THORNS * 6;
        double shift = t * 1.1 + side * 0.23;
        for (int k = 0; k <= points; k++) {
            double s = end * (side < 0 ? k : points - k) / points;
            double r = w.at(s);
            double run = s / end * THORNS - shift;
            double along = run - Math.floor(run);
            // Slow out to the thorn's point, then quickly back under it; none where the sides begin and end.
            double out = along < 0.8 ? along / 0.8 : (1 - along) / 0.2;
            double deep = 0.2 * Math.sin(Math.PI * Math.min(1, s / end));
            double a = side * w.angle(r, band) * (1 - deep * (1 - out * out));
            if (side < 0 && k == 0) {
                w.move(path, r, a);
            } else {
                w.line(path, r, a);
            }
        }
    }

    /** The lit blade up each talon. */
    static void blades(Path2D path, FlameWedge w, double band, int n, double width, double tip, double t) {
        double slot = 2 * band / n;
        double grasp = 0.5 + 0.5 * wave(t * 4.2 + w.seed());
        for (int i = 0; i < n; i++) {
            double centre = -band + slot * (i + 0.5);
            double toAxis = Math.abs(centre) < slot * 0.1 ? (w.seed() % 2 == 0 ? 0.7 : -0.7) : -Math.signum(centre);
            petal(path, w, centre, toAxis * slot * (0.2 + 0.26 * grasp), slot * width / 2, tip * (1 - 0.05 * grasp),
                    t * 4.2 + i * 1.3);
        }
    }

    // ---- a yeti's frost

    /** Straight ice needles of uneven length along the front, longest as a gust arrives. */
    static void needles(Path2D path, FlameWedge w, double band, double cells, int least, double valley, double tip,
            double gust) {
        int n = w.across(band, cells, least);
        double slot = 2 * band / n;
        w.move(path, w.from(), -w.angle(w.from(), band));
        straight(path, w, band, valley, -1);
        double arrived = Math.pow(Math.max(0, Math.cos((gust - 0.05) * Math.PI)), 2);
        for (int i = 0; i < n; i++) {
            double longest = 0.35 + 0.65 * hash(w.seed() + 5, i);
            if (i % 2 == 0) {
                longest = 0.75 + 0.25 * longest;
            }
            double out = valley + (tip - valley) * longest * (0.72 + 0.28 * arrived);
            double centre = -band + slot * (i + 0.5 + 0.24 * (hash(w.seed() + 9, i) - 0.5));
            w.line(path, w.at(out), centre);
            double dip = valley * (0.97 + 0.05 * hash(w.seed() + 11, i));
            w.line(path, w.at(i == n - 1 ? valley : dip), -band + slot * (i + 1));
        }
        straight(path, w, band, valley, 1);
        path.closePath();
    }

    private static void straight(Path2D path, FlameWedge w, double band, double end, int side) {
        double[] stops = {0, 0.1, 0.2, 0.36, end};
        for (int k = 0; k < stops.length; k++) {
            double r = w.at(stops[side < 0 ? k : stops.length - 1 - k]);
            w.line(path, r, side * w.angle(r, band));
        }
    }

    /** A gust of mist on its way out, {@code gone} of it: a bank of puffs across the cone, thinning as it arrives. */
    static void gust(Path2D path, FlameWedge w, double gone, int pulse) {
        double s = 0.04 + 0.86 * (1 - Math.pow(1 - gone, 1.6));
        double grown = Math.min(1, gone * 6) * Math.min(1, (1 - gone) * 3);
        int n = w.across(w.half(), 0.36, 4);
        double slot = 2 * w.half() / n;
        for (int i = 0; i < n; i++) {
            // The same puffs all their way out, uneven as breath is.
            double h = hash(w.seed() + pulse * 17L, i);
            double r = Math.max(w.cell() * 0.05, w.at(Math.max(0, s - 0.08 * hash(w.seed() + pulse * 29L, i))));
            double open = w.angle(r, w.half()) / w.half();
            double radius = 0.85 * slot * open * r * grown * (0.7 + 0.6 * h);
            r = Math.min(r, w.to() * 0.9 - radius);
            double widest = Math.max(0, w.angle(r, w.half()) - radius / r);
            double a = Math.clamp((-w.half() + slot * (i + 0.5)) * open, -widest, widest);
            if (radius > 0) {
                path.append(new Ellipse2D.Double(w.px(r, a) - radius, w.py(r, a) - radius, radius * 2, radius * 2), false);
            }
        }
    }
}
