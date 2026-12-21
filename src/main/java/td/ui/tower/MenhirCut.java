package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.TowerLooks;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.DoubleStream;

/**
 * An Obelisk's menhir cut in flat faces, and the measures it is built on, in cells: how high its footing stands, how
 * thick Tier IV makes its masses, how tall the stone stands and how broad and deep it is at its foot. An old standing
 * stone, broad to the front and rounded over the top, its rune cut large and dark into its broad face. Each tier changes
 * one part: two grooves round the crown, as if the stone had rung; a heavier stone; a broad foot sunk into the slab; four
 * small stones round it.
 */
record MenhirCut(int tier, double z, double k, double height, double wide, double deep) {

    private static final Color OBELISK = TowerLooks.color(TowerLook.OBELISK);
    static final Color STONE = BeingPainter.mix(new Color(0x4e4b5c), OBELISK, 0.3);
    /** The rune is cut dark into the stone, its lower lip catching the light. */
    static final Color GROOVE = new Color(0x17151f);
    private static final Color LIP = BeingPainter.mix(STONE, Color.WHITE, 0.2);
    private static final double LIP_DROP = 0.45;

    static final int GIRDLE_TIER = 1;
    static final int HEAVY_TIER = 2;
    static final int FOOT_TIER = 3;
    /** Tier IV thickens the stone by this share of how much it thickens the footing, so that it stays taller than broad. */
    private static final double GREAT_SHARE = 0.4;

    /**
     * The stone's section: eight corners round its middle in plan, the broad face toward the viewer between the second
     * and the third, and how far out each lies against the ellipse, so that the stone is worn and not turned.
     */
    private static final double[] CORNERS = {-15, 15, 55, 125, 165, 195, 235, 305};
    private static final double FACE_FROM = 55;
    private static final double FACE_TO = 125;
    /** The wear changes up the stone by this much, so that no edge runs straight from foot to crown. */
    private static final double WEATHER = 0.07;
    private static final double[] WORN = {0.84, 1.1, 1, 1, 0.88, 1.12, 0.84, 1.08};
    /** Up the stone, as shares of its height, how wide each ring of its faces is, and how far it leans left. */
    private static final double[] RINGS = {0, 0.38, 0.72, 0.88, 1};
    private static final double[] SPREAD = {1, 0.95, 0.86, 0.66, 0.32};
    /** From Tier I two grooves run round the crown: where each starts up the stone, how high it is, how deep it cuts. */
    private static final double[] GROOVES = {0.735, 0.815};
    private static final double GROOVE_HIGH = 0.055;
    private static final double GROOVE_IN = 0.84;
    /** Lit, a groove shines along this share of its floor, so that the two stay two. */
    private static final double LIT_SHARE = 0.6;
    /** How far a groove's lips lie from its floor's edges, up and down the stone. */
    private static final double GROOVE_LIP = 0.005;
    private static final double[] LEAN = {0, 0.022, 0.045, 0.07, 0.085};
    /** The stone's rings with the grooves cut in: each groove's lip, its floor's two edges, its other lip. */
    private static final double[] GIRDLED = girdled();

    /** Over its shoulder the stone's top slopes down to the right, this share of its height across its breadth. */
    private static final double SLANT_FROM = 0.72;
    private static final double SLANT = 0.09;
    /** A dark rim on the slab round the stone's foot parts it from the footing, this much wider than the foot. */
    private static final double RIM = 1.14;
    private static final Color RIM_SHADE = new Color(0x2a2833);
    /** Tier IV's small stones: where each stands round the stone, how far out on the footing, and how tall. */
    private static final double[] RING_ANGLES = {38, 142, 218, 322};
    private static final double[] RING_TALL = {0.17, 0.2, 0.22, 0.18};
    private static final double RING_OUT = 0.84;

    /** The rune stands between these shares of the stone's height, and this share of its face's breadth either side. */
    private static final double RUNE_FROM = 0.16;
    private static final double RUNE_TO = 0.7;
    private static final double RUNE_ACROSS = 0.99;
    private static final double STROKE = 0.034;
    /** From Tier III the stone flares this much wider into the slab, from this share of the way up it. */
    /** How much of the Shadow rune's disc is eclipsed, and how finely its curves are cut. */
    private static final double ECLIPSED = 0.4;
    private static final int ARC_STEPS = 10;
    private static final double FLARE = 1.46;
    private static final double FOOT_HIGH = 0.08;

    static MenhirCut of(int tier) {
        int tall = Math.min(tier, WorkPose.TIERS - 2);
        double k = WorkFooting.thick(tier);
        double heavy = (tier >= HEAVY_TIER ? 1.24 : 1) * (1 + (k - 1) * GREAT_SHARE);
        return new MenhirCut(tier, WorkFooting.top(tier), k, 0.8 + 0.12 * tall, 0.15 * heavy, 0.105 * heavy);
    }

    /** Where the rune's middle is: on the broad face, half way up the rune. */
    BeingPoint rune() {
        double up = this.z + this.height * (RUNE_FROM + RUNE_TO) / 2;
        return new BeingPoint(0, faceY(up) + 0.004, up);
    }

    /** What lies round the stone on its footing: the dark rim at its foot, and from Tier IV four small stones. */
    void body(BeingSketch b) {
        double flare = this.tier >= FOOT_TIER ? FLARE : 1;
        rim(b, 0, 0, this.z, this.wide * flare * RIM, this.deep * flare * RIM);
        if (this.tier == WorkPose.TIERS - 1) {
            double out = WorkFooting.footprint(this.tier) * RING_OUT;
            for (int i = 0; i < RING_ANGLES.length; i++) {
                double a = Math.toRadians(RING_ANGLES[i]);
                double x = out * Math.cos(a);
                double y = out * Math.sin(a);
                rim(b, x, y, this.z, 0.062 * RIM, 0.046 * RIM);
                stone(b, x, y, this.z, RING_TALL[i], 0.062, 0.046, i + 1, false, false);
            }
        }
    }

    /** The stone itself, from Tier I with its grooves. */
    void stone(BeingSketch b) {
        stone(b, 0, 0, this.z, this.height, this.wide, this.deep, 0, this.tier >= GIRDLE_TIER, this.tier >= FOOT_TIER);
    }

    /**
     * {@code look}'s rune cut into the broad face, a dark groove over its lit lip. It lies over the stone, never in its
     * picture: a short low stroke would sort behind the tall face it is cut into.
     */
    void cutRune(BeingSketch b, TowerLook look) {
        double stroke = STROKE * this.k;
        runes(b, look, LIP, stroke, -stroke * LIP_DROP);
        runes(b, look, GROOVE, stroke * 0.9, 0);
    }

    /** The grooves' floors lit in {@code color}, laid over the stone. */
    void litGrooves(BeingSketch b, Color color) {
        BeingPoint middle = new BeingPoint(0, 0, this.z + this.height * 0.5);
        for (double from : GROOVES) {
            double inset = GROOVE_HIGH * (1 - LIT_SHARE) / 2;
            List<double[]> lo = ring(0, 0, this.z, this.height, this.wide, this.deep, from + inset, 0);
            List<double[]> hi = ring(0, 0, this.z, this.height, this.wide, this.deep, from + GROOVE_HIGH - inset, 0);
            for (int i = 0; i < CORNERS.length; i++) {
                int j = (i + 1) % CORNERS.length;
                b.facet(color, true, middle.x(), middle.y(), middle.z(), List.of(lo.get(i), lo.get(j), hi.get(j), hi.get(i)));
            }
        }
    }

    /** {@code look}'s rune lit in {@code color}, as wide as it is cut. */
    void litRune(BeingSketch b, TowerLook look, Color color) {
        runes(b, look, color, STROKE * this.k, 0);
    }

    /** The rune in {@code ink}, {@code stroke} wide: for a rune lit over the stone. */
    private void runes(BeingSketch b, TowerLook look, Color ink, double stroke, double drop) {
        Glyph g = Glyph.on(this, b, ink, stroke, drop);
        if (look == TowerLook.RUNE_OF_AGES) {
            g.ring(0.95, 0.9, 0, 0);
            g.ring(0.62, 0.6, -0.12, -0.1);
            g.ring(0.3, 0.3, -0.2, -0.17);
        } else if (look == TowerLook.RUNE_OF_STILLNESS) {
            g.line(-0.9, 0.85, -0.4, 0.38);
            g.line(0.9, 0.85, 0.4, 0.38);
            g.line(-0.9, -0.85, -0.4, -0.38);
            g.line(0.9, -0.85, 0.4, -0.38);
            g.dot(0, 0, stroke * 1.6, ink);
        } else if (look == TowerLook.RUNE_OF_SHADOW) {
            g.crescent(0.95, ECLIPSED);
        } else {
            g.line(0, -1, 0, 1);
            g.line(-0.8, 0.4, 0, 1, 0.8, 0.4);
        }
    }

    /** How far forward the broad face stands at height {@code up}. */
    double faceY(double up) {
        double share = (up - this.z) / this.height;
        return this.deep * Math.sin(Math.toRadians(FACE_FROM)) * spreadAt(share);
    }

    double lean(double up) {
        return this.height * interpolate(LEAN, (up - this.z) / this.height);
    }

    private static double spreadAt(double share) {
        return interpolate(SPREAD, share);
    }

    private static double interpolate(double[] values, double share) {
        for (int i = 1; i < RINGS.length; i++) {
            if (share <= RINGS[i]) {
                double t = (share - RINGS[i - 1]) / (RINGS[i] - RINGS[i - 1]);
                return values[i - 1] + (values[i] - values[i - 1]) * Math.max(0, t);
            }
        }
        return values[values.length - 1];
    }

    /**
     * A standing stone on ({@code x, y}) from {@code z0}, {@code tall} high, {@code wide} broad and {@code deep} deep at its
     * foot, rounded over its top, worn by {@code worn}'s turn of the pattern.
     */
    private static void stone(BeingSketch b, double x, double y, double z0, double tall, double wide, double deep, int worn,
            boolean girdled, boolean footed) {
        BeingPoint middle = new BeingPoint(x, y, z0 + tall * 0.45);
        double[] shares = girdled ? GIRDLED : RINGS;
        double flare = footed ? FLARE : 1;
        List<double[]> lo = ring(x, y, z0, tall, wide * flare, deep * flare, shares[0], worn);
        if (footed) {
            List<double[]> foot = ring(x, y, z0, tall, wide, deep, FOOT_HIGH, worn);
            // the flare faces up and out, so its inside lies under the slab, not in the stone above it
            sides(b, new BeingPoint(x, y, z0 - tall), lo, foot, STONE);
            lo = foot;
        }
        for (int r = 1; r < shares.length; r++) {
            boolean floor = girdled && isFloor(shares[r - 1]);
            double in = floor || girdled && isFloor(shares[r]) ? GROOVE_IN : 1;
            List<double[]> hi = ring(x, y, z0, tall, wide * in, deep * in, shares[r], worn);
            sides(b, middle, lo, hi, floor ? GROOVE : STONE);
            lo = hi;
        }
        b.flatFacet(STONE, middle, lo);
    }

    /**
     * How far out along {@code radians} the stone meets its slab, in cells: past its flare from Tier III. Its section
     * is taken as the ellipse its corners lie near.
     */
    double footAt(double radians) {
        return this.waistAt(radians) * (this.tier >= FOOT_TIER ? FLARE : 1);
    }

    /** How far out along {@code radians} the stone stands above its flare, or on its slab without one, in cells. */
    double waistAt(double radians) {
        double c = Math.cos(radians) / this.wide;
        double s = Math.sin(radians) / this.deep;
        return 1 / Math.sqrt(c * c + s * s);
    }

    /** How high the stone's flare meets it, in cells: on its slab without one. */
    double waistZ() {
        return this.z + (this.tier >= FOOT_TIER ? this.height * FOOT_HIGH : 0);
    }

    /** A flat dark rim on the slab round a stone's foot, {@code wide} and {@code deep} out. */
    private static void rim(BeingSketch b, double x, double y, double z, double wide, double deep) {
        List<double[]> ring = new ArrayList<>(CORNERS.length);
        for (double corner : CORNERS) {
            double a = Math.toRadians(corner);
            ring.add(new double[] {x + wide * Math.cos(a), y + deep * Math.sin(a), z + 0.002});
        }
        b.flatFacet(RIM_SHADE, new BeingPoint(x, y, z - 1), ring);
    }

    /** The faces between two rings of a stone. */
    private static void sides(BeingSketch b, BeingPoint middle, List<double[]> lo, List<double[]> hi, Color color) {
        for (int i = 0; i < CORNERS.length; i++) {
            int j = (i + 1) % CORNERS.length;
            b.flatFacet(color, middle, List.of(lo.get(i), lo.get(j), hi.get(j), hi.get(i)));
        }
    }

    private static double[] girdled() {
        double[] lips = new double[GROOVES.length * 4];
        for (int g = 0; g < GROOVES.length; g++) {
            double from = GROOVES[g];
            double to = from + GROOVE_HIGH;
            System.arraycopy(new double[] {from - GROOVE_LIP, from, to, to + GROOVE_LIP}, 0, lips, 4 * g, 4);
        }
        return DoubleStream.concat(Arrays.stream(RINGS), Arrays.stream(lips)).sorted().toArray();
    }

    /** Whether a groove's floor starts at {@code share} up the stone. */
    private static boolean isFloor(double share) {
        for (double from : GROOVES) {
            if (share == from) {
                return true;
            }
        }
        return false;
    }

    /** The stone's section {@code share} of the way up it: worn but for the broad face's two corners, which stay true. */
    private static List<double[]> ring(double x, double y, double z0, double tall, double wide, double deep, double share,
            int worn) {
        List<double[]> ring = new ArrayList<>(CORNERS.length);
        double shift = -tall * interpolate(LEAN, share);
        double spread = spreadAt(share);
        double slant = SLANT * Math.clamp((share - SLANT_FROM) / (1 - SLANT_FROM), 0, 1);
        for (int i = 0; i < CORNERS.length; i++) {
            double a = Math.toRadians(CORNERS[i]);
            boolean face = CORNERS[i] == FACE_FROM || CORNERS[i] == FACE_TO;
            double f = spread * (face ? 1 : WORN[(i + worn * 3) % WORN.length] * (1 + WEATHER * Math.sin(i * 1.7 + share * 9 + worn)));
            double up = z0 + tall * (share - slant * f * Math.cos(a));
            ring.add(new double[] {x + shift + wide * f * Math.cos(a), y + deep * f * Math.sin(a), up});
        }
        return ring;
    }

    /** A rune's strokes on the broad face, in a box {@code across} wide either side and {@code up} tall either side of {@code mid}. */
    private record Glyph(MenhirCut cut, BeingSketch b, Color ink, double stroke, double across, double mid, double up) {

        /** The rune's strokes in {@code ink} on {@code cut}'s broad face, {@code drop} lower than the rune stands. */
        static Glyph on(MenhirCut cut, BeingSketch b, Color ink, double stroke, double drop) {
            double from = cut.z() + cut.height() * RUNE_FROM + drop;
            double to = cut.z() + cut.height() * RUNE_TO + drop;
            double across = cut.wide() * Math.cos(Math.toRadians(FACE_FROM)) * RUNE_ACROSS;
            return new Glyph(cut, b, ink, stroke, across, (from + to) / 2, (to - from) / 2);
        }

        void line(double... uv) {
            double[] path = new double[uv.length / 2 * 3];
            for (int i = 0; i < uv.length / 2; i++) {
                double z = this.mid + this.up * uv[2 * i + 1];
                path[3 * i] = this.across * uv[2 * i] - this.cut.lean(z);
                path[3 * i + 1] = this.cut.faceY(z) + 0.004;
                path[3 * i + 2] = z;
            }
            this.b.mark(this.ink, this.stroke, new double[] {0, 1, 0.25}, path);
        }

        void ring(double u, double v, double u0, double v0) {
            double[] uv = new double[2 * 17];
            for (int i = 0; i <= 16; i++) {
                double a = 2 * Math.PI * i / 16;
                uv[2 * i] = u0 + u * Math.cos(a);
                uv[2 * i + 1] = v0 + v * Math.sin(a);
            }
            line(uv);
        }

        /**
         * What a disc {@code r} out leaves lit when one as large covers it from the right, {@code covered} of its rim
         * hidden: its own rim round the open side, then back along the covering disc's rim, which passes both tips.
         */
        void crescent(double r, double covered) {
            double tip = Math.PI * covered;
            double over = 2 * r * Math.cos(tip);
            double[] uv = new double[4 * (ARC_STEPS + 1)];
            for (int i = 0; i <= ARC_STEPS; i++) {
                double out = tip + 2 * (Math.PI - tip) * i / ARC_STEPS;
                uv[2 * i] = r * Math.cos(out);
                uv[2 * i + 1] = r * Math.sin(out);
                double in = Math.PI + tip - 2 * tip * i / ARC_STEPS;
                uv[2 * (ARC_STEPS + 1 + i)] = over + r * Math.cos(in);
                uv[2 * (ARC_STEPS + 1 + i) + 1] = r * Math.sin(in);
            }
            line(uv);
        }

        void dot(double u, double v, double width, Color color) {
            double z = this.mid + this.up * v;
            double x = this.across * u - this.cut.lean(z);
            double y = this.cut.faceY(z) + 0.005;
            this.b.mark(color, width, new double[] {0, 1, 0.25}, x, y, z,
                    x + 0.001, y, z + 0.001);
        }
    }
}
