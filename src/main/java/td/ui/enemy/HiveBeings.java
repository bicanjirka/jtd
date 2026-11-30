package td.ui.enemy;

import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The hive's natives: a brood in amber, crimson and cream, with small wings and big dark eyes. Its members:
 * {@link EnemyLook#WARDEN}, {@link EnemyLook#HORNET}, {@link EnemyLook#WARDEN_EGG}, {@link EnemyLook#DRONE},
 * {@link EnemyLook#HIVE_GUARD}, {@link EnemyLook#NURSE}, {@link EnemyLook#LARVA}, {@link EnemyLook#COCOON}. Until a
 * look's being is here, it keeps its outline.
 */
final class HiveBeings {

    /** The hive's wings, pale as honeycomb wax. */
    private static final Color WAX = new Color(255, 244, 220);

    private HiveBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(
                EnemyLook.HORNET, HiveBeings::hornet,
                EnemyLook.WARDEN, HiveBeings::warden);
    }

    /** A plump hornet: one dark band round its middle, a big-eyed head, wings a blur over its shadow. */
    private static Being hornet(BeingPose pose) {
        double gone = pose.death();
        double beat = gone > 0 ? 0.6 : Math.cos(4 * Math.PI * pose.gait());
        Color shell = new Color(226, 122, 58);
        Color head = new Color(246, 176, 76);
        Color dark = new Color(64, 40, 28);
        Color eye = new Color(40, 24, 18);
        BeingSketch b = new BeingSketch()
                .hover((0.5 + 0.08 * Math.sin(2 * Math.PI * pose.gait())) * (1 - gone))
                .limb(-0.9, 0, 0.36, 0.11, -1.26, 0, 0.3, 0.02, dark)
                .limb(-0.18, 0, 0.4, 0.42, -0.74, 0, 0.36, 0.27, shell)
                .limb(-0.4, 0, 0.4, 0.4, -0.56, 0, 0.39, 0.35, dark);
        if (pose.atLeast(RankLook.ELITE)) {
            b.limb(-0.62, 0, 0.42, 0.3, -0.7, 0, 0.41, 0.26, dark);
        }
        b.ball(0.14, 0, 0.44, 0.35, dark)
                .limb(0.72, 0.14, 0.72, 0.04, 1.0, 0.3, 0.92, 0.055, dark)
                .limb(0.72, -0.14, 0.72, 0.04, 1.0, -0.3, 0.92, 0.055, dark)
                .head(0.56, 0, 0.46, 0.36, head, Face.bare(Face.Eyes.dark(0.13, 0.62, 0.5, eye)));
        double tilt = Math.toRadians(18 + 30 * beat);
        for (int side = -1; side <= 1; side += 2) {
            double[] out = {-0.18, side * 0.46 * Math.cos(tilt), 0.46 * Math.sin(tilt)};
            double[] along = {0.24, side * 0.08, 0};
            b.wing(0.02 + out[0], side * 0.3 + out[1], 0.78 + out[2], out, along, WAX, 0.6 * (1 - gone));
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
        for (int i = 0; i < 8; i++) {
            double a = 2 * Math.PI * i / 8;
            b.limb(hx + 0.3 * Math.cos(a), 0.3 * Math.sin(a), hz + 0.36, 0.11, hx + 0.66 * Math.cos(a), 0.66 * Math.sin(a), hz + 0.66,
                    0.02, lite);
        }
        b.lamp(hx, 0, hz + 0.56, 0.15, gold)
                .halo(hx, 0, hz + 0.56, 0.45, gold, 0.5)
                .shadow(1.0);
        return b.sinking(pose.death());
    }
}
