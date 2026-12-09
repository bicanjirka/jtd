package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The hive's natives: a brood in amber, crimson and cream, with small wings and big dark eyes. Its members:
 * {@link EnemyLook#WARDEN}, {@link EnemyLook#HORNET}, {@link EnemyLook#WARDEN_EGG}, {@link EnemyLook#DRONE},
 * {@link EnemyLook#HIVE_GUARD}, {@link EnemyLook#NURSE}, {@link EnemyLook#LARVA}, {@link EnemyLook#COCOON}.
 */
final class HiveBeings {

    /** The hive's wings, pale as honeycomb wax. */
    private static final Color WAX = new Color(255, 244, 220);
    /** The queen's gold and red, the brood's finest trims; amber its plainer ones. */
    private static final Color GOLD = new Color(240, 190, 60);
    private static final Color QUEEN = new Color(173, 60, 52);
    private static final Color AMBER = new Color(214, 140, 50);
    private static final Color DARK = new Color(64, 40, 28);
    private static final Color EYE = new Color(40, 24, 18);

    private HiveBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(
                EnemyLook.HORNET, HiveBeings::hornet,
                EnemyLook.WARDEN, HiveBeings::warden,
                EnemyLook.DRONE, HiveBeings::drone,
                EnemyLook.HIVE_GUARD, HiveBeings::hiveGuard,
                EnemyLook.NURSE, HiveBeings::nurse,
                EnemyLook.LARVA, HiveBeings::larva,
                EnemyLook.COCOON, HiveBeings::cocoon,
                EnemyLook.WARDEN_EGG, HiveBeings::wardenEgg);
    }

    /**
     * A sleek hornet: a thin waist, then one long orange abdomen tapering to a point with a single dark band across it,
     * a big-eyed head, small faint wings blurring over its back.
     */
    private static Being hornet(BeingPose pose) {
        double gone = pose.death();
        double beat = gone > 0 ? 0.6 : Math.cos(4 * Math.PI * pose.gait());
        Color shell = new Color(226, 122, 58);
        Color head = new Color(246, 176, 76);
        Color dark = new Color(64, 40, 28);
        Color eye = new Color(40, 24, 18);
        double z = 0.42;
        BeingSketch b = new BeingSketch()
                .hover((0.5 + 0.08 * Math.sin(2 * Math.PI * pose.gait())) * (1 - gone))
                .limb(0.1, 0, z + 0.02, 0.1, -0.3, 0, z, 0.1, shell)
                .limb(-0.52, 0, z, 0.34, -0.8, 0, z - 0.02, 0.38, shell)
                .limb(-0.8, 0, z - 0.02, 0.38, -1.48, 0, z - 0.1, 0.03, shell);
        ring(b, dark, 0.2, -0.78, z - 0.02, 1, 0, 0.37);
        if (pose.atLeast(RankLook.ELITE)) {
            ring(b, dark, 0.1, -1.08, z - 0.05, 1, 0, 0.24);
        }
        b.ball(0.24, 0, z + 0.04, 0.28, shell)
                .limb(0.72, 0.14, 0.72, 0.04, 1.0, 0.3, 0.92, 0.055, dark)
                .limb(0.72, -0.14, 0.72, 0.04, 1.0, -0.3, 0.92, 0.055, dark)
                .head(0.58, 0, 0.46, 0.36, head, Face.bare(Face.Eyes.dark(0.13, 0.62, 0.5, eye)));
        double tilt = Math.toRadians(18 + 30 * beat);
        for (int side = -1; side <= 1; side += 2) {
            double[] out = {-0.12, side * 0.28 * Math.cos(tilt), 0.28 * Math.sin(tilt)};
            double[] along = {0.15, side * 0.05, 0};
            b.wing(0.02 + out[0], side * 0.26 + out[1], 0.84 + out[2], out, along, WAX, 0.38 * (1 - gone));
        }
        return b.shadow(0.6).done();
    }

    /** The brood's queen: a round crimson head under a crown of thorns and a gold gem, a plump tail, six small legs. */
    private static Being warden(BeingPose pose) {
        double step = pose.step();
        double bob = 0.03 * Math.abs(step);
        Color red = new Color(173, 60, 52);
        Color deep = new Color(140, 46, 48);
        Color lite = new Color(214, 100, 82);
        Color gold = new Color(240, 190, 60);
        Color leg = new Color(84, 34, 38);
        Color eyes = new Color(255, 226, 130);
        BeingSketch b = new BeingSketch();
        for (int i = 0; i < 3; i++) {
            double swing = 0.1 * step * (i % 2 == 0 ? 1 : -1);
            b.ball(0.42 - 0.34 * i + swing, 0.6, 0.12, 0.12, leg).ball(0.42 - 0.34 * i - swing, -0.6, 0.12, 0.12, leg);
        }
        b.ball(-0.98, 0, 0.34, 0.24, lite)
                .ball(-0.68, 0, 0.44, 0.38, red)
                .ball(-0.24, 0, 0.52 + bob, 0.5, deep);
        for (int side = -1; side <= 1; side += 2) {
            b.wing(-0.3, side * 0.5, 1.0, new double[] {-0.34, side * 0.2, 0.1}, new double[] {0.1, side * 0.16, 0}, WAX, 0.5);
        }
        double hx = 0.4;
        double hz = 0.66 + bob;
        b.head(hx, 0, hz, 0.52, red, Face.bare(Face.Eyes.glowing(0.085, 0.5, 0.36, eyes)));
        // A crown: thorns standing upright in a ring round the gem, none leaning out, so the head reads as a queen's.
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5;
            b.limb(hx + 0.3 * Math.cos(a), 0.3 * Math.sin(a), hz + 0.36, 0.12, hx + 0.32 * Math.cos(a), 0.32 * Math.sin(a), hz + 1.05,
                    0.025, lite);
        }
        b.lamp(hx, 0, hz + 0.58, 0.17, gold)
                .halo(hx, 0, hz + 0.58, 0.5, gold, 0.55)
                .shadow(1.0);
        return b.sinking(pose.death());
    }

    /** A round honey-yellow bee: dark stripes over its back, big eyes, small wings buzzing. */
    private static Being drone(BeingPose pose) {
        double gone = pose.death();
        double beat = gone > 0 ? 0.6 : Math.cos(4 * Math.PI * pose.gait());
        Color honey = new Color(242, 191, 62);
        Color face = new Color(250, 214, 110);
        Color stripe = new Color(70, 40, 10);
        double bx = -0.16;
        double bz = 0.46;
        double r = 0.62;
        BeingSketch b = new BeingSketch()
                .hover((0.4 + 0.07 * Math.sin(2 * Math.PI * pose.gait())) * (1 - gone))
                .limb(bx - 0.5, 0, bz - 0.04, 0.12, bx - 0.8, 0, bz - 0.08, 0.02, pose.atLeast(RankLook.CHAMPION) ? GOLD : DARK)
                .ball(bx, 0, bz, r, honey);
        band(b, stripe, 0.17, bx, 0.06, bz, r);
        band(b, stripe, 0.17, bx, -0.28, bz, r);
        if (pose.atLeast(RankLook.ELITE)) {
            band(b, stripe, 0.13, bx, -0.53, bz, r);
        }
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(bx + 0.4, 0, bz + 0.3, 0.26, pose.atLeast(RankLook.CHAMPION) ? QUEEN : WAX);
        }
        double hx = 0.5;
        double hz = 0.58;
        b.head(hx, 0, hz, 0.4, face, Face.bare(Face.Eyes.dark(0.17, 0.62, 0.42, EYE)));
        feelers(b, hx, hz, 0.4, pose.atLeast(RankLook.ELITE) ? (pose.atLeast(RankLook.CHAMPION) ? QUEEN : AMBER) : DARK);
        wings(b, bx + 0.1, bz + 0.5, 0.36 * (pose.atLeast(RankLook.ELITE) ? 1.2 : 1), Math.toRadians(20 + 28 * beat),
                0.6 * (1 - gone));
        return b.shadow(0.62).done();
    }

    /**
     * A big beetle in bright amber: a domed shell split down its middle, a small head with a dark horn, six short dark
     * legs striding.
     */
    private static Being hiveGuard(BeingPose pose) {
        double step = pose.step();
        double bob = 0.03 * Math.abs(step);
        Color shell = new Color(240, 168, 64);
        Color under = new Color(150, 92, 34);
        Color head = new Color(206, 128, 48);
        Color seam = new Color(92, 54, 20);
        Color horns = DARK;
        BeingSketch b = new BeingSketch();
        for (int i = 0; i < 3; i++) {
            double swing = 0.12 * step * (i % 2 == 0 ? 1 : -1);
            b.ball(0.46 - 0.44 * i + swing, 0.7, 0.12, 0.13, DARK).ball(0.46 - 0.44 * i - swing, -0.7, 0.12, 0.13, DARK);
        }
        double front = 0.1;
        double back = -0.34;
        double zc = 0.6 + bob;
        double r = 0.7;
        b.ball(0.56, 0, 0.5 + bob, 0.36, under)
                .limb(front, 0, zc, r * 0.95, back, 0, zc - 0.02, r, shell);
        Color trim = pose.atLeast(RankLook.CHAMPION) ? GOLD : WAX;
        b.mark(pose.atLeast(RankLook.CHAMPION) ? GOLD : seam, 0.06, new double[] {0, 0, 1},
                front + 0.48, 0, zc + 0.42, front + 0.3, 0, zc + 0.6, front, 0, zc + r * 0.95, back, 0, zc + r - 0.02,
                back - 0.4, 0, zc + 0.56, back - 0.62, 0, zc + 0.2);
        if (pose.atLeast(RankLook.VETERAN)) {
            band(b, trim, 0.09, front, 0.48, zc, r * 0.95);
        }
        double hx = 0.94;
        double hz = 0.44 + bob;
        b.head(hx, 0, hz, 0.32, head, Face.bare(Face.Eyes.dark(0.19, 0.6, 0.3, EYE)));
        double horn = pose.atLeast(RankLook.ELITE) ? 1.4 : 1;
        double tipX = hx + 0.16 + 0.16 * horn;
        double tipZ = hz + 0.3 + 0.5 * horn;
        b.limb(hx + 0.12, 0, hz + 0.2, 0.13, tipX, 0, tipZ, 0.04, horns);
        if (pose.atLeast(RankLook.ELITE)) {
            for (int side = -1; side <= 1; side += 2) {
                b.limb(0.6, side * 0.24, 0.74 + bob, 0.1, 0.84, side * 0.42, 1.1 + bob, 0.03, horns);
            }
        }
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.lamp(tipX, 0, tipZ, 0.07, GOLD);
        }
        return b.shadow(1.0).sinking(pose.death());
    }

    /** A nurse bee in a cream wax bonnet, carrying the hive's amber cross on a staff; it flares as she casts. */
    private static Being nurse(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double gone = pose.death();
        double bob = 0.06 * Math.abs(step) + 0.12 * cast;
        double sway = 0.04 * step;
        Color body = new Color(240, 220, 150);
        Color bonnet = new Color(252, 242, 220);
        Color face = new Color(242, 191, 62);
        Color stripe = new Color(150, 96, 40);
        Color wood = new Color(134, 100, 70);
        Color cross = new Color(236, 150, 50);
        BeingSketch b = new BeingSketch()
                .ball(0.3 + 0.24 * step, 0.26, 0.14, 0.17, DARK)
                .ball(0.3 - 0.24 * step, -0.26, 0.14, 0.17, DARK)
                .ball(-0.5, 0, 0.5 + bob * 0.5, 0.42, body);
        band(b, stripe, 0.12, -0.5, -0.12, 0.5 + bob * 0.5, 0.42);
        b.limb(0, 0, 0.44, 0.5, 0.02, sway, 1.0 + bob, 0.38, body);
        for (int side = -1; side <= 1; side += 2) {
            b.wing(-0.44, side * 0.3 + sway, 1.24 + bob, new double[] {-0.22, side * 0.12, 0.22}, new double[] {0.13, 0, 0}, WAX,
                    0.55 * (1 - gone));
        }
        b.head(0.06, sway, 1.5 + bob, 0.52, bonnet, Face.hooded(face, 0.6, Face.Eyes.dark(0.16, 0.48, 0.34, EYE)));
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(-0.3, sway, 1.96 + bob, 0.16, pose.atLeast(RankLook.CHAMPION) ? QUEEN : AMBER);
        }
        feelers(b, 0.06, 1.5 + bob, 0.5, DARK);
        double px = -0.2;
        double py = 0.86;
        b.limb(px, py, 0.06, 0.05, px, py, 2.5, 0.05, wood);
        double arm = 0.3 * (1 + 0.5 * cast);
        double top = 2.8 + 0.3 * cast;
        if (pose.atLeast(RankLook.ELITE)) {
            b.lamp(px, py, top - 0.42, 0.08, pose.atLeast(RankLook.CHAMPION) ? QUEEN : GOLD);
        }
        b.uprightBeam(px - arm, py, top, px + arm, py, top, 0.11, cross)
                .beam(px, py, top - arm / BeingPainter.LIFT, px, py, top + arm / BeingPainter.LIFT, 0.11, cross)
                .halo(px, py, top, 0.7 + 1.0 * cast, AMBER, 0.45 + 0.3 * cast)
                .shadow(0.8);
        return b.sinking(gone);
    }

    /** A soft pale grub of a few round segments and a brown head, inching: it bunches up and stretches out each stride. */
    private static Being larva(BeingPose pose) {
        double cast = pose.cast();
        double wave = Math.cos(2 * Math.PI * pose.gait());
        double stretch = 1 + 0.18 * wave;
        double hump = 0.3 * (1 - wave) / 2;
        Color grub = new Color(240, 232, 205);
        Color head = new Color(130, 85, 40);
        Color spot = pose.atLeast(RankLook.CHAMPION) ? GOLD : AMBER;
        double[] xs = {-0.82, -0.44, -0.02, 0.38};
        double[] rs = {0.3, 0.4, 0.46, 0.42};
        double[] humps = {0.1, 0.7, 1, 0.4};
        double[] rear = {0, 0.05, 0.2, 0.45};
        BeingSketch b = new BeingSketch();
        for (int i = 0; i < xs.length; i++) {
            double x = xs[i] * stretch;
            double z = rs[i] + hump * humps[i] + cast * rear[i];
            b.ball(x, 0, z, rs[i], grub);
            if (pose.atLeast(RankLook.VETERAN) && i > 0) {
                b.ball(x - 0.04, 0, z + rs[i] * 0.86, pose.atLeast(RankLook.ELITE) ? 0.12 : 0.09, spot);
            }
        }
        double hx = 0.76 * stretch;
        double hz = 0.38 + hump * 0.3 + cast * 0.7;
        b.head(hx, 0, hz, 0.36, head, Face.bare(Face.Eyes.dark(0.22, 0.55, 0.3, EYE)));
        if (pose.atLeast(RankLook.ELITE)) {
            feelers(b, hx, hz, 0.36, pose.atLeast(RankLook.CHAMPION) ? GOLD : AMBER);
        }
        if (cast > 0) {
            b.sheerLimb(-0.72, 0, 0.38, 0.4 + 0.1 * cast, 0.54, 0, 0.5 + 0.4 * cast, 0.44 + 0.1 * cast, WAX, 0.25 + 0.45 * cast);
            Color silk = new Color(150, 130, 95);
            for (int i = 1; i <= Math.round(cast * 3) - 1; i++) {
                double t = 0.25 * i;
                ring(b, silk, 0.08, -0.72 + 1.26 * t, 0.38 + (0.12 + 0.4 * cast) * t, 1.26, 0.12 + 0.4 * cast,
                        0.42 + 0.1 * cast);
            }
        }
        return b.shadow(0.82).sinking(pose.death());
    }

    /** A silk-wound cocoon propped on its end, a few tan wraps round it; it splits open and its pieces tip away. */
    private static Being cocoon(BeingPose pose) {
        Color silk = new Color(224, 214, 188);
        Color band = new Color(150, 130, 95);
        double gone = pose.death();
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            brokenShell(b, gone, 0.62, silk, new Color(96, 74, 50));
            return b.shadow(0.9).sinking(gone);
        }
        double[] low = {-0.46, 0.56};
        double[] high = {0.42, 1.56};
        double r0 = 0.6;
        double r1 = 0.4;
        double ux = high[0] - low[0];
        double uz = high[1] - low[1];
        b.limb(low[0], 0, low[1], r0, high[0], 0, high[1], r1, silk);
        double[] at = {0.1, 0.42, 0.74};
        for (int i = 0; i < at.length; i++) {
            Color wrap = i == 1 && pose.atLeast(RankLook.VETERAN) ? (pose.atLeast(RankLook.CHAMPION) ? GOLD : AMBER) : band;
            ring(b, wrap, 0.1, low[0] + ux * at[i], low[1] + uz * at[i], ux, uz, (r0 + (r1 - r0) * at[i]) * 0.97);
        }
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(high[0] + 0.3 * ux, 0, high[1] + 0.3 * uz, 0.14, pose.atLeast(RankLook.CHAMPION) ? QUEEN : AMBER);
        }
        return b.shadow(0.85).done();
    }

    /** The queen's egg: a big dark-red egg, her thorns just breaking through its top round her gold gem. */
    private static Being wardenEgg(BeingPose pose) {
        Color red = new Color(173, 60, 52);
        Color lite = new Color(214, 100, 82);
        double gone = pose.death();
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            brokenShell(b, gone, 0.74, red, new Color(84, 34, 38));
            b.lamp(0.3 + 0.6 * gone, 0.2, 0.12, 0.12, GOLD);
            return b.shadow(1.0).sinking(gone);
        }
        double low = 0.74;
        double high = 1.7;
        b.limb(0, 0, low, 0.76, 0, 0, high, 0.54, red);
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5;
            b.limb(0.3 * Math.cos(a), 0.3 * Math.sin(a), high + 0.3, 0.07, 0.42 * Math.cos(a), 0.42 * Math.sin(a), high + 0.66,
                    0.02, lite);
        }
        return b.lamp(0, 0, high + 0.5, 0.13, GOLD)
                .halo(0, 0, high + 0.5, 0.45, GOLD, 0.4)
                .shadow(0.95)
                .done();
    }

    /** A shell broken open, {@code gone} of the way: its cup stays while two pieces of it tip off to either side. */
    private static void brokenShell(BeingSketch b, double gone, double r, Color shell, Color inside) {
        double off = Math.min(1, gone * 1.6);
        b.ball(0, 0, r * 0.55, r * 0.8, inside)
                .crescent(0, 0, r * 0.7, r, 0, 0, r * 0.7 + r * 0.55, r * 0.72, shell);
        for (int side = -1; side <= 1; side += 2) {
            double y = side * r * (0.7 + 0.8 * off);
            double z = r * (0.5 + 1.1 * (1 - off));
            b.crescent(0.1 * side, y, z, r * 0.5, 0.1 * side, y - side * r * 0.32, z + r * 0.2, r * 0.42, shell);
        }
    }

    /** Two thin feelers rising from the top of a head of {@code r} round ({@code x}, 0, {@code z}). */
    private static void feelers(BeingSketch b, double x, double z, double r, Color color) {
        for (int side = -1; side <= 1; side += 2) {
            b.limb(x + 0.1 * r, side * 0.3 * r, z + 0.85 * r, 0.04, x + 0.7 * r, side * 0.8 * r, z + 2.3 * r, 0.035, color);
        }
    }

    /** Two small wings over the back, {@code tilt} up from flat, {@code length} long. */
    private static void wings(BeingSketch b, double x, double z, double length, double tilt, double alpha) {
        for (int side = -1; side <= 1; side += 2) {
            double[] out = {-0.16, side * length * Math.cos(tilt), length * Math.sin(tilt)};
            double[] along = {0.2, side * 0.06, 0};
            b.wing(x + out[0], side * 0.24 + out[1], z + out[2], out, along, WAX, alpha);
        }
    }

    /**
     * A band round a body whose axis runs ({@code ux}, 0, {@code uz}) through ({@code x}, 0, {@code z}), {@code r} out from
     * it: arcs each shown while its side of the body faces the eye.
     */
    private static void ring(BeingSketch b, Color color, double width, double x, double z, double ux, double uz, double r) {
        double length = Math.hypot(ux, uz);
        double ax = ux / length;
        double az = uz / length;
        int arcs = 12;
        for (int i = 0; i < arcs; i++) {
            double[] path = new double[9];
            for (int k = 0; k < 3; k++) {
                double a = 2 * Math.PI * (i + k / 2.0) / arcs;
                path[3 * k] = x - r * Math.sin(a) * az;
                path[3 * k + 1] = r * Math.cos(a);
                path[3 * k + 2] = z + r * Math.sin(a) * ax;
            }
            double mid = 2 * Math.PI * (i + 0.5) / arcs;
            b.mark(color, width, new double[] {-Math.sin(mid) * az, Math.cos(mid), Math.sin(mid) * ax}, path);
        }
    }

    /** A stripe over the top of a ball of {@code r} round ({@code x}, 0, {@code z}), {@code off} ahead of its middle. */
    private static void band(BeingSketch b, Color color, double width, double x, double off, double z, double r) {
        ring(b, color, width, x + off, z, 1, 0, Math.sqrt(Math.max(0, r * r - off * off)));
    }
}
