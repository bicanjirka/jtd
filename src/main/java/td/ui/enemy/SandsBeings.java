package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The natives of the sands, made of the hour itself: warm sand, brass, and pale blue glass, with the same dark eyes;
 * each holds sand in glass or sheds it as it goes. Its members: {@link EnemyLook#SANDLING}, {@link EnemyLook#TIMEKEEPER},
 * {@link EnemyLook#GLASS_SENTINEL}, {@link EnemyLook#REAVER}, {@link EnemyLook#KEEPER}.
 */
final class SandsBeings {

    private static final Color SAND = new Color(225, 190, 120);
    private static final Color SAND_DEEP = new Color(190, 150, 88);
    private static final Color BRASS = new Color(205, 170, 95);
    private static final Color BRASS_DEEP = new Color(150, 112, 56);
    private static final Color GLASS = new Color(170, 228, 240);
    private static final Color GLASS_LIGHT = new Color(236, 250, 255);
    private static final Color GOLD = new Color(240, 200, 90);
    /** The sands' eyes, the same on every native. */
    private static final Color EYES = new Color(48, 34, 26);
    /** How many grains hang still in the Keeper's waist while it is held out of time. */
    private static final int HELD_GRAINS = 4;
    private static final Color HANDS = new Color(52, 38, 26);

    private SandsBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.SANDLING, new WalkingDesign(SandsBeings::sandling, Gait.of(2.4, 0)),
                EnemyLook.TIMEKEEPER, new WalkingDesign(SandsBeings::timekeeper, Gait.of(2.4, 0).fine()),
                EnemyLook.GLASS_SENTINEL, new WalkingDesign(SandsBeings::sentinel, Gait.of(2.4, 0)),
                EnemyLook.REAVER, new WalkingDesign(SandsBeings::reaver, Gait.of(2.4, 0).fine()),
                EnemyLook.KEEPER, new WalkingDesign(SandsBeings::keeper, Gait.of(2.4, 0).fine()));
    }

    private static Face sandsFace(double size, double spread, double lift) {
        return Face.bare(Face.Eyes.dark(size, spread, lift, EYES));
    }

    /** Grains falling from {@code (x, y, z)} to the ground, drifting {@code drift} on the way, {@code count} at a time. */
    private static void grains(BeingSketch b, double phase, double x, double y, double z, double drift, int count, double r,
            Color color) {
        for (int i = 0; i < count; i++) {
            double fall = (phase + (double) i / count) % 1;
            b.shed(fall, grain -> grain.ball(x + drift * fall, y, Math.max(r, z * (1 - fall * fall)), r, color));
        }
    }

    /** Glass broken into shards round {@code (0, 0, z)}, flung {@code reach} out and fallen as it goes. */
    private static void shards(BeingSketch b, double gone, double z, double reach, int count, double size, double alpha) {
        double fall = Math.min(1, 1.8 * gone);
        for (int i = 0; i < count; i++) {
            double a = 2 * Math.PI * (i + 0.3 * (i % 3)) / count + 0.4;
            double far = reach * (0.3 + 0.7 * fall) * (0.8 + 0.25 * (i % 3));
            double up = Math.max(size * 0.5, z * (0.5 + 0.25 * (i % 3)) * (1 - fall));
            double x = far * Math.cos(a);
            double y = far * Math.sin(a);
            double turn = a + 1.4 + 0.9 * (i % 2);
            double piece = size * (0.7 + 0.2 * (i % 2));
            b.sheerLimb(x, y, up, piece * 0.7, x + 2.6 * piece * Math.cos(turn), y + 2.6 * piece * Math.sin(turn),
                    up + piece * 0.4 * (1 - fall), piece * 0.1, GLASS, alpha);
        }
    }

    /** A small crown of five points round {@code (x, y, z)}, {@code reach} wide, each {@code point} thick at its foot. */
    private static void crown(BeingSketch b, double x, double y, double z, double reach, double point, Color color) {
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5 + Math.PI / 5;
            double c = Math.cos(a);
            double s = Math.sin(a);
            b.limb(x + reach * c, y + reach * s, z, point, x + (reach + point) * c, y + (reach + point) * s, z + point * 3,
                    point * 0.25, color);
        }
    }

    /**
     * A tiny heap of sand with two eyes and a peak blown back, scurrying on quick feet and shedding grains; it dies by
     * slumping into a pile.
     */
    private static Being sandling(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            double[][] lumps = {{0.1, 0, 0.62, 0.48}, {-0.3, 0.3, 0.32, 0.4}, {-0.3, -0.3, 0.32, 0.4}, {0.32, 0.34, 0.3, 0.36},
                {0.32, -0.34, 0.3, 0.36}, {0.5, 0, 0.36, 0.34}};
            for (int i = 0; i < lumps.length; i++) {
                double[] l = lumps[i];
                double out = 1 + 0.6 * gone;
                double r = l[3] * (1 - 0.25 * gone);
                b.ball(l[0] * out, l[1] * out, Math.max(r * 0.5, l[2] * (1 - gone)), r, i % 2 == 0 ? SAND : SAND_DEEP);
            }
            return b.shadow(0.82 + 0.3 * gone).done();
        }
        double step = pose.step();
        double bob = 0.08 * Math.abs(step);
        b.ball(0.34 + 0.3 * step, 0.34, 0.12, 0.16, SAND_DEEP)
                .ball(0.34 - 0.3 * step, -0.34, 0.12, 0.16, SAND_DEEP);
        grains(b, pose.gait(), -0.8, 0.12, 0.55, -0.4, 2, 0.15, SAND_DEEP);
        double sway = 0.1 * step;
        double tx = -0.34;
        double tz = 1.4 + bob;
        b.ball(0.06, 0, 0.5 + bob, 0.64, SAND)
                .limb(-0.1, sway * 0.5, 0.8 + bob, 0.44, tx, sway, tz, 0.1, SAND);
        if (pose.atLeast(RankLook.ELITE)) {
            b.sheer(-0.56, -0.2, 0.62, 0.24, GLASS, 0.7);
        }
        if (pose.atLeast(RankLook.CHAMPION)) {
            crown(b, tx + 0.02, sway, tz - 0.06, 0.14, 0.06, GOLD);
        } else if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(tx, sway, tz + 0.04, 0.13, BRASS);
        }
        b.head(0.1, 0, 0.5 + bob, 0.6, SAND, sandsFace(0.14, 0.5, 0.22));
        return b.shadow(0.82).done();
    }

    /**
     * A little clockwork figure whose head is a brass clock: a pale glass dial tilted up to the eye, two dark hands that
     * go round with the stride and spin back as it winds up a rewind, a winding key turning on its back. From Elite it
     * wears an alarm clock's two bells.
     */
    private static Being timekeeper(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double bob = 0.05 * Math.abs(step) + 0.1 * cast;
        Color body = new Color(176, 136, 70);
        Color face = new Color(250, 248, 238);
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            b.ball(0.14 + side * 0.22 * step, side * 0.27, 0.13, 0.18, BRASS_DEEP);
        }
        double turn = Math.PI * pose.gait() - 2 * Math.PI * cast;
        double kx = -0.7;
        double kz = 0.74 + bob;
        b.limb(-0.3, 0, kz - 0.04, 0.07, kx + 0.06, 0, kz, 0.05, BRASS)
                .plate(kx, 0, kz, new double[] {0, 0.21 * Math.cos(turn), 0.21 * Math.sin(turn)}, new double[] {-0.1, 0, 0}, 0.8,
                        BRASS, BRASS)
                .ball(-0.02, 0, 0.58 + bob, 0.44, body);
        double hx = 0.06;
        double hz = 1.24 + bob;
        double hr = 0.64;
        b.head(hx, 0, hz, hr, BRASS, sandsFace(0.14, 0.44, 0.16));
        double tilt = Math.toRadians(-12);
        double[] normal = {Math.sin(tilt), 0, Math.cos(tilt)};
        double[] forward = {Math.cos(tilt), 0, -Math.sin(tilt)};
        double dx = hx - 0.1;
        double dz = hz + hr * 0.82;
        double dial = 0.54;
        if (pose.atLeast(RankLook.ELITE)) {
            Color bell = pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS;
            b.ball(hx - 0.3, -0.42, hz + 0.4, 0.2, bell).ball(hx - 0.3, 0.42, hz + 0.4, 0.2, bell)
                    .limb(hx - 0.4, 0, hz + 0.46, 0.05, hx - 0.42, 0, hz + 0.7, 0.08, BRASS_DEEP);
        }
        if (pose.atLeast(RankLook.VETERAN)) {
            Color rim = pose.atLeast(RankLook.CHAMPION) ? GOLD : new Color(240, 214, 150);
            b.plate(dx, 0, dz - 0.01, new double[] {0, dial * 1.2, 0}, scaled(forward, dial * 1.2), 1, rim, rim);
        }
        b.plate(dx, 0, dz, new double[] {0, dial, 0}, scaled(forward, dial), 1, face, face);
        double minute = 2 * Math.PI * pose.gait() - 4 * Math.PI * cast;
        double hour = minute / 12 - 1.1;
        hand(b, dx, dz, normal, forward, minute, 0.4, 0.08);
        hand(b, dx, dz, normal, forward, hour, 0.26, 0.1);
        if (cast > 0) {
            b.halo(dx, 0, dz, 0.6 + 0.9 * cast, GLASS, 0.3 + 0.35 * cast);
        }
        return b.shadow(0.7).sinking(pose.death());
    }

    private static double[] scaled(double[] v, double by) {
        return new double[] {v[0] * by, v[1] * by, v[2] * by};
    }

    /** One hand of a dial at {@code (x, 0, z)}, its twelve toward {@code forward}, turned {@code angle} clockwise. */
    private static void hand(BeingSketch b, double x, double z, double[] normal, double[] forward, double angle, double length,
            double width) {
        double lift = 0.015;
        double cx = x + normal[0] * lift;
        double cz = z + normal[2] * lift;
        double ex = cx + length * Math.cos(angle) * forward[0];
        double ey = length * Math.sin(angle);
        double ez = cz + length * Math.cos(angle) * forward[2];
        b.mark(HANDS, width, normal, cx, 0, cz, ex, ey, ez);
    }

    /**
     * A slow sentinel of rounded glass, a bottle of a being with a pale light and a little sand held inside, two dark
     * eyes; from Veteran a brass stopper on its head. It sways as it walks and dies by breaking into shards.
     */
    private static Being sentinel(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            shards(b, gone, 1.2, 1.0, 9, 0.24, 0.6);
            b.ball(0, 0, 0.16, 0.3 + 0.12 * gone, SAND);
            if (pose.atLeast(RankLook.VETERAN)) {
                b.ball(0.5 * gone, -0.3 * gone, Math.max(0.14, 2.3 * (1 - 1.8 * gone)), 0.16,
                        pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS);
            }
            return b.shadow(0.9).done();
        }
        double step = pose.step();
        double sway = 0.06 * step;
        double bob = 0.03 * Math.abs(step);
        for (int side = -1; side <= 1; side += 2) {
            b.sheer(0.18 + side * 0.16 * step, side * 0.4, 0.17, 0.22, GLASS, 0.6);
        }
        b.ball(0, sway * 0.5, 0.3, 0.32, SAND)
                .lamp(0.04, sway, 0.72 + bob, 0.24, GLASS_LIGHT)
                .sheer(0, sway, 0.86 + bob, 0.78, GLASS, 0.42);
        if (pose.atLeast(RankLook.ELITE)) {
            b.sheer(-0.1, 0.78 + sway, 1.16 + bob, 0.3, GLASS, 0.55).sheer(-0.1, -0.78 + sway, 1.16 + bob, 0.3, GLASS, 0.55);
        }
        double hz = 1.86 + bob;
        b.sheerHead(0.1, sway * 1.6, hz, 0.56, GLASS, 0.45, sandsFace(0.12, 0.48, 0.24));
        if (pose.atLeast(RankLook.VETERAN)) {
            Color stopper = pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS;
            b.limb(0.04, sway * 1.7, hz + 0.44, 0.13, 0.04, sway * 1.8, hz + 0.6, 0.18, stopper);
            if (pose.atLeast(RankLook.CHAMPION)) {
                crown(b, 0.04, sway * 1.8, hz + 0.68, 0.16, 0.06, GOLD);
            }
        }
        return b.halo(0.04, sway, 0.72 + bob, 0.7, GLASS_LIGHT, 0.35).shadow(0.86).done();
    }

    /**
     * A round beast of packed sand carrying the barbed arrowhead it once was as a horn on its snout, its tail shedding
     * sand as it runs; it crouches and winds up its shield as a ring of sand rising round it, and falls apart into a heap
     * and two handfuls of sand.
     */
    private static Being reaver(BeingPose pose) {
        Color hide = new Color(205, 150, 70);
        Color deep = new Color(160, 108, 48);
        Color coat = new Color(194, 140, 64);
        Color pale = new Color(240, 206, 140);
        double gone = pose.death();
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            double low = 1 - 0.7 * gone;
            b.limb(-0.3, 0, 0.5 * low, 0.5 * (1 + 0.3 * gone), 0.2, 0, 0.62 * low, 0.44 * (1 + 0.3 * gone), hide);
            for (int side = -1; side <= 1; side += 2) {
                double far = 0.4 + 0.6 * gone;
                b.ball(0.2, side * far, 0.24, 0.26, hide);
            }
            return b.shadow(0.85 + 0.2 * gone).done();
        }
        double step = pose.step();
        double cast = pose.cast();
        double bob = 0.06 * Math.abs(step);
        double crouch = 0.12 * cast;
        for (int side = -1; side <= 1; side += 2) {
            b.ball(0.24 + 0.22 * side * step, side * 0.34, 0.12, 0.16, deep)
                    .ball(-0.44 - 0.22 * side * step, side * 0.34, 0.12, 0.16, deep);
        }
        b.limb(-0.66, 0, 0.62 + bob, 0.14, -0.9, 0.1 * step, 0.82 + bob, 0.08, hide);
        grains(b, pose.gait(), -0.92, 0.1 * step, 0.78, -0.25, 2, 0.1, deep);
        b.ball(-0.24, 0, 0.6 + bob - crouch, 0.52, coat);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.limb(0.08, -0.4, 0.86 + bob - crouch, 0.11, 0.08, 0.4, 0.86 + bob - crouch, 0.11,
                    pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS);
        }
        double hx = 0.36;
        double hz = 0.9 + bob - crouch;
        for (int side = -1; side <= 1; side += 2) {
            b.ball(hx - 0.2, side * 0.38, hz + 0.36, 0.13, deep);
        }
        b.head(hx, 0, hz, 0.54, hide, sandsFace(0.13, 0.52, 0.26));
        Color point = pose.atLeast(RankLook.ELITE) ? pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS : pale;
        double px = hx + 0.44;
        double pz = hz + 0.1;
        b.limb(px, 0, pz, 0.17, px + 0.72, 0, pz + 0.1, 0.03, point);
        for (int side = -1; side <= 1; side += 2) {
            b.limb(px + 0.3, side * 0.07, pz + 0.05, 0.09, px + 0.04, side * 0.42, pz + 0.05, 0.03, point);
        }
        if (cast > 0) {
            for (int i = 0; i < 6; i++) {
                double a = 2 * Math.PI * i / 6;
                b.ball(0.95 * Math.cos(a), 0.95 * Math.sin(a), 0.15 + 0.9 * cast, 0.1, SAND);
            }
            b.halo(0, 0, 0.7, 0.9 + 0.5 * cast, GLASS, 0.3 * cast);
        }
        return b.shadow(0.8).done();
    }

    /**
     * The Keeper of Hours: a tall hourglass that walks on small brass feet, two glass bulbs between brass rings, its eyes
     * in the upper bulb and a crown on the upper ring, a grain falling through its waist with every stride. Its sand is
     * its fight ({@link KeeperPoses}): the upper bulb full while it walks, emptying as it stands held out of time, its
     * grains hanging still in the waist and its eyes shut, full again once the glass turns; as it winds up a rewind its sand runs back up. It dies by
     * breaking, its sand spilling into a heap.
     */
    private static Being keeper(BeingPose pose) {
        double gone = pose.death();
        Color crownColor = pose.atLeast(RankLook.CHAMPION) ? GOLD : BRASS;
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            shards(b, gone, 2.0, 1.1, 10, 0.26, 0.55);
            double low = 0.3 * (1 - gone);
            ring(b, 0, 0, 0.24 * (1 - gone) + 0.06, 0.54, 0.06, BRASS);
            for (int i = 0; i < 3; i++) {
                double a = 2 * Math.PI * i / 3 + 0.5;
                double far = 0.12 + 0.3 * gone;
                b.ball(far * Math.cos(a), far * Math.sin(a), 0.18 + low, 0.34, SAND);
            }
            double top = Math.max(0.12, 3.85 * (1 - 1.6 * gone));
            ring(b, -0.6 * gone, 0.4 * gone, top, 0.38, 0.06, BRASS);
            crown(b, -0.6 * gone, 0.4 * gone, top + 0.05, 0.38, 0.08, crownColor);
            return b.shadow(1.0).done();
        }
        double step = pose.step();
        double lean = 0.05 * step;
        double cast = pose.cast();
        KeeperPoses glass = KeeperPoses.numbered(pose.body());
        double upper = glass.upper() + (0.95 - glass.upper()) * cast;
        double lower = 1 - upper;
        for (int side = -1; side <= 1; side += 2) {
            b.ball(0.14 + side * 0.24 * step, side * 0.4, 0.12, 0.17, BRASS_DEEP);
        }
        double waist = 2.0;
        ring(b, 0, 0, 0.24, 0.54, 0.06, BRASS);
        b.ball(0, lean * 0.3, 0.3, 0.12 + 0.24 * lower, SAND)
                .sheer(0, lean * 0.8, 0.8, 0.56, GLASS, 0.32)
                .sheerLimb(0, lean * 1.2, 1.2, 0.2, 0, lean * waist, waist, 0.07, GLASS, 0.3);
        if (glass.held()) {
            for (int i = 0; i < HELD_GRAINS; i++) {
                b.ball(0, 0, waist - 0.25 - 0.32 * i, 0.045 - 0.006 * i, SAND);
            }
        } else {
            for (int i = 0; i < 3; i++) {
                double fall = (pose.gait() + i / 3.0) % 1;
                b.ball(0, lean * waist, waist - 1.6 * fall, 0.05, SAND);
            }
        }
        b.ball(0, lean * waist, waist, 0.13, BRASS)
                .sheerLimb(0, lean * waist, waist, 0.07, 0, lean * 2.8, 2.8, 0.2, GLASS, 0.3)
                .ball(0, lean * 2.9, 2.88, 0.1 + 0.28 * upper, SAND)
                .sheerHead(0, lean * 3.2, 3.2, 0.56, GLASS, 0.32, glass.held() ? sandsFace(0.04, 0.42, 0.6) : sandsFace(0.13, 0.42, 0.6));
        ring(b, 0, lean * 3.85, 3.85, 0.38, 0.06, BRASS);
        crown(b, 0, lean * 3.85, 3.9, 0.38, 0.08, crownColor);
        if (cast > 0) {
            b.halo(0, lean * 2.2, 2.2, 1.0 + 0.6 * cast, GLASS, 0.2 + 0.3 * cast);
        }
        return b.shadow(0.9).done();
    }

    /**
     * A flat ring round {@code (x, y, z)}, {@code reach} wide and {@code thick} through: a level circle shows true in plan,
     * so a ball with its middle bitten out draws it.
     */
    private static void ring(BeingSketch b, double x, double y, double z, double reach, double thick, Color color) {
        b.crescent(x, y, z, reach + thick, x, y, z, reach - thick, color);
    }
}
