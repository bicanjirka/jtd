package td.ui.tower;

import td.ui.paint.Tones;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.tower.TowerFoundations.Build;
import td.ui.tower.TowerFoundations.Life;

import java.awt.Color;
import java.awt.Shape;

import static td.ui.tower.TowerFoundations.LIFT;
import static td.ui.tower.TowerFoundations.alpha;
import static td.ui.tower.TowerFoundations.at;
import static td.ui.tower.TowerFoundations.box;
import static td.ui.tower.TowerFoundations.circ;
import static td.ui.tower.TowerFoundations.colour;
import static td.ui.tower.TowerFoundations.cos;
import static td.ui.tower.TowerFoundations.mix;
import static td.ui.tower.TowerFoundations.mv;
import static td.ui.tower.TowerFoundations.ngon;
import static td.ui.tower.TowerFoundations.open;
import static td.ui.tower.TowerFoundations.plinth;
import static td.ui.tower.TowerFoundations.poly;
import static td.ui.tower.TowerFoundations.ring;
import static td.ui.tower.TowerFoundations.rot;
import static td.ui.tower.TowerFoundations.sin;
import static td.ui.tower.TowerFoundations.stone;
import static td.ui.tower.TowerFoundations.tones;

/** The Burst's foundations: the onager, the Stormcaller's tesla coil and the Hexer's oracle ball. */
final class SplashFoundation {

    /** Where each of a discharge's sparks leaves the crown, in degrees. */
    private static final double[] SPARK_BEARINGS = {36, 124, 215, 294};
    /** How far the thrower is turned from north, clockwise in degrees: it throws over the north-east. */
    static final double THROWER_TURN = 35;
    /**
     * The arm: where it pivots on the skein (south of the cell's centre, along the machine), and its angles in degrees
     * above the ground, from pointing back: cocked, being winched down, and slammed into the pad.
     */
    static final double THROWER_PIVOT = 0.05;
    static final double THROWER_COCKED = 24;
    static final double THROWER_WINDING = 75;
    static final double THROWER_THROWN = 123;

    private SplashFoundation() {
    }

    /**
     * A ball as the board's light sees it: a dark disc, its lit body up and to the left, a glint. A ball is the same
     * circle from every side, so it is flat parts at its centre's height, never a solid.
     */
    private static void ball(Build b, double x, double y, double z, double r, Color body) {
        b.flat(circ(x, y, r), z, mix(body, Color.BLACK, 0.5));
        b.flat(circ(x - r * 0.10, y - r * 0.10, r * 0.86), z, body);
        b.flat(circ(x - r * 0.36, y - r * 0.40, r * 0.17), z, mix(body, Color.WHITE, 0.75));
    }

    // ---- Burst: the onager ------------------------------------------------------------------------------------------

    /** A shape drawn along the machine (north is its front) turned to where the machine faces. */
    private static Shape turned(Shape s) {
        return rot(s, THROWER_TURN);
    }

    /** A point along the machine ({@code u} across it, {@code v} back from its centre) on the plan. */
    private static double[] turned(double u, double v) {
        double a = Math.toRadians(THROWER_TURN);
        return new double[] {u * Math.cos(a) - v * Math.sin(a), u * Math.sin(a) + v * Math.cos(a)};
    }

    /** A point of the machine: across and along its cell before it is turned, and its height. */
    private record MachinePoint(double u, double v, double z) {
    }

    /** A beam in the air from one point of the machine to another, a shaded line drawn in screen measures. */
    private static void beam(Build b, MachinePoint from, MachinePoint to, Tones t, double w) {
        double[] p = turned(from.u(), from.v());
        double[] q = turned(to.u(), to.v());
        double z0 = from.z();
        double z1 = to.z();
        b.line(open(p[0], p[1] - LIFT * z0, q[0], q[1] - LIFT * z1), 0, t.shade(), w);
        b.line(open(p[0] - w * 0.18, p[1] - LIFT * z0 - w * 0.18, q[0] - w * 0.18, q[1] - LIFT * z1 - w * 0.18), 0,
                t.highlight(), w * 0.38);
    }

    /**
     * A wooden onager, the cheap stone thrower a village builds, set across its cell to throw over the north-east: two
     * rails on a plank bed, a twisted rope skein between them with a winch at each end, a tall stop frame at the front
     * with a padded crossbar, and one arm with a cup. Cocked, the arm lies back with a stone in its cup; at the throw it
     * stands slammed into the pad; while it reloads it is winched back down and a stone is set in the cup. It never
     * turns: it throws over its front at whatever it picked. The tiers grow it and never ring it: iron bands and
     * spoked winches, then side braces and iron caps, then a banner. A basket of stones beside it, a heap from Tier II.
     */
    static Build thrower(int tier, TowerPose pose) {
        Color burst = colour(TowerLook.SPLASH);
        Tones wood = Tones.of(burst);
        Tones dark = Tones.of(mix(wood.shade(), new Color(0x2a1a16), 0.25));
        Tones plank = Tones.of(mix(wood.shade(), new Color(0x2a1f1c), 0.45));
        Tones arm = Tones.of(mix(burst, new Color(0xe8c8a0), 0.25));
        Tones iron = tones(0x5c5450);
        Tones rope = tones(0xa8916a);
        Tones wicker = tones(0x6e5030);
        Tones rock = tones(0xd8c8c0);
        Tones pad = tones(0xb8a07a);
        Build b = plinth(tier, burst, r -> circ(0, 0, r));
        double z = b.top;
        b.solid(turned(box(0, 0.01, 0.30, 0.42)), z, 0.03, plank);
        z += 0.03;
        for (int i = -1; i <= 1; i += 2) {
            b.flat(turned(box(i * 0.05, 0.01, 0.006, 0.40)), z, plank.shade());
        }
        if (tier >= 1) {
            for (int i = -1; i <= 1; i += 2) {
                b.flat(turned(box(i * 0.143, 0.01, 0.014, 0.42)), z, iron.body());
            }
        }
        double rail = 0.095;
        double frameV = -0.10;
        double frameTop = z + 0.30 + 0.05 * tier;
        double skein = z + 0.035;
        b.solid(turned(box(0, -0.16, rail * 2 + 0.02, 0.04)), z, 0.045, dark);
        for (int s = -1; s <= 1; s += 2) {
            b.solid(turned(box(s * rail, 0.02, 0.045, 0.40)), z, 0.05, dark);
            if (tier >= 1) {
                for (double v : new double[] {-0.04, 0.15}) {
                    b.solid(turned(box(s * rail, v, 0.05, 0.016)), z + 0.05, 0.004, iron);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            b.solid(turned(box(s * rail, frameV, 0.048, 0.048)), z + 0.05, frameTop - z - 0.05, wood);
        }
        if (tier >= 2) {
            for (int s = -1; s <= 1; s += 2) {
                beam(b, new MachinePoint(s * rail, 0.12, z + 0.05), new MachinePoint(s * rail, frameV + 0.02,
                        frameTop - 0.04), dark, 0.03);
            }
        }
        b.solid(turned(box(0, frameV, rail * 2 + 0.08, 0.05)), frameTop, 0.045, wood);
        if (tier >= 2) {
            for (int s = -1; s <= 1; s += 2) {
                b.solid(turned(box(s * (rail + 0.04), frameV, 0.03, 0.056)), frameTop, 0.05, iron);
            }
        }
        b.solid(turned(box(0, frameV + 0.035, 0.12 + 0.01 * tier, 0.03)), frameTop - 0.05, 0.08, pad);
        b.solid(turned(box(0, 0.20, rail * 2 + 0.02, 0.04)), z, 0.045, dark);
        b.solid(turned(box(0, THROWER_PIVOT, rail * 2 - 0.04, 0.065)), skein, 0.055, rope);
        for (int i = 0; i < 4; i++) {
            b.flat(turned(box(-0.054 + i * 0.036, THROWER_PIVOT, 0.008, 0.065)), skein + 0.055, rope.shade());
        }
        for (int s = -1; s <= 1; s += 2) {
            double wu = s * (rail + 0.04);
            double size = tier >= 1 ? 0.11 : 0.08;
            b.solid(turned(box(wu, THROWER_PIVOT, 0.024, size)), z, size, iron);
            if (tier >= 1) {
                double[] c = turned(wu, THROWER_PIVOT);
                double cy = c[1] - LIFT * (z + size / 2);
                b.line(open(c[0] - 0.03, cy - 0.03, c[0] + 0.03, cy + 0.03), 0, iron.highlight(), 0.008);
                b.line(open(c[0] - 0.03, cy + 0.03, c[0] + 0.03, cy - 0.03), 0, iron.highlight(), 0.008);
            }
        }
        double pivotZ = skein + 0.055;
        double length = 0.22 + 0.015 * tier;
        double angle = pose.flash() ? THROWER_THROWN : pose.reload() < 0.25 ? THROWER_WINDING : THROWER_COCKED;
        double a = Math.toRadians(angle);
        double endV = THROWER_PIVOT + Math.cos(a) * length;
        double endZ = pivotZ + Math.sin(a) * length;
        beam(b, new MachinePoint(0, THROWER_PIVOT, pivotZ), new MachinePoint(0, endV, endZ), arm, 0.05 + 0.004 * tier);
        if (tier >= 1) {
            double t = 0.45;
            double[] m = turned(0, THROWER_PIVOT + (endV - THROWER_PIVOT) * t);
            double mz = pivotZ + (endZ - pivotZ) * t;
            b.solid(circ(m[0], m[1], 0.03), mz - 0.01, 0.02, iron);
        }
        double cup = 0.048 + 0.003 * tier;
        double[] e = turned(0, endV);
        b.solid(circ(e[0], e[1], cup), endZ - 0.02, 0.035, dark);
        b.flat(circ(e[0], e[1], cup * 0.68), endZ + 0.015, plank.shade());
        if (!pose.flash() && pose.reload() > 0.5) {
            b.solid(ngon(e[0], e[1], 6, cup * 0.74, 10), endZ + 0.01, 0.04, rock);
        }
        int basket = b.mark();
        double[] k = turned(-0.18, 0.12);
        b.solid(circ(k[0], k[1], 0.05), z - 0.03, 0.06, wicker);
        b.flat(ring(k[0], k[1], 0.05, 0.04), z + 0.03, wicker.highlight());
        for (int i = 0; i < 3; i++) {
            b.solid(mv(at(ngon(0, 0, 6, 0.022, i * 23), 30 + i * 120, 0.02), k[0], k[1]), z + 0.02, 0.03, rock);
        }
        b.around(basket);
        if (tier >= 2) {
            int heap = b.mark();
            for (int i = 0; i < 3; i++) {
                double[] h = turned(0.17 - (i % 2) * 0.03, 0.16 - i * 0.035);
                b.solid(ngon(h[0], h[1], 6, 0.024, i * 31), z - 0.03, 0.035, rock);
            }
            b.around(heap);
        }
        if (tier == 3) {
            int mark = b.mark();
            double[] f = turned(-0.17, -0.13);
            b.solid(circ(f[0], f[1], 0.012), z - 0.03, 0.55, iron);
            b.flat(poly(f[0], f[1] - 0.03, f[0] + 0.12, f[1] - 0.015, f[0], f[1]), z + 0.49, burst);
            b.around(mark);
        }
        b.top = Math.max(frameTop + 0.05, endZ + 0.04);
        return b;
    }

    // ---- Stormcaller: a tesla coil ----------------------------------------------------------------------------------

    /**
     * A tesla coil: a fat primary drum, a tall secondary wound in two coppers so its turns show on its side, and a
     * steel top-load carrying the ball far above the cell. Guard rings and insulator posts come with the tiers.
     */
    static Build stormcaller(int tier, TowerPose pose) {
        Color storm = colour(TowerLook.STORMCALLER);
        Tones copper = tones(0xc98a5c);
        Tones copperDark = tones(0x9a6038);
        Tones iron = tones(0x596074);
        Tones steel = tones(0xdfe6f5);
        Tones blue = Tones.of(storm);
        Build b = plinth(tier, storm, r -> ngon(0, 0, 12, r, 15));
        double r = b.bodyRadius;
        double z = b.top;
        double plate = tier == 1 ? r * 0.86 : r;
        b.solid(ngon(0, 0, 8, plate, 22.5), z, 0.05, iron);
        z += 0.05;
        for (int i = 0; i < 8; i++) {
            b.flat(at(circ(0, 0, 0.013), i * 45, plate * 0.84), z, iron.highlight());
        }
        if (tier == 3) {
            int mark = b.mark();
            for (int i = 0; i < 6; i++) {
                b.solid(at(circ(0, 0, 0.042), 30 + i * 60, r * 0.74), z, 0.20, steel);
                b.flat(at(circ(0, 0, 0.018), 30 + i * 60, r * 0.74), z + 0.20, blue.body());
            }
            b.around(mark);
        }
        double wide = 0.115 + 0.012 * tier;
        b.solid(circ(0, 0, wide), z, 0.07, copper);
        z += 0.07;
        b.solid(circ(0, 0, wide * 0.72), z, 0.05, iron);
        z += 0.05;
        int turns = 9 + 4 * tier;
        double foot = z;
        int column = b.mark();
        for (int i = 0; i < turns; i++) {
            double t = (double) i / (turns - 1);
            b.solid(circ(0, 0, 0.064 - 0.016 * t), z, 0.05, i % 2 == 0 ? copper : copperDark);
            z += 0.05;
        }
        if (tier >= 2) {
            int mark = b.mark();
            b.solid(ring(0, 0, wide + 0.025, wide - 0.012), foot + (z - foot) * 0.30, 0.03, blue);
            b.aroundColumn(column, mark);
        }
        if (tier >= 3) {
            int mark = b.mark();
            b.solid(ring(0, 0, wide - 0.02, wide - 0.05), foot + (z - foot) * 0.66, 0.03, blue);
            b.aroundColumn(column, mark);
        }
        double load = 0.086 + 0.008 * tier;
        b.solid(circ(0, 0, load), z, 0.045, steel);
        z += 0.045;
        boolean charged = pose.has(TowerCue.CHARGED);
        double ball = 0.05 + 0.004 * tier;
        if (charged) {
            b.glow(0, 0, 0.28, z + ball, alpha(storm, 0.75));
        } else {
            b.light(Life.BREATH, 0, 0, z + ball, 0.19, storm);
            b.light(Life.SPARKS, 0, 0, z + ball, 0.34, new Color(0xe6edff));
        }
        ball(b, 0, 0, z + ball, ball, charged ? new Color(0xe8eeff) : storm);
        if (pose.flash()) {
            b.glow(0, 0, 0.22, z + ball, alpha(new Color(0xdfe8ff), 0.8));
            for (double a : SPARK_BEARINGS) {
                b.line(open(cos(a) * 0.05, sin(a) * 0.05, cos(a + 22) * 0.11, sin(a + 22) * 0.11,
                        cos(a - 8) * 0.15, sin(a - 8) * 0.15, cos(a + 10) * 0.21, sin(a + 10) * 0.21), z + ball,
                        new Color(0xe6edff), 0.016);
            }
        }
        b.top = z + ball * 2;
        return b;
    }

    // ---- Hexer: an oracle's ball ------------------------------------------------------------------------------------

    /**
     * An oracle's ball of violet glass held high on an iron stem: claws cradle it, standing stones and tusks come with
     * the tiers. The ball clouds over while idle, glows when its ability waits and flares as it casts.
     */
    static Build hexer(int tier, TowerPose pose) {
        Color hex = colour(TowerLook.HEXER);
        Tones iron = tones(0x555062);
        Tones bone = tones(0xe6dcc4);
        Color glass = mix(hex, new Color(0x3a1c60), 0.45);
        Color lit = Tones.of(hex).highlight();
        Build b = plinth(tier, hex, r -> ngon(0, 0, 12, r, 15));
        double r = b.bodyRadius;
        double z = b.top;
        if (tier == 3) {
            b.line(circ(0, 0, r * 0.94), z, alpha(hex, 0.9), 0.014);
            for (int i = 0; i < 6; i++) {
                b.line(open(cos(i * 60) * r * 0.86, sin(i * 60) * r * 0.86, cos(i * 60) * r, sin(i * 60) * r), z,
                        alpha(hex, 0.9), 0.014);
            }
        }
        int marks = b.mark();
        double standing = tier >= 2 ? 0.16 : 0.10;
        for (int i = 0; i < 3; i++) {
            b.solid(rot(box(0.16, 0, 0.17, 0.034), 90 + i * 120), z, 0.05, iron);
            b.solid(at(ngon(0, 0, 4, tier >= 2 ? 0.052 : 0.044, 20), 30 + i * 120, r * 0.74), z, standing, stone(hex));
            b.flat(at(box(0, 0, 0.012, 0.045), 30 + i * 120, r * 0.74), z + standing,
                    tier >= 2 ? lit : mix(lit, stone(hex).body(), 0.5));
        }
        b.around(marks);
        b.solid(ngon(0, 0, 8, tier >= 2 ? 0.13 : 0.11, 22.5), z, 0.08, iron);
        z += 0.08;
        double stem = 0.42 + 0.20 * tier;
        int twists = (int) Math.round(stem / 0.055);
        for (int i = 0; i < twists; i++) {
            b.solid(ngon(0, 0, 4, 0.052, i * 30), z, stem / twists, i % 2 == 0 ? iron : Tones.of(iron.highlight()));
            z += stem / twists;
        }
        double ball = 0.12 + 0.014 * tier;
        b.solid(circ(0, 0, 0.07), z, 0.03, iron);
        z += 0.03;
        double centre = z + ball * 0.9;
        Tones claw = tier == 3 ? bone : iron;
        for (int i = 0; i < 3; i++) {
            if (sin(-90 + i * 120) < 0) {
                b.solid(at(box(0, 0, 0.05, 0.026), -90 + i * 120, ball * 0.86), z, ball * 0.95, claw);
            }
        }
        boolean charged = pose.has(TowerCue.CHARGED);
        if (charged || pose.flash()) {
            b.glow(0, 0, ball * (pose.flash() ? 2.6 : 2.0), centre, alpha(hex, 0.8));
        } else {
            b.light(Life.BREATH, 0, 0, centre, ball * 1.7, hex);
            b.light(Life.SWIRL, 0, 0, centre, ball * 0.86, lit);
        }
        ball(b, 0, 0, centre, ball, pose.flash() ? mix(lit, Color.WHITE, 0.6) : charged ? lit : glass);
        if (pose.flash()) {
            b.flat(circ(-ball * 1.5, -0.06, 0.02), centre, lit);
            b.flat(circ(ball * 1.3, -0.12, 0.016), centre, lit);
            b.flat(circ(0.05, ball * 1.6, 0.018), centre, lit);
        }
        for (int i = 0; i < 3; i++) {
            if (sin(-90 + i * 120) >= 0) {
                b.solid(at(box(0, 0, 0.05, 0.026), -90 + i * 120, ball * 0.86), z, ball * 0.95, claw);
            }
        }
        b.top = centre + ball;
        return b;
    }
}
