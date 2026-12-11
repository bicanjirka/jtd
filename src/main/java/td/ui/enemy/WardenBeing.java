package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * The brood's queen: a round crimson head under a crown of thorns and a gold gem, a plump tail, six small legs and wings
 * of pale wax. Her escort lays wax plates on her back. Sealed, she lies curled, a dark shape in a tall drop of amber lit
 * from within; in a broken shell she lies curled and bare. Reborn she stands taller, wings spread wide; in her frenzy
 * she is lean and dark, her wings a beating fan and her crown burning. She dies sinking fast, the amber closing over her.
 */
final class WardenBeing {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.WARDEN);
    private static final Color WAX = new Color(255, 244, 220);
    private static final Color FRESH_WAX = new Color(255, 252, 240);
    private static final Color WAX_EDGE = new Color(214, 180, 120);
    private static final Color GOLD = new Color(240, 190, 60);
    private static final Color RED = new Color(173, 60, 52);
    private static final Color DEEP = new Color(140, 46, 48);
    private static final Color LITE = new Color(214, 100, 82);
    private static final Color LEG = new Color(84, 34, 38);
    private static final Color EYES = new Color(255, 226, 130);
    private static final Color CURLED = new Color(52, 22, 30);
    /** How much darker her frenzy burns her. */
    private static final double SCORCHED = 0.45;

    private WardenBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.WARDEN, WardenBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        WardenPoses worn = WardenPoses.numbered(pose.body());
        BeingSketch b = switch (worn.form()) {
            case SEALED -> curled(true);
            case BARE -> curled(false);
            case FRENZY -> frenzy(pose);
            case GUARD -> walking(pose, worn.plates(), false);
            case REBORN -> walking(pose, worn.plates(), true);
        };
        return b.sinking(Math.min(1, pose.death() * 3));
    }

    /** The queen on the walk: as she came, or reborn, taller, with wider wings and fresh wax. */
    private static BeingSketch walking(BeingPose pose, int plates, boolean reborn) {
        double step = pose.step();
        double bob = 0.03 * Math.abs(step);
        double grow = reborn ? 1.12 : 1.0;
        BeingSketch b = new BeingSketch();
        legs(b, step, 0.1);
        b.ball(-0.98 * grow, 0, 0.34, 0.24 * grow, LITE)
                .ball(-0.68 * grow, 0, 0.44, 0.38 * grow, RED)
                .ball(-0.24, 0, 0.52 + bob, 0.5 * grow, DEEP);
        Color wax = reborn ? FRESH_WAX : WAX;
        for (int i = 0; i < plates * 2; i++) {
            double x = -0.3 - 0.3 * (i / 2) * grow;
            double side = i % 2 == 0 ? 0.16 : -0.16;
            b.plate(x, side, 0.92 - 0.14 * (i / 2), new double[] {0.17, 0, 0.04}, new double[] {0, 0.15, 0}, 0.5, wax, WAX_EDGE);
        }
        double spread = reborn ? 1.35 : 1.0;
        for (int side = -1; side <= 1; side += 2) {
            b.wing(-0.3, side * 0.5 * spread, 1.0 + (reborn ? 0.2 : 0), new double[] {-0.34 * spread, side * 0.2 * spread, 0.1 * spread},
                    new double[] {0.1, side * 0.16 * spread, 0.06 * (spread - 1)}, wax, reborn ? 0.62 : 0.5);
        }
        double hx = 0.4;
        double hz = 0.66 + bob + (reborn ? 0.06 : 0);
        b.head(hx, 0, hz, 0.52, RED, Face.bare(Face.Eyes.glowing(0.085, 0.5, 0.36, EYES)));
        crown(b, hx, hz, reborn ? 1.32 : 1.05, LITE, GOLD, reborn ? 0.7 : 0.55);
        return b.shadow(1.0 * grow);
    }

    /** Six small legs, swinging {@code swing} at full stride. */
    private static void legs(BeingSketch b, double step, double swing) {
        for (int i = 0; i < 3; i++) {
            double out = swing * step * (i % 2 == 0 ? 1 : -1);
            b.ball(0.42 - 0.34 * i + out, 0.6, 0.12, 0.12, LEG).ball(0.42 - 0.34 * i - out, -0.6, 0.12, 0.12, LEG);
        }
    }

    /** Thorns standing upright in a ring round the gem up to {@code top}, none leaning out, so the head reads as a queen's. */
    private static void crown(BeingSketch b, double hx, double hz, double top, Color thorn, Color gem, double glow) {
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5;
            b.limb(hx + 0.3 * Math.cos(a), 0.3 * Math.sin(a), hz + 0.36, 0.12, hx + 0.32 * Math.cos(a), 0.32 * Math.sin(a), hz + top,
                    0.025, thorn);
        }
        b.lamp(hx, 0, hz + 0.58, 0.17, gem).halo(hx, 0, hz + 0.58, 0.5, gem, glow);
    }

    /**
     * Curled up with her head bowed and her tail tucked under her: dark inside a tall drop of whole amber lit from
     * within, or in her own colours where the shell broke.
     */
    private static BeingSketch curled(boolean whole) {
        Color body = whole ? CURLED : DEEP;
        Color tail = whole ? CURLED : RED;
        BeingSketch b = new BeingSketch()
                .ball(-0.36, 0, 0.36, 0.34, tail)
                .ball(0.06, 0, 0.5, 0.46, body)
                .ball(0.38, 0, 0.34, 0.34, whole ? CURLED : RED)
                .limb(0.36, 0, 0.6, 0.06, 0.4, 0, 0.94, 0.02, whole ? CURLED : LITE);
        for (int side = -1; side <= 1; side += 2) {
            b.wing(-0.1, side * 0.3, 0.74, new double[] {-0.3, side * 0.08, 0.02}, new double[] {0.06, side * 0.06, 0},
                    whole ? BeingPainter.mix(WAX, CURLED, 0.6) : WAX, 0.35);
        }
        if (!whole) {
            return b.lamp(0.4, 0, 0.82, 0.1, GOLD).shadow(0.9);
        }
        Color amber = LOOK.material().lit();
        return b.lamp(-0.1, 0, 0.7, 0.22, LOOK.light(false))
                .halo(-0.1, 0, 0.7, 1.1, LOOK.light(false), 0.45)
                .glass(0, 0, 0.62, 0.98, amber, 0.5, 0.35)
                .glass(0.02, 0, 1.42, 0.62, amber, 0.46, 0.4)
                .glass(0.04, 0, 1.94, 0.3, BeingPainter.mix(amber, Color.WHITE, 0.3), 0.5, 0.45)
                .shadow(1.1);
    }

    /** Lean and dark, the wax gone: her wings a fan beating as she runs, her crown burning in her last light. */
    private static BeingSketch frenzy(BeingPose pose) {
        double step = pose.step();
        double bob = 0.06 * Math.abs(step);
        Color red = BeingPainter.mix(RED, CURLED, SCORCHED);
        Color deep = BeingPainter.mix(DEEP, CURLED, SCORCHED);
        Color burning = LOOK.light(true);
        BeingSketch b = new BeingSketch();
        legs(b, step, 0.22);
        b.ball(-1.04, 0, 0.36, 0.18, red)
                .ball(-0.7, 0, 0.46, 0.3, red)
                .ball(-0.24, 0, 0.54 + bob, 0.42, deep);
        double beat = Math.toRadians(25 + 40 * Math.abs(Math.sin(2 * Math.PI * pose.gait())));
        for (int side = -1; side <= 1; side += 2) {
            for (int blade = 0; blade < 3; blade++) {
                double fan = beat + Math.toRadians(16 * blade);
                double[] out = {-0.42 + 0.1 * blade, side * 0.36 * Math.cos(fan), 0.36 * Math.sin(fan)};
                b.wing(-0.2 + out[0] * 0.5, side * 0.34 + out[1], 0.96 + out[2], out, new double[] {0.12, side * 0.04, 0},
                        BeingPainter.mix(WAX, burning, 0.3), 0.32);
            }
        }
        double hx = 0.46;
        double hz = 0.68 + bob;
        b.head(hx, 0, hz, 0.48, red, Face.bare(Face.Eyes.glowing(0.09, 0.5, 0.36, burning)));
        crown(b, hx, hz, 1.2, BeingPainter.mix(LITE, burning, 0.6), burning, 0.85);
        return b.shadow(0.95);
    }
}
