package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The brood's queen, cut in flat planes: a crimson head under a gold crown of five points round a gem, a dark thorax,
 * a long crimson abdomen banded in dark amber, six jointed legs, and two pairs of veined wings of old dark wax held
 * open, a darker amber than any of her brood wears, so she stands out wide and dark among them. Her escort lays white
 * wax cells down the middle of her back. Sealed, she lies outstretched, a
 * flat red shape under a pale crown deep in a flat-cut lump of amber that cracks as it gives; in a broken shell she lies curled up in her own
 * colours. Reborn she stands taller, her wings of fresh pale wax spread wide; in her
 * frenzy she is lean and scorched, her wings beating and her crown burning. She dies sinking fast, the amber closing
 * over her.
 */
final class WardenBeing {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.WARDEN);
    /** Her escort's wax, white, laid on her back in cells. */
    private static final Color WAX = new Color(255, 248, 232);
    /** Her wings' old dark wax, a darker amber than any of her brood wears; reborn, they are fresh and pale. */
    private static final Color WING = new Color(200, 112, 46);
    private static final Color FRESH_WING = new Color(246, 214, 150);
    private static final Color GOLD = new Color(240, 190, 60);
    private static final Color RED = new Color(173, 60, 52);
    private static final Color DEEP = new Color(140, 46, 48);
    private static final Color LEG = new Color(84, 34, 38);
    private static final Color EYES = new Color(255, 226, 130);
    private static final Color CURLED = new Color(52, 22, 30);
    /** How much darker her frenzy burns her. */
    private static final double SCORCHED = 0.45;
    /** How far its outline stands out past the lump she is sealed in, and its middle. */
    private static final double OUTLINE = 1.09;
    private static final double INSIDE_Z = 0.7;
    /**
     * What she is in it, each mass one tone, already as amber dims it, since the planes before her are thin; how large, and how high
     * in it she lies.
     */
    private static final Color HELD = new Color(140, 32, 24);
    private static final Color HELD_WING = new Color(145, 78, 25);
    private static final Color HELD_CROWN = new Color(252, 232, 152);
    private static final Color HELD_EDGE = new Color(119, 57, 24);
    private static final double HELD_SIZE = 0.75;
    static final double HELD_Z = 0.75;
    private static final double HELD_LINE = 0.04;
    /** One side of her shape in it from above, head to sting, and a wing and half a crown beside it: along her and out from her middle. */
    private static final double[][] HELD_BODY = {{0.44, 0.1}, {0.36, 0.18}, {0.2, 0.18}, {0.12, 0.12}, {0.04, 0.2}, {-0.1, 0.18}, {-0.16, 0.13},
        {-0.32, 0.27}, {-0.52, 0.26}, {-0.7, 0.14}, {-0.84, 0.03}};
    private static final double[][] HELD_FOLDED = {{0.0, 0.24}, {-0.06, 0.4}, {-0.36, 0.66}, {-0.64, 0.7}, {-0.7, 0.54}, {-0.5, 0.36}, {-0.22, 0.3}};
    private static final double[][] HELD_POINTS = {{0.45, 0.21}, {0.78, 0.33}, {0.63, 0.12}, {0.86, 0}};
    /** How far below a crack its lit lower lip shows. */
    private static final double CRACK_EDGE = 0.09;
    /** How much further up it the first two run, at her flanks, where only its top is not seen edge-on whichever way she lies. */
    private static final double FIRST_REACH = 1.35;
    /** A crack's jags, each so many sides round the lump and so many bands up it. */
    private static final double[][] CRACK = {{0, 0.3}, {0.2, 0.8}, {-0.12, 1.1}, {0.14, 1.6}, {-0.04, 1.95}};

    private WardenBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.WARDEN, WardenBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        WardenPoses worn = WardenPoses.numbered(pose.body());
        BeingSketch b = switch (worn.form()) {
            case SEALED -> sealed(0, worn.marks());
            case BARE -> curled();
            case FRENZY -> frenzy(pose);
            case GUARD -> walking(pose, worn.marks(), false);
            case REBORN -> walking(pose, worn.marks(), true);
        };
        return b.sinking(Math.min(1, pose.death() * 3));
    }

    /** The queen on the walk: as she came, or reborn, taller, with wider wings and fresh wax. */
    private static BeingSketch walking(BeingPose pose, int plates, boolean reborn) {
        double step = pose.step();
        double bob = 0.03 * Math.abs(step);
        double grow = reborn ? 1.12 : 1.0;
        BeingSketch b = new BeingSketch();
        legs(b, step, 0.14, LEG);
        body(b, bob, grow, RED, DEEP, LOOK.material().dark());
        double spread = reborn ? 1.25 : 1.0;
        for (int side = -1; side <= 1; side += 2) {
            wing(b, side, 1.0 + bob + (reborn ? 0.12 : 0), spread, 1, 0.32, reborn ? FRESH_WING : WING);
        }
        // White hexagonal cells down the middle of her back, between her wings, where nothing covers them.
        double[][] cells = {{-0.24, 1.08}, {-0.5, 1.14}, {-0.76, 1.12}, {-1.0, 1.02}, {-1.22, 0.9}};
        for (int i = 0; i < Math.min(plates, cells.length); i++) {
            double x = cells[i][0] * grow;
            double z = cells[i][1] + bob;
            b.cut(x, 0, z - 0.04, 0.15, x, 0, z + 0.04, 0.15, 6, WAX);
        }
        double hx = 0.5;
        double hz = 0.74 + bob + (reborn ? 0.06 : 0);
        b.head(hx, 0, hz, 0.42, RED, Face.bare(Face.Eyes.glowing(0.08, 0.5, 0.3, EYES)));
        crown(b, hx, hz, reborn ? 1.25 : 1.0, GOLD, GOLD, reborn ? 0.7 : 0.5);
        return b.shadow(1.15 * grow);
    }

    /**
     * Her body cut in flat planes: a dark thorax the legs and wings grow from, and a long crimson abdomen behind it
     * banded in dark amber, which no one of her brood wears.
     */
    private static void body(BeingSketch b, double bob, double grow, Color red, Color deep, Color band) {
        b.cut(new double[] {0.32, 0, 0.72 + bob}, new double[] {-0.28, 0, 0.7 + bob}, new double[] {0.36, 0.4}, new double[] {0.34, 0.38}, 8,
                deep);
        double[][] rings = {{-0.24, 0.62, 0.4, 0.38}, {-0.62 * grow, 0.6, 0.52, 0.46}, {-1.0 * grow, 0.5, 0.44, 0.4},
            {-1.36 * grow, 0.36, 0.1, 0.1}};
        for (int i = 0; i + 1 < rings.length; i++) {
            double[] p = rings[i];
            double[] q = rings[i + 1];
            b.cut(new double[] {p[0], 0, p[1] + bob}, new double[] {q[0], 0, q[1] + bob}, new double[] {p[2] * grow, q[2] * grow},
                    new double[] {p[3] * grow, q[3] * grow}, 8, red);
            if (i < 2) {
                double x = q[0] + 0.05;
                b.cut(new double[] {x + 0.05, 0, q[1] + bob}, new double[] {x - 0.07, 0, q[1] + bob - 0.01},
                        new double[] {q[2] * grow + 0.03, q[2] * grow + 0.03}, new double[] {q[3] * grow + 0.03, q[3] * grow + 0.03}, 8, band);
            }
        }
    }

    /**
     * Six legs jointed to her thorax, each a thigh raised to its knee and a shin down to the ground, swinging {@code swing}
     * at full stride.
     */
    private static void legs(BeingSketch b, double step, double swing, Color color) {
        for (int i = 0; i < 3; i++) {
            double x = 0.24 - 0.24 * i;
            double reach = 0.46 - 0.46 * i;
            for (int side = -1; side <= 1; side += 2) {
                double out = swing * step * side * (i % 2 == 0 ? 1 : -1);
                double kx = x + 0.5 * reach + out;
                double fx = x + reach + 1.6 * out;
                b.limb(x, side * 0.26, 0.56, 0.1, kx, side * 0.6, 0.48, 0.085, color)
                        .limb(kx, side * 0.6, 0.48, 0.08, fx, side * 0.78, 0.04, 0.055, color);
            }
        }
    }

    /**
     * A pair of wings on {@code side} held open from her back at {@code z}, {@code spread} wide and {@code length} long:
     * opaque wax, veined, the fore wing over the darker hind.
     */
    private static void wing(BeingSketch b, int side, double z, double spread, double length, double lift, Color wax) {
        double[][] fore = {{0.06, 0.2}, {-0.16, 0.52}, {-0.6, 0.86}, {-1.0, 0.96}, {-1.12, 0.78}, {-0.74, 0.46}, {-0.26, 0.22}};
        double[][] hind = {{-0.2, 0.2}, {-0.5, 0.44}, {-0.92, 0.6}, {-1.08, 0.48}, {-0.9, 0.3}, {-0.48, 0.18}};
        for (double[][] outline : List.of(fore, hind)) {
            for (double[] p : outline) {
                p[0] *= length;
            }
        }
        Color vein = BeingPainter.mix(wax, LOOK.material().dark(), 0.6);
        leaf(b, side, hind, z - 0.06, spread * 0.92, lift, BeingPainter.mix(wax, LOOK.material().dark(), 0.3), vein);
        leaf(b, side, fore, z, spread, lift, wax, vein);
    }

    /** One wing through {@code outline} ({@code x}, out) rising {@code lift} toward its edge, a vein run from its root to its tip. */
    private static void leaf(BeingSketch b, int side, double[][] outline, double z, double spread, double lift, Color wax, Color vein) {
        List<double[]> face = new ArrayList<>();
        double cx = 0;
        double cy = 0;
        for (double[] p : outline) {
            cx += p[0] / outline.length;
            cy += p[1] / outline.length;
        }
        for (double[] p : outline) {
            face.add(new double[] {p[0], side * p[1] * spread, z + lift * (p[1] - outline[0][1])});
        }
        b.facet(wax, true, cx, side * cy * spread, z - 1, face);
        double[] root = face.get(0);
        double[] bend = face.get(2);
        double[] tip = face.get(3);
        b.mark(vein, 0.04, new double[] {0, 0, 1}, root[0], root[1], root[2] + 0.02, bend[0], bend[1], bend[2] + 0.02, tip[0], tip[1],
                tip[2] + 0.02);
    }

    /** A gold crown on her head: a band, five points standing up round it to {@code top}, and a gem in their midst. */
    private static void crown(BeingSketch b, double hx, double hz, double top, Color gold, Color gem, double glow) {
        b.cut(hx, 0, hz + 0.28, 0.27, hx, 0, hz + 0.44, 0.3, 10, gold);
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5;
            double x = hx + 0.26 * Math.cos(a);
            double y = 0.26 * Math.sin(a);
            b.cut(x, y, hz + 0.42, 0.08, hx + 0.3 * Math.cos(a), 0.3 * Math.sin(a), hz + top, 0.015, 4, gold);
        }
        b.lamp(hx, 0, hz + 0.6, 0.13, gem).halo(hx, 0, hz + 0.6, 0.5, gem, glow);
    }

    /**
     * Curled up as her walking self lies down where her shell broke: her head bowed under its crown, her banded abdomen tucked
     * under her, her wings folded close along her back and her legs drawn in.
     */
    private static BeingSketch curled() {
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                double x = 0.2 - 0.2 * i;
                b.limb(x, side * 0.22, 0.34, 0.07, x + 0.1, side * 0.42, 0.08, 0.05, LEG);
            }
        }
        b.cut(new double[] {0.26, 0, 0.42}, new double[] {-0.16, 0, 0.44}, new double[] {0.3, 0.34}, new double[] {0.28, 0.32}, 8, DEEP);
        double[][] rings = {{-0.14, 0.44, 0.36, 0.34}, {-0.4, 0.36, 0.38, 0.32}, {-0.42, 0.14, 0.3, 0.12}, {-0.16, 0.08, 0.1, 0.06}};
        for (int i = 0; i + 1 < rings.length; i++) {
            double[] p = rings[i];
            double[] q = rings[i + 1];
            b.cut(new double[] {p[0], 0, p[1]}, new double[] {q[0], 0, q[1]}, new double[] {p[2], q[2]}, new double[] {p[3], q[3]}, 8, RED);
            if (i < 2) {
                b.cut(new double[] {q[0] + 0.03, 0, q[1] + 0.03}, new double[] {q[0] - 0.03, 0, q[1] - 0.03},
                        new double[] {q[2] + 0.03, q[2] + 0.03}, new double[] {q[3] + 0.03, q[3] + 0.03}, 8, LOOK.material().dark());
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            wing(b, side, 0.82, 0.42, 0.56, -0.08, WING);
        }
        double hx = 0.4;
        double hz = 0.32;
        b.head(hx, 0, hz, 0.32, RED, Face.bare(Face.Eyes.dark(0.07, 0.5, 0.3, CURLED)));
        crown(b, hx - 0.06, hz - 0.08, 0.72, GOLD, GOLD, 0.3);
        return b.shadow(0.9);
    }

    /** She lying headed {@code facing} in the amber that has closed over her for good. */
    static Being entombed(double facing) {
        return sealed(facing, 0).done();
    }

    /** She lying there as she fell, in her own colours, before the amber has come over her. */
    static Being uncovered(double facing) {
        return new BeingSketch().turned(facing, her -> held(her, RED, WING, CURLED)).shadow(0.6).done();
    }

    /** The outline of the lump alone. */
    static Being lump() {
        BeingSketch b = new BeingSketch();
        for (int band = 0; band < AmberLump.BANDS; band++) {
            for (int side = 0; side < AmberLump.SIDES; side++) {
                outlined(b, band, side);
            }
        }
        return skirted(b).done();
    }

    /**
     * Held in a whole lump of amber: the planes of its far side behind her, a dark outline standing out past them, and its near
     * ones before her, see-through, so that she shows in it, and {@code cracks} pairs of cracks over them. A plane shows
     * only the side turned to the eye, so each is laid as it is seen from outside and as it is seen from within. She lies
     * {@code facing} from where the lump does.
     */
    private static BeingSketch sealed(double facing, int cracks) {
        BeingSketch b = new BeingSketch().turned(facing, her -> held(her, HELD, HELD_WING, HELD_EDGE));
        for (int band = 0; band < AmberLump.BANDS; band++) {
            for (int side = 0; side < AmberLump.SIDES; side++) {
                outlined(b, band, side);
                within(b, AmberLump.BODY, AmberLump.lapping(band, side));
                without(b, AmberLump.sheer(AmberLump.tone(band, side)), AmberLump.plane(band, side, 1));
            }
        }
        skirted(b);
        b.facet(AmberLump.BODY, true, 0, 0, -1, AmberLump.foot());
        without(b, AmberLump.sheer(AmberLump.BODY), AmberLump.top());
        cracked(b, cracks);
        return b.shadow(1.1);
    }

    /** The dark that stands out past the lump's plane on {@code side} of {@code band}. */
    private static void outlined(BeingSketch b, int band, int side) {
        within(b, AmberLump.DARK, AmberLump.plane(band, side, OUTLINE));
    }

    /** The dark that stands out past its foot. */
    private static BeingSketch skirted(BeingSketch b) {
        for (int side = 0; side < AmberLump.SIDES; side++) {
            b.facet(AmberLump.DARK, true, 0, 0, -1, AmberLump.skirt(side, OUTLINE));
        }
        return b;
    }

    /**
     * Her shape in the amber as she lies at rest, seen from above: head, waist and long abdomen in one crimson, her wings
     * folded beside it and her crown before it. No two masses lie over each other, since which is nearer turns with her.
     */
    private static void held(BeingSketch b, Color red, Color folded, Color line) {
        List<double[]> body = new ArrayList<>();
        List<double[]> crown = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            List<double[]> wing = new ArrayList<>();
            for (double[] p : HELD_FOLDED) {
                wing.add(new double[] {p[0], side * p[1], HELD_Z});
            }
            b.facet(folded, true, 0, 0, -1, wing);
        }
        round(body, HELD_BODY);
        round(crown, HELD_POINTS);
        b.facet(red, true, 0, 0, -1, body);
        b.facet(HELD_CROWN, true, 0, 0, -1, crown);
        for (double[] band : new double[][] {{-0.34, 0.25}, {-0.54, 0.23}}) {
            b.mark(line, HELD_LINE, new double[] {0, 0, 1}, band[0], -band[1], HELD_Z, band[0], band[1], HELD_Z);
        }
        double[] edge = new double[3 * crown.size() + 3];
        for (int i = 0; i <= crown.size(); i++) {
            System.arraycopy(crown.get(i % crown.size()), 0, edge, 3 * i, 3);
        }
        b.mark(line, HELD_LINE, new double[] {0, 0, 1}, edge);
        b.grow(0, HELD_SIZE, HELD_Z);
    }

    /** Adds the outline whose one side is {@code half}, from its front back and forward again on the other side. */
    private static void round(List<double[]> outline, double[][] half) {
        for (double[] p : half) {
            outline.add(new double[] {p[0], p[1], HELD_Z});
        }
        for (int i = half.length - 1; i >= 0; i--) {
            if (half[i][1] > 0) {
                outline.add(new double[] {half[i][0], -half[i][1], HELD_Z});
            }
        }
    }

    /** The outer side of the plane through {@code corners}. */
    private static void without(BeingSketch b, Color color, List<double[]> corners) {
        b.facet(color, true, 0, 0, INSIDE_Z, corners);
    }

    /** The inner side of that plane. */
    private static void within(BeingSketch b, Color color, List<double[]> corners) {
        double[] past = new double[3];
        for (double[] corner : corners) {
            for (int i = 0; i < past.length; i++) {
                past[i] += 2 * corner[i] / corners.size();
            }
        }
        b.facet(color, true, past[0], past[1], past[2] - INSIDE_Z, corners);
    }

    /**
     * Cracks over the lump, two a step, spread round it so some face the eye whichever way she lies: each a jag from its rim
     * up to a shoulder, the first two on over it, round her and not over her, a dark seam with a bright edge along it.
     */
    private static void cracked(BeingSketch b, int cracks) {
        for (int i = 0; i < 2 * cracks; i++) {
            int side = 1 + i % 2 * AmberLump.SIDES / 2 + i / 2;
            // A second one on a side runs beside the first.
            double across = (i < AmberLump.SIDES ? 0.25 : 0.7) + 0.1 * (i % 2);
            double[] path = new double[3 * CRACK.length];
            for (int p = 0; p < CRACK.length; p++) {
                double[] at = onLump(side + across + CRACK[p][0], (CRACK[p][1] + 0.1 * (i % 3)) * (i < 2 ? FIRST_REACH : 1));
                System.arraycopy(at, 0, path, 3 * p, 3);
            }
            double angle = 2 * Math.PI * (side + across) / AmberLump.SIDES;
            double[] facing = {Math.cos(angle), Math.sin(angle), 0.7};
            double[] below = path.clone();
            for (int z = 2; z < below.length; z += 3) {
                below[z] -= CRACK_EDGE;
            }
            b.mark(AmberLump.LIGHT, 0.05, facing, below).mark(AmberLump.DARK, 0.065, facing, path);
        }
    }

    /** A point on the lump {@code around} it in sides and {@code up} it in bands. */
    private static double[] onLump(double around, double up) {
        int side = (int) Math.floor(around);
        int band = Math.min((int) up, AmberLump.BANDS - 1);
        List<double[]> plane = AmberLump.plane(band, side, 1);
        double s = around - side;
        double t = up - band;
        double[] at = new double[3];
        for (int i = 0; i < at.length; i++) {
            at[i] = (1 - t) * ((1 - s) * plane.get(0)[i] + s * plane.get(1)[i]) + t * ((1 - s) * plane.get(3)[i] + s * plane.get(2)[i]);
        }
        return at;
    }

    /** Lean and scorched dark: her wings beating up and down as she runs, her crown burning in her last light. */
    private static BeingSketch frenzy(BeingPose pose) {
        double step = pose.step();
        double bob = 0.06 * Math.abs(step);
        Color red = BeingPainter.mix(RED, CURLED, SCORCHED);
        Color deep = BeingPainter.mix(DEEP, CURLED, SCORCHED);
        Color burning = LOOK.light(true);
        BeingSketch b = new BeingSketch();
        legs(b, step, 0.26, LEG);
        body(b, bob, 0.9, red, deep, LOOK.material().dark());
        double beat = Math.abs(Math.sin(2 * Math.PI * pose.gait()));
        for (int side = -1; side <= 1; side += 2) {
            wing(b, side, 1.0 + bob, 0.82 + 0.16 * beat, 1, 0.3 + 0.9 * beat, BeingPainter.mix(BeingPainter.mix(WING, CURLED, SCORCHED), burning, 0.25));
        }
        double hx = 0.52;
        double hz = 0.76 + bob;
        b.head(hx, 0, hz, 0.4, red, Face.bare(Face.Eyes.glowing(0.09, 0.5, 0.3, burning)));
        crown(b, hx, hz, 1.15, BeingPainter.mix(GOLD, burning, 0.6), burning, 0.85);
        return b.shadow(1.05);
    }
}
