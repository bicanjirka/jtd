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
 * wax cells down the middle of her back. Sealed, she lies curled, her crown bowed and her wings folded, a dark shape in
 * one round drop of amber lit from within, a paler rim round it while it is whole, cracking as it gives; in a broken shell
 * she lies curled the same in her own colours. Reborn she stands taller, her wings of fresh pale wax spread wide; in her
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
    /** The paler rim of a whole shell round the drop's swell, which its cracks lie on: its middle's height and its radius. */
    private static final double RIM_Z = 0.62;
    private static final double RIM_R = 1.03;
    /** How far nearer the eye the drop's swell is sorted than where it shows, so what is inside it is painted under it. */
    private static final double AHEAD = 0.35;
    /** How far round the rim each crack after the one before begins, and how far each jag of one runs, in radians. */
    private static final double CRACK_TURN = 2.4;
    private static final double CRACK_STEP = 0.2;

    private WardenBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.WARDEN, WardenBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        WardenPoses worn = WardenPoses.numbered(pose.body());
        BeingSketch b = switch (worn.form()) {
            case SEALED -> curled(true, worn.marks());
            case BARE -> curled(false, 0);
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
     * Curled up as her walking self lies down: her head bowed under its crown, her banded abdomen tucked under her, her
     * wings folded close along her back and her legs drawn in; dark inside one round drop of whole amber lit from within,
     * under a paler rim and {@code cracks} pairs of cracks, or in her own colours where the shell broke.
     */
    private static BeingSketch curled(boolean whole, int cracks) {
        Color red = whole ? BeingPainter.mix(RED, CURLED, 0.7) : RED;
        Color deep = whole ? CURLED : DEEP;
        Color band = whole ? BeingPainter.mix(LOOK.material().dark(), CURLED, 0.5) : LOOK.material().dark();
        Color wing = whole ? BeingPainter.mix(WING, CURLED, 0.6) : WING;
        Color gold = whole ? BeingPainter.mix(GOLD, CURLED, 0.5) : GOLD;
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                double x = 0.2 - 0.2 * i;
                b.limb(x, side * 0.22, 0.34, 0.07, x + 0.1, side * 0.42, 0.08, 0.05, whole ? CURLED : LEG);
            }
        }
        b.cut(new double[] {0.26, 0, 0.42}, new double[] {-0.16, 0, 0.44}, new double[] {0.3, 0.34}, new double[] {0.28, 0.32}, 8, deep);
        double[][] rings = {{-0.14, 0.44, 0.36, 0.34}, {-0.4, 0.36, 0.38, 0.32}, {-0.42, 0.14, 0.3, 0.12}, {-0.16, 0.08, 0.1, 0.06}};
        for (int i = 0; i + 1 < rings.length; i++) {
            double[] p = rings[i];
            double[] q = rings[i + 1];
            b.cut(new double[] {p[0], 0, p[1]}, new double[] {q[0], 0, q[1]}, new double[] {p[2], q[2]}, new double[] {p[3], q[3]}, 8, red);
            if (i < 2) {
                b.cut(new double[] {q[0] + 0.03, 0, q[1] + 0.03}, new double[] {q[0] - 0.03, 0, q[1] - 0.03},
                        new double[] {q[2] + 0.03, q[2] + 0.03}, new double[] {q[3] + 0.03, q[3] + 0.03}, 8, band);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            wing(b, side, 0.82, 0.42, 0.56, -0.08, wing);
        }
        double hx = 0.4;
        double hz = 0.32;
        b.head(hx, 0, hz, 0.32, red, Face.bare(Face.Eyes.dark(0.07, 0.5, 0.3, CURLED)));
        crown(b, hx - 0.06, hz - 0.08, 0.72, gold, gold, whole ? 0 : 0.3);
        if (!whole) {
            return b.shadow(0.9);
        }
        Color amber = LOOK.material().lit();
        b.lamp(-0.1, 0, 0.7, 0.22, LOOK.light(false))
                .halo(-0.1, 0, 0.7, 1.1, LOOK.light(false), 0.45)
                .glass(0, 0, RIM_Z, 0.98, amber, 0.5, AHEAD)
                .glass(0, 0, RIM_Z, RIM_R, BeingPainter.mix(amber, Color.WHITE, 0.55), 0.2, AHEAD);
        cracked(b, cracks);
        return b.shadow(1.1);
    }

    /**
     * Cracks over the rim, two a step, each a short jag on the face turned one way, spread round it so some face the eye
     * whichever way she lies: a dark seam with a bright edge along it.
     */
    private static void cracked(BeingSketch b, int cracks) {
        Color seam = BeingPainter.mix(LOOK.material().dark(), CURLED, 0.4);
        Color edge = BeingPainter.mix(LOOK.material().lit(), Color.WHITE, 0.7);
        for (int i = 0; i < 2 * cracks; i++) {
            double lon = CRACK_TURN * i;
            double lat = Math.toRadians(i % 3 == 0 ? 8 : i % 3 == 1 ? 30 : -12);
            double[] path = new double[12];
            for (int p = 0; p < 4; p++) {
                double along = p * CRACK_STEP;
                double[] at = onRim(lon + along * (p % 2 == 0 ? 0.6 : -0.6), lat + along);
                System.arraycopy(at, 0, path, 3 * p, 3);
            }
            double[] normal = onRim(lon, lat + 1.5 * CRACK_STEP);
            double[] facing = {normal[0], normal[1] - AHEAD, normal[2] - RIM_Z - AHEAD / BeingPainter.LIFT};
            b.mark(seam, 0.1, facing, path).mark(edge, 0.045, facing, path);
        }
    }

    /** A point on the paler rim at {@code lon} round it and {@code lat} up from its middle, where the rim is sorted. */
    private static double[] onRim(double lon, double lat) {
        return new double[] {RIM_R * Math.cos(lat) * Math.cos(lon), AHEAD + RIM_R * Math.cos(lat) * Math.sin(lon),
            RIM_Z + AHEAD / BeingPainter.LIFT + RIM_R * Math.sin(lat)};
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
