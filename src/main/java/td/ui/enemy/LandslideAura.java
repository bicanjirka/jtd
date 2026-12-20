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
 * The Landslide's light: boulders lying round it with moss on them, more each phase, the moss alight in its last. They
 * roll in as it turns and out over the board as it breaks apart, and where they come to rest as it falls, moss grows.
 */
final class LandslideAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.LANDSLIDE);
    private static final Color STONE = BeingPainter.mix(LOOK.material().lit(), LOOK.light(), 0.22);
    private static final Color SIDE = BeingPainter.mix(LOOK.material().dark(), LOOK.dark(), 0.35);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.8, LOOK.light(last), 0.5);
        Boulders boulders = new Boulders();
        int n = 7 + (int) Math.round(6 * stage);
        for (int i = 0; i < n; i++) {
            double[] at = AuraShapes.round(0, 0, (i + 0.6 * Noise.of(i + 1)) * EnemyEffects.TAU / n, r * (0.66 + 0.24 * Noise.of(i + 2)));
            boulders.add(at[0], at[1], r * (0.06 + 0.07 * Noise.of(i + 3)), i, i, 1);
        }
        boulders.paint(g2, LOOK.light(last), 0.85);
    }

    /** Boulders and the moss on their tops. */
    private static final class Boulders {

        private final SolidPieces stones = new SolidPieces();
        private final Path2D.Double moss = AuraShapes.path();

        /** One {@code size} big; {@code covered} 0 to 1 by moss, which stays on top however it has rolled. */
        void add(double x, double y, double size, double turn, int seed, double covered) {
            this.stones.add(size * 0.55, AuraShapes.stone(x, y, size, turn, seed));
            if (covered > 0) {
                AuraShapes.addPool(this.moss, x - size * 0.15, y - size * 0.2, size * 0.62 * covered, seed);
            }
        }

        void paint(Graphics2D g2, Color moss, double alpha) {
            this.stones.paint(g2, STONE, SIDE, alpha);
            AuraShapes.fill(g2, moss, alpha, this.moss);
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        Boulders boulders = new Boulders();
        switch (wave.moment()) {
            case ENTERS -> {
                // Stones hop up where it treads.
                for (int i = 0; i < 8; i++) {
                    double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 8, wave.reach() * (0.3 + 0.55 * Easing.out(t) * (0.6 + 0.4 * Noise.of(i + 5))));
                    double hop = Math.sin(Math.min(1, t * 1.5) * Math.PI) * cell * 0.7 * (0.5 + 0.5 * Noise.of(i + 8));
                    boulders.add(at[0], at[1] - hop, cell * (0.14 + 0.14 * Noise.of(i + 4)) * (1 - 0.5 * t * t), i + t * 3, i, 0);
                }
                boulders.paint(g2, LOOK.light(), AuraShapes.ends(t));
            }
            case GATHERS -> {
                for (int i = 0; i < 12; i++) {
                    double in = Easing.inOut(Math.clamp(t * 1.3 - 0.3 * Noise.of(i + 7), 0, 1));
                    double far = wave.reach() * (1 - in) + cell * (0.9 + 0.4 * Noise.of(i + 2)) * in;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i + 9)) * EnemyEffects.TAU / 12, far);
                    boulders.add(at[0], at[1], cell * (0.22 + 0.2 * Noise.of(i + 3)) * Math.min(1, t * 5), -far / cell * 1.6, i, 0.8);
                }
                boulders.paint(g2, LOOK.light(wave.last()), 1);
            }
            case BURSTS -> roll(g2, boulders, wave, cell, 17, 0.5, t);
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
                for (int i = 0; i < 8; i++) {
                    double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 8, cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t));
                    boulders.add(at[0], at[1], cell * (0.4 + 0.3 * Noise.of(i + 6)) * (1 - 0.5 * t * t), i + t * 3, i, 1);
                }
                boulders.paint(g2, LOOK.light(wave.last()), AuraShapes.ends(t));
            }
            case FALLS -> {
                tufts(g2, wave, cell, t);
                roll(g2, boulders, wave, cell, 20, 0.62, t);
            }
        }
    }

    /** Boulders rolling out over the board, each in a furrow that closes behind it. */
    private static void roll(Graphics2D g2, Boulders boulders, BossWaveDraw wave, int cell, int n, double size, double t) {
        Path2D.Double furrows = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.6 * Noise.of(i + 20)) * EnemyEffects.TAU / n;
            double far = wave.reach() * (0.45 + 0.55 * Noise.of(i + 21)) * Easing.out(t);
            double own = cell * size * (0.55 + 0.6 * Noise.of(i + 22)) * (1 - Easing.inOut(0.7, 1, t));
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
            AuraShapes.addKite(furrows, wave.x(), wave.y(), angle, far * (0.35 + 0.65 * t), far, own * 1.5, 0.96);
            boulders.add(at[0], at[1], own, far / (cell * size), i, 0.9);
        }
        AuraShapes.fill(g2, SIDE, 0.7 * (1 - t), furrows);
        boulders.paint(g2, LOOK.light(wave.last()), 1);
    }

    /** Moss growing over the board where the slide came by, in low cushions, and drying up. */
    private static void tufts(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double low = AuraShapes.path();
        Path2D.Double top = AuraShapes.path();
        int n = 44;
        for (int i = 1; i < n; i++) {
            double age = t - 0.75 * AuraShapes.passes(AuraShapes.spreadFar(i, n, wave.reach()), wave.reach());
            double up = Easing.out(Math.clamp(age * 6, 0, 1)) * (1 - Easing.inOut(0.25, 0.45, age)) * (1 - Easing.inOut(0.85, 1, t));
            if (up > 0.02) {
                double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach());
                double size = cell * (0.35 + 0.4 * Noise.of(i + 30)) * up;
                AuraShapes.addPool(low, at[0], at[1] + size * 0.2, size, i);
                AuraShapes.addPool(top, at[0] - size * 0.1, at[1] - size * 0.1, size * 0.66, i + 3);
            }
        }
        AuraShapes.fill(g2, BeingPainter.mix(LOOK.light(), LOOK.dark(), 0.35), 0.85, low);
        AuraShapes.fill(g2, LOOK.lastLight(), 0.85, top);
    }
}
