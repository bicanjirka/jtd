package td.ui.board;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.place.PondShape;
import td.ui.render.EffectLook;
import td.ui.render.SplashDraw;
import td.ui.tower.BlastPen;
import td.ui.tower.BlastShapes;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Paints a pond leaping over its banks: its middle heaves up and bursts into a crown, a swell runs out over the ground to
 * all it wets, gobs come down round it, and the wet dries from its edge in while the pond, its bank laid bare, fills again.
 * In cells round the pond's middle.
 */
final class SplashArt {

    /** In seconds: how long the swell runs to its reach, and how long after it turns back its crest is gone. */
    private static final double RUNS = SplashDraw.RUNS;
    private static final double CREST_LASTS = 0.18;
    /** In seconds after its water is home: when the ground it left is dry. */
    private static final double DRY = 1.65;
    /** The water running back: how many streaks of it, over what share of its way each is drawn out, how deep its edge is cut. */
    private static final int STREAKS = 22;
    private static final double DRAWN_OUT = 0.34;
    private static final double EDGE_CUT = 0.1;
    /** How the pond brims over as the water is home: in seconds how long, and how far over its bank, as a share of its width. */
    private static final double BRIMS = 0.7;
    private static final double OVER_BANK = 0.17;
    /** The rings on the pond after that: how many, and in seconds how far apart. */
    private static final int RINGS = 3;
    private static final double RINGS_APART = 0.24;
    /** The crown: when the heave bursts into it, how long it stands, and how high. */
    private static final double HEAVES = 0.14;
    /** How long the heave stands, in the time it takes to burst, and what of its width it has as it is back in the pond. */
    private static final double HEAVE_LASTS = 1.8;
    private static final double SUNK_WIDE = 0.45;
    private static final double CROWN_LASTS = 1.0;
    private static final double CROWN_HIGH = 2.5;
    /** Its fingers on its far side and its near one, and how flat its ring lies. */
    private static final int FAR = 6;
    private static final int NEAR = 5;
    private static final double FLAT = 0.45;
    /** The share of its time after which the crown falls back into the pond, and in seconds, how long the ripple there runs. */
    private static final double FALLS_BACK = 0.7;
    private static final double RIPPLES = 0.7;
    private static final int GOBS = 17;
    /** Into how many tongues the swell's crest breaks. */
    private static final int TONGUES = 15;
    private static final int EDGE_POINTS = 44;
    private static final double HAIRLINE = 0.03;
    /** How low the pond falls, as a share of its width, in seconds when it has fallen, and at what share of the water's way back it fills. */
    private static final double LOW = 0.6;
    private static final double FALLEN = 0.2;
    private static final double FILLS_FROM = 0.45;

    /** The water thrown up out of the pond before it bursts, in cells round the pond's middle: whole, its body, its lights. */
    private static final double[][] HEAVE = {{-1.3, 0.1}, {-1.34, -0.3}, {-1.12, -0.72}, {-0.84, -0.74}, {-0.66, -1.16}, {-0.34, -1.56}, {0.02, -1.46},
        {0.22, -1.12}, {0.44, -1.18}, {0.74, -1.02}, {0.9, -0.62}, {1.16, -0.56}, {1.32, -0.2}, {1.24, 0.3}, {0.72, 0.8}, {-0.05, 0.94}, {-0.75, 0.88},
        {-1.18, 0.56}};
    private static final double[][] HEAVE_BODY = {{-1.2, 0.06}, {-1.24, -0.28}, {-1.06, -0.62}, {-0.78, -0.62}, {-0.6, -1.04}, {-0.34, -1.42}, {-0.04, -1.32},
        {0.16, -0.96}, {0.42, -1.04}, {0.64, -0.9}, {0.8, -0.5}, {1.06, -0.44}, {1.12, -0.1}, {0.8, 0.2}, {0.4, 0.05}, {0.02, 0.32}, {-0.42, 0.1}, {-0.8, 0.34}};
    private static final double[][][] HEAVE_LIT = {{{-0.66, -0.78}, {-0.5, -1.14}, {-0.32, -1.32}, {-0.14, -1.2}, {-0.18, -0.72}, {-0.3, -0.3}, {-0.44, -0.12}, {-0.52, -0.4}},
        {{0.3, -0.86}, {0.46, -0.94}, {0.58, -0.76}, {0.56, -0.42}, {0.42, -0.2}, {0.34, -0.5}}, {{-1.14, -0.3}, {-1, -0.52}, {-0.88, -0.44}, {-0.92, -0.16}, {-1.04, -0.02}}};
    private static final double[][][] HEAVE_CREST = {{{-0.62, -1.06}, {-0.46, -1.36}, {-0.28, -1.48}, {-0.08, -1.4}, {-0.24, -1.32}, {-0.44, -1.18}},
        {{0.28, -1.08}, {0.46, -1.12}, {0.66, -0.98}, {0.48, -1}}, {{-1.24, -0.4}, {-1.12, -0.64}, {-0.94, -0.68}, {-1.06, -0.54}}, {{0.96, -0.54}, {1.14, -0.48}, {1.22, -0.24}, {1.08, -0.4}}};

    private final BlastPen pen;
    private final SplashDraw splash;
    private final double reach;
    private final double t;

    private SplashArt(BlastPen pen, SplashDraw splash) {
        this.pen = pen;
        this.splash = splash;
        this.reach = splash.reach();
        this.t = splash.seconds();
    }

    static void paint(Graphics2D g2, SplashDraw splash) {
        BlastPen.round(g2, splash.x(), splash.y(), splash.cell(), pen -> {
            SplashArt art = new SplashArt(pen, splash);
            if (splash.lies()) {
                art.ground();
            } else {
                art.air();
            }
        });
    }

    private void ground() {
        this.wet();
        this.bank();
        this.runsBack();
        this.brims();
        this.ripple();
        this.swell();
        for (int i = 0; i < GOBS; i++) {
            this.ring(new Gob(this.splash.seed(), i, this.reach));
        }
    }

    /** The ground it wets: all it reaches, then drying from there in. */
    private void wet() {
        double out = this.reach * Easing.out(this.t / RUNS);
        double dry = this.splash.home() + DRY;
        double dried = Easing.inOut(this.splash.home() - 0.2, dry, this.t);
        double left = 1 - Easing.inOut(dry - 0.5, dry, this.t);
        double bays = out * 0.13 * Math.min(1, 6 * dried) * (1 - dried);
        Shape wet = dried <= 0 ? BlastPen.circle(0, 0, out) : this.shore(out * (1 - dried) + 0.6 * bays, bays);
        this.pen.fill(wet, EffectLook.POND_WET, 0.5 * left);
        for (int i = 0; i < 9; i++) {
            double r = out * (1 - dried) * (0.35 + 0.55 * Noise.of(71, i));
            this.pen.fill(BlastShapes.streak(r, i * 2.4, 0.5 + 0.4 * Noise.of(72, i), 0.09), EffectLook.POND_LIT,
                    0.3 * Easing.inOut(0.5, 1, this.splash.back()) * (1 - Easing.inOut(0, 0.55, dried)));
        }
    }

    /** How full the pond stands, 1 to its brim. */
    private double level() {
        return 1 - (1 - LOW) * Math.min(Easing.inOut(this.t / FALLEN), 1 - Easing.inOut(FILLS_FROM, 1, this.splash.back()));
    }

    /** The bank the water has left. */
    private void bank() {
        double level = this.level();
        if (level >= 0.995) {
            return;
        }
        Path2D.Double brim = PondShape.water(this.splash.wide(), this.splash.tall());
        Shape dry = BlastShapes.ring(new Path2D.Double(brim), AffineTransform.getScaleInstance(level, level).createTransformedShape(brim));
        this.pen.fill(dry, EffectLook.POND_BED, 1);
        double lower = level + (1 - level) * 0.45;
        Path2D.Double step = new Path2D.Double(AffineTransform.getScaleInstance(lower, lower).createTransformedShape(brim));
        this.pen.fill(BlastShapes.ring(step, AffineTransform.getScaleInstance(level, level).createTransformedShape(brim)), EffectLook.POND_BED_DARK, 1);
        double edge = level + 0.035;
        Path2D.Double shine = new Path2D.Double(AffineTransform.getScaleInstance(edge, edge).createTransformedShape(brim));
        this.pen.fill(BlastShapes.ring(shine, AffineTransform.getScaleInstance(level, level).createTransformedShape(brim)), EffectLook.POND_LIT, 0.5);
    }

    /** The rings that run out over the pond once the water is home. */
    private void ripple() {
        for (int i = 0; i < RINGS; i++) {
            double p = (this.t - this.splash.home() - i * RINGS_APART) / RIPPLES;
            if (p > 0 && p < 1) {
                double out = Math.min(this.splash.wide(), this.splash.tall()) * 0.36 * this.level() * (0.2 + 0.8 * Easing.out(p));
                this.pen.fill(oval(out, out * FLAT * 1.4, 0.09 * (1 - p) + 0.02), EffectLook.POND_LIT, 0.85 * (1 - p));
            }
        }
    }

    /** A flat ring, {@code thick} at its sides. */
    private static Shape oval(double wide, double tall, double thick) {
        double in = Math.max(0, wide - thick);
        double low = Math.max(0, tall - thick * 0.7);
        return BlastShapes.ring(new Path2D.Double(new Ellipse2D.Double(-wide, -tall, wide * 2, tall * 2)), new Ellipse2D.Double(-in, -low, in * 2, low * 2));
    }

    /**
     * The water that lies out to its reach and runs back into the pond: a clear sheet with an uneven edge, deeper the more of
     * it has gathered, and streaks of it that run in with whom it carries.
     */
    private void runsBack() {
        double back = this.splash.back();
        if (back >= 1) {
            return;
        }
        // It is one with the pond before its edge is there.
        double lies = Easing.inOut(RUNS * 0.5, this.splash.ebbs(), this.t) * (1 - Easing.inOut(0.8, 0.97, back));
        double cut = EDGE_CUT * this.splash.edge() * Easing.inOut(0, 0.3, back);
        Shape sheet = this.shore(this.splash.edge() + cut * 0.6, cut);
        this.pen.fill(sheet, EffectLook.POND_WATER, lies * (0.3 + 0.35 * back));
        this.pen.fill(BlastShapes.ring(new Path2D.Double(sheet), this.shore(this.splash.edge() + cut * 0.6 - 0.07, cut * 1.12)), EffectLook.POND_LIT,
                0.7 * Easing.inOut(0.02, 0.2, back) * lies);
        for (int i = 0; i < STREAKS; i++) {
            this.streak(i, back);
        }
    }

    /** One streak of it, from where it lay to the pond, as long as it is fast. */
    private void streak(int i, double back) {
        double from = this.reach * (0.4 + 0.45 * Noise.of(this.splash.seed() + 11, i));
        double a = 2 * Math.PI * (i + 0.8 * Noise.of(this.splash.seed() + 12, i)) / STREAKS;
        double fast = 4 * back * (1 - back);
        double head = 0.9 + (from - 0.9) * (1 - back);
        double tail = Math.min(this.splash.edge() - 0.35, head + (from - 0.9) * DRAWN_OUT * 1.6 * fast);
        double half = (0.022 + 0.03 * Noise.of(this.splash.seed() + 13, i)) * Math.min(1, 1.6 * fast);
        if (half < 0.008 || tail - head < 6 * half) {
            return;
        }
        // Thickest in its middle and bent a little, so it runs neither way by its shape alone.
        double bend = 0.16 * (Noise.of(this.splash.seed() + 14, i) - 0.5);
        double middle = (head + tail) / 2;
        double[][] points = {BlastShapes.at(a, head), BlastShapes.at(a + bend + half / middle, middle), BlastShapes.at(a, tail),
            BlastShapes.at(a + bend - half / middle, middle)};
        this.pen.fill(FlatShapes.smooth(points), i % 3 == 0 ? EffectLook.POND_CREST : EffectLook.POND_LIT, 0.55);
    }

    /** The pond brimming over as the water is home: over its bank and back, its edge lit. */
    private void brims() {
        double p = (this.t - this.splash.home() + BRIMS * 0.25) / BRIMS;
        if (p <= 0 || p >= 1) {
            return;
        }
        double over = 1 + OVER_BANK * Math.sin(Math.PI * Easing.out(p));
        double seen = Easing.inOut(0, 0.25, p) * (1 - Easing.inOut(0.55, 1, p));
        Path2D.Double water = PondShape.water(this.splash.wide(), this.splash.tall());
        Path2D.Double spilt = new Path2D.Double(AffineTransform.getScaleInstance(over, over).createTransformedShape(water));
        this.pen.fill(spilt, EffectLook.POND_WATER, 0.6 * seen);
        this.pen.fill(BlastShapes.ring(spilt, AffineTransform.getTranslateInstance(0.015, -0.03).createTransformedShape(
                AffineTransform.getScaleInstance(over - 0.025, over - 0.04).createTransformedShape(water))), EffectLook.POND_LIT, 0.9 * seen);
    }

    /**
     * The water running out over the ground: a clear sheet that thins from behind, a hairline exactly as far out as it has
     * run, and its pale crest just inside that, which breaks into tongues as it stops there.
     */
    private void swell() {
        double run = Easing.out(this.t / RUNS);
        double out = 1 + (this.reach - 1) * run;
        double spent = Easing.inOut(RUNS * 0.8, this.splash.ebbs() + CREST_LASTS, this.t);
        if (spent >= 1 || this.t <= 0) {
            return;
        }
        Path2D.Double edge = new Path2D.Double(BlastPen.circle(0, 0, out));
        this.pen.fill(BlastShapes.ring(edge, this.shore(out - (0.5 + 1.7 * run) * (1 - spent * 0.85), 0.75 * run * (1 - spent * 0.7))),
                EffectLook.POND_WATER, 0.5 * (1 - spent));
        this.pen.fill(this.tongues(out, 0.52, spent, 3), EffectLook.POND_LIT, 0.8 * (1 - Easing.inOut(0.5, 1, spent)));
        this.pen.fill(this.tongues(out, 0.24, Math.min(1, spent * 1.35), 5), EffectLook.POND_CREST, 0.95 * (1 - Easing.inOut(0.45, 0.9, spent)));
        this.pen.fill(BlastShapes.ring(new Path2D.Double(BlastPen.circle(0, 0, out)), BlastPen.circle(0, 0, out - HAIRLINE)), EffectLook.POND_LIT,
                0.7 * (1 - Easing.inOut(0.6, 1, spent)));
    }

    /** The inner side of the sheet, about {@code in} from the middle: bays and points as deep as {@code deep}, no two alike. */
    private Shape shore(double in, double deep) {
        double turned = this.splash.seed() % 7;
        double[][] points = new double[EDGE_POINTS][];
        for (int i = 0; i < EDGE_POINTS; i++) {
            double a = 2 * Math.PI * i / EDGE_POINTS;
            double bay = 0.5 * Math.sin(2 * a + turned) + 0.42 * Math.sin(3 * a + 1.7 * turned + this.t) + 0.36 * Math.sin(5 * a - turned)
                    + 0.3 * Math.sin(9 * a + 2 * turned - 2 * this.t);
            points[i] = BlastShapes.at(a, Math.max(0.05, in - deep * (0.6 + bay)));
        }
        return FlatShapes.smooth(points);
    }

    /**
     * The crest of a swell {@code out} from the middle, {@code thick} at most: tongues of unlike length and thickness, close
     * together while it runs and drawing in and apart as it is {@code spent}.
     */
    private Shape tongues(double out, double thick, double spent, int kind) {
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        double each = 2 * Math.PI / TONGUES;
        for (int i = 0; i < TONGUES; i++) {
            double large = Noise.of(this.splash.seed() + kind, i);
            double half = each * (0.62 + 0.55 * large) * (1 - spent * (0.95 - 0.35 * large));
            double middle = each * (i + 0.7 * Noise.of(this.splash.seed() + kind, 40 + i));
            double wide = thick * (0.25 + large) * (1 - 0.55 * spent);
            double at = out - 0.04 - (0.3 + 0.4 * spent) * Noise.of(this.splash.seed() + kind, 80 + i) * thick * 1.6;
            if (half > 0.01) {
                all.append(tongue(at, middle, half, wide), false);
            }
        }
        return all;
    }

    /** One of them, {@code half} to its ends from {@code middle} in radians, its belly inward and nearer one end. */
    private static Shape tongue(double at, double middle, double half, double wide) {
        double[][] points = {BlastShapes.at(middle - half, at - wide * 0.2), BlastShapes.at(middle - half * 0.5, at), BlastShapes.at(middle, at),
            BlastShapes.at(middle + half * 0.5, at), BlastShapes.at(middle + half, at - wide * 0.35), BlastShapes.at(middle + half * 0.45, at - wide),
            BlastShapes.at(middle - half * 0.1, at - wide * 0.55), BlastShapes.at(middle - half * 0.55, at - wide * 0.5)};
        return FlatShapes.smooth(points);
    }

    private void air() {
        double heave = this.t / HEAVES;
        double p = (this.t - HEAVES * 0.5) / CROWN_LASTS;
        if (p > 0 && p < 1) {
            this.crown(p, true, 1);
            this.crown(p, false, 1);
        }
        if (heave < HEAVE_LASTS) {
            this.heave(Math.sin(heave / HEAVE_LASTS * Math.PI));
            // It rises before the crown and sinks behind the crown's near side.
            this.crown(p, false, Easing.inOut(HEAVE_LASTS / 2, 0.8 * HEAVE_LASTS, heave));
        }
        for (int i = 0; i < GOBS; i++) {
            new Gob(this.splash.seed(), i, this.reach).paint(this.pen, this.t);
        }
    }

    /** The water thrown up out of its middle, whole yet: shoulders of unlike height over the pond's own edge, its lit crest broken. */
    private void heave(double risen) {
        AffineTransform kept = this.pen.g().getTransform();
        // Past its height it sinks back whole, its near side with it, into the foot of the crown.
        double stands = this.t < HEAVES * HEAVE_LASTS / 2 ? 1 : risen;
        this.pen.g().scale(this.level() * this.splash.wide() / 3 * (SUNK_WIDE + (1 - SUNK_WIDE) * stands), 1);
        this.pen.fill(heaped(HEAVE, risen, stands), EffectLook.POND_DEEP, 1);
        this.pen.fill(heaped(HEAVE_BODY, risen, stands), EffectLook.POND_WATER, 1);
        for (double[][] lit : HEAVE_LIT) {
            this.pen.fill(heaped(lit, risen, stands), EffectLook.POND_LIT, 1);
        }
        for (double[][] crest : HEAVE_CREST) {
            this.pen.fill(heaped(crest, risen, stands), EffectLook.POND_CREST, 1);
        }
        this.pen.g().setTransform(kept);
    }

    /** {@code points} with what lies over the ground {@code risen} so far, and what lies before that as far as it {@code stands}. */
    private static Shape heaped(double[][] points, double risen, double stands) {
        double[][] at = new double[points.length][];
        for (int i = 0; i < at.length; i++) {
            at[i] = new double[] {points[i][0], points[i][1] * (points[i][1] < 0 ? risen : stands)};
        }
        return FlatShapes.smooth(at);
    }

    /**
     * The crown, its far side behind its near one, both on one foot of water: fingers standing up out of a ring that opens,
     * then falls back and draws in to nothing on the pond.
     */
    private void crown(double p, boolean far, double seen) {
        double falls = Easing.inOut(FALLS_BACK, 1, p);
        double high = CROWN_HIGH * Math.pow(4 * p * (1 - p), 0.8) * (1 - Easing.inOut(0.42, 0.97, p));
        double open = (0.75 + 0.6 * Easing.out(p / FALLS_BACK)) * (1 - falls);
        if (open < 0.03 || seen <= 0) {
            return;
        }
        if (far) {
            this.pen.fill(new Ellipse2D.Double(-open, -open * FLAT, open * 2, open * 2 * FLAT), EffectLook.POND_WATER, 1);
            this.pen.fill(this.fingers(open, high * 0.95, true, 0), EffectLook.POND_DEEP, 1);
            this.pen.fill(this.fingers(open, high * 0.7, true, 0.06), EffectLook.POND_WATER, 1);
            return;
        }
        this.pen.fill(this.fingers(open, high * 0.8, false, 0), EffectLook.POND_WATER, seen);
        this.pen.fill(this.fingers(open * 0.97, high * 0.52, false, 0.05), EffectLook.POND_LIT, seen);
        this.pen.fill(this.fingers(open * 0.95, high * 0.2, false, 0.05), EffectLook.POND_CREST, 0.9 * seen);
        this.beads(open, high * 0.95, true, p);
        this.beads(open, high * 0.8, false, p);
    }

    /** The drops that let go of the fingers' tips, higher over them the longer the crown stands. */
    private void beads(double open, double high, boolean far, double p) {
        double loose = Easing.inOut(0.12, 0.8, p);
        for (int i = 1; i < 2 * (far ? FAR : NEAR); i += 2) {
            double[] tip = this.finger(open, high, far, 0, i);
            double r = (0.1 + 0.05 * Noise.of(this.splash.seed(), 160 + i)) * (1 - 0.5 * loose) * Easing.inOut(0.08, 0.2, p) * (1 - Easing.inOut(0.6, 0.85, p));
            double x = tip[0] * (1 + 0.12 * loose);
            double y = tip[1] - 0.5 * loose;
            double tail = Math.min(1, 5 * r / Math.max(0.01, 0.1 + 0.5 * loose));
            this.pen.fill(BlastShapes.drop(x, y, x + (tip[0] - x) * tail, y + (0.1 + 0.5 * loose) * tail, r), far ? EffectLook.POND_WATER : EffectLook.POND_LIT, 1);
        }
    }

    /** Half of the crown's fingers, the far half or the near one, {@code high} at most. */
    private Shape fingers(double open, double high, boolean far, double in) {
        int n = far ? FAR : NEAR;
        double[][] points = new double[2 * n + 1 + 5][];
        for (int i = 0; i <= 2 * n; i++) {
            points[i] = this.finger(open, high, far, in, i);
        }
        for (int k = 0; k < 5; k++) {
            double a = Math.PI * (k + 0.5) / 5;
            points[2 * n + 1 + k] = new double[] {Math.cos(a) * open, Math.sin(a) * open * FLAT};
        }
        return FlatShapes.smooth(points);
    }

    /** The {@code i}th point along that half's upper edge: a finger's tip where it is odd, else the web between two. */
    private double[] finger(double open, double high, boolean far, double in, int i) {
        double a = Math.PI + Math.PI * i / (2 * (far ? FAR : NEAR));
        boolean tip = i % 2 == 1;
        double noise = Noise.of(this.splash.seed() + (far ? 5 : 9), i);
        double up = high * (tip ? 0.6 + 0.4 * noise : 0.34 + 0.1 * noise);
        double out = open * (1 - in) * (1 + 0.42 * up / CROWN_HIGH * (tip ? 1.3 : 1));
        double depth = (far ? 1 : -1) * Math.sin(a) * open * FLAT;
        return new double[] {Math.cos(a) * out, depth - up * (0.55 + 0.45 * Math.abs(Math.sin(a)))};
    }

    private void ring(Gob gob) {
        double after = (this.t - gob.lands()) / 0.4;
        if (after <= 0 || after >= 1) {
            return;
        }
        double[] at = gob.at(1);
        double r = 0.12 + 0.3 * Easing.out(after);
        Path2D.Double ring = new Path2D.Double(new Ellipse2D.Double(at[0] - r, at[1] - r * 0.6, r * 2, r * 1.2));
        double hole = r * (0.55 + 0.45 * after);
        this.pen.fill(BlastShapes.ring(ring, new Ellipse2D.Double(at[0] - hole, at[1] - hole * 0.6, hole * 2, hole * 1.2)), EffectLook.POND_LIT, 0.9 * (1 - after));
    }

    /** A gob of water thrown out of the crown: its way, when it leaves and when it comes down. */
    private record Gob(double angle, double far, double high, double leaves, double lands, double size) {

        Gob(int seed, int i, double reach) {
            this(2 * Math.PI * (i + 0.7 * Noise.of(seed, i)) / GOBS, reach * (0.35 + 0.6 * Noise.of(seed, 20 + i)),
                    1.5 + 1.5 * Noise.of(seed, 40 + i), 0.05 + 0.13 * Noise.of(seed, 60 + i), 0.65 + 0.4 * Noise.of(seed, 80 + i),
                    0.13 + 0.1 * Noise.of(seed, 100 + i));
        }

        double[] at(double k) {
            // It leaves off the upper edge of the water thrown up, and comes down on the ground.
            double left = (1 - k) * (1 - k);
            double out = this.far * k;
            return new double[] {Math.cos(this.angle) * (out + 0.7 * left), Math.sin(this.angle) * (out + 0.2 * left) - 1.25 * left - 4 * this.high * k * (1 - k)};
        }

        void paint(BlastPen pen, double t) {
            double k = (t - this.leaves) / (this.lands - this.leaves);
            if (k <= 0 || k >= 1) {
                return;
            }
            double[] head = this.at(k);
            double[] tail = this.at(Math.max(0, k - 0.13));
            double r = this.size * (0.7 + 0.3 * k);
            pen.fill(BlastShapes.drop(head[0], head[1], tail[0], tail[1], r), EffectLook.POND_WATER, 1);
            pen.fill(BlastShapes.drop(head[0] - r * 0.15, head[1] - r * 0.15, tail[0], tail[1], r * 0.62), EffectLook.POND_CREST, 1);
        }
    }
}
