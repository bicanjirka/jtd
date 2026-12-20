package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Immaculate's light: feathers laid round it like the plumes of folded wings, a ring more each phase and gold in its
 * last. Feathers drift in as it turns and are swept out over the board with a beat of wings; as it falls, they rain
 * down all over the board.
 */
final class ImmaculateAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.IMMACULATE);
    private static final Color VANE = new Color(0xF4F8FF);
    private static final Color SHADE = BeingPainter.mix(LOOK.material().dark(), LOOK.light(), 0.3);
    private static final Color GOLD = new Color(0xF1C979);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, LOOK.light(last), 0.55);
        Feathers feathers = new Feathers();
        int rings = last ? 3 : 1 + (int) Math.round(1.4 * stage);
        for (int ring = rings - 1; ring >= 0; ring--) {
            int n = 12 + ring * 2;
            for (int i = 0; i < n; i++) {
                double angle = (i + ring * 0.5) * EnemyEffects.TAU / n;
                double[] at = AuraShapes.round(0, 0, angle, r * (0.36 + 0.15 * ring));
                feathers.add(at[0], at[1], angle + 0.35, r * (0.3 - 0.03 * ring), (i + ring) % 2);
            }
        }
        feathers.paint(g2, last ? GOLD : VANE, 0.85);
    }

    /** Feathers: the vane, the shaded half of it, and the quill. */
    private static final class Feathers {

        private final Path2D.Double vanes = AuraShapes.path();
        private final Path2D.Double shades = AuraShapes.path();

        void add(double x, double y, double angle, double length, double bend) {
            if (length > 0) {
                AuraShapes.addLeaf(this.vanes, x, y, angle, length, length * 0.24, 0.06 + 0.05 * bend);
                AuraShapes.addLeaf(this.shades, x, y, angle + 0.06, length * 0.96, length * 0.1, 0.1 + 0.05 * bend);
            }
        }

        void paint(Graphics2D g2, Color vane, double alpha) {
            AuraShapes.fill(g2, vane, alpha, this.vanes);
            AuraShapes.fill(g2, SHADE, alpha * 0.85, this.shades);
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        Feathers feathers = new Feathers();
        Color vane = wave.last() ? GOLD : VANE;
        switch (wave.moment()) {
            case ENTERS -> {
                for (int i = 0; i < 10; i++) {
                    double angle = i * EnemyEffects.TAU / 10;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (0.2 + 0.3 * Easing.out(t)));
                    feathers.add(at[0], at[1], angle + 0.4, cell * 0.9 * Math.sin(Math.PI * Math.min(1, 0.1 + t)), i % 2);
                }
                feathers.paint(g2, VANE, 0.95);
            }
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                for (int i = 0; i < 16; i++) {
                    double in = Easing.inOut(Math.clamp(t * 1.2 - 0.2 * Noise.of(i), 0, 1));
                    double angle = i * EnemyEffects.TAU / 16 + 1.8 * (1 - in);
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (1 - in) + cell * 0.9);
                    feathers.add(at[0], at[1], angle + Math.PI / 2 * (1 - in) + 0.4 * in, cell * 0.8 * Math.min(1, t * 4), i % 2);
                }
                feathers.paint(g2, vane, 0.95);
            }
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.light(wave.last()), 0.9 * Math.max(0, 1 - t * 2));
                sweep(feathers, wave, cell, 30, 1.6, t);
                feathers.paint(g2, vane, AuraShapes.ends(t));
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, VANE, 0.9 * (1 - t) * (1 - t));
                SolidPieces shards = new SolidPieces();
                for (int i = 0; i < 10; i++) {
                    double angle = (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 10;
                    double far = cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t) * (0.6 + 0.6 * Noise.of(i + 2));
                    double size = cell * (0.22 + 0.22 * Noise.of(i + 4)) * (1 - 0.6 * t * t);
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
                    shards.add(size * 0.3, AuraShapes.arc(at[0] - Math.cos(angle + 5 * t) * size * 2, at[1] - Math.sin(angle + 5 * t) * size * 2, size * 1.6, size * 2.1,
                            angle + 5 * t - 0.45, angle + 5 * t + 0.45));
                }
                shards.paint(g2, VANE, SHADE, AuraShapes.ends(t));
            }
            case FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, GOLD, 0.9 * (1 - t) * (1 - t));
                int n = 70;
                for (int i = 0; i < n; i++) {
                    double own = Math.clamp(t * 1.2 - 0.25 * Noise.of(i + 3), 0, 1);
                    double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach());
                    double drop = cell * 2.2 * (Easing.out(own) - 1);
                    double sway = Math.sin(own * 7 + i) * cell * 0.5;
                    double size = cell * (0.85 + 0.5 * Noise.of(i + 5)) * Math.min(1, own * 6) * (1 - Easing.inOut(0.8, 1, t));
                    feathers.add(at[0] + sway, at[1] + drop, Math.PI / 2 + Math.cos(own * 7 + i) * 0.8, size, i % 2);
                }
                feathers.paint(g2, VANE, 0.95);
            }
        }
    }

    /** Feathers swept out round it, {@code turns} of a turn as they go, as by the beat of wings. */
    private static void sweep(Feathers feathers, BossWaveDraw wave, int cell, int n, double turns, double t) {
        for (int i = 0; i < n; i++) {
            double out = Easing.out(Math.clamp(t * 1.15 - 0.15 * Noise.of(i + 9), 0, 1));
            double angle = i * EnemyEffects.TAU / n + turns * out * (i % 2 == 0 ? 1 : -1) * 0.5;
            double far = cell * 0.8 + (wave.reach() - cell) * out * (0.4 + 0.6 * Noise.of(i + 8));
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
            feathers.add(at[0], at[1], angle + 0.4 + 2 * t, cell * (0.9 + 0.5 * Noise.of(i + 7)) * (1 - 0.5 * t * t), i % 2);
        }
    }
}
