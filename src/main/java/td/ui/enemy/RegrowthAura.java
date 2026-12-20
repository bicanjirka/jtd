package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BoltShapes;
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
 * The Regrowth's light: a whorl of leaves growing out from under it, a ring of them more each phase and in flower in its
 * last. Tendrils creep in as it turns, leaves whirl out over the board, and as it falls the board comes into leaf and
 * withers to the orange of its hide.
 */
final class RegrowthAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.REGROWTH);
    private static final Color LEAF = LOOK.light();
    private static final Color SHADE = BeingPainter.mix(LOOK.light(), LOOK.dark(), 0.5);
    private static final Color BLOOM = LOOK.material().lit();

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.95, LOOK.light(last), 0.45);
        Path2D.Double under = AuraShapes.path();
        Path2D.Double over = AuraShapes.path();
        Path2D.Double blooms = AuraShapes.path();
        int rings = last ? 3 : 1 + (int) Math.round(1.4 * stage);
        for (int ring = 0; ring < rings; ring++) {
            int n = 8 + ring * 2;
            for (int i = 0; i < n; i++) {
                double angle = (i + ring * 0.5 + 0.3 * Noise.of(i + ring * 11)) * EnemyEffects.TAU / n;
                double[] stalk = AuraShapes.round(0, 0, angle, r * (0.34 + 0.18 * ring));
                double length = r * (0.22 + 0.06 * Noise.of(i + 7));
                leaf(under, over, stalk[0], stalk[1], angle + 0.45, length);
                if (last && ring == 2 && i % 2 == 0) {
                    double[] tip = AuraShapes.round(0, 0, angle + 0.1, r * 0.9);
                    blossom(blooms, tip[0], tip[1], r * 0.05, i);
                }
            }
        }
        AuraShapes.fill(g2, SHADE, 0.75, under);
        AuraShapes.fill(g2, LOOK.light(last), 0.8, over);
        AuraShapes.fill(g2, BLOOM, 0.95, blooms);
    }

    /** One leaf: its whole blade, and the lit half of it. */
    private static void leaf(Path2D under, Path2D over, double x, double y, double angle, double length) {
        if (length > 0) {
            AuraShapes.addLeaf(under, x, y, angle, length, length * 0.42, 0.14);
            double[] on = AuraShapes.round(x, y, angle - 0.18, length * 0.1);
            AuraShapes.addLeaf(over, on[0], on[1], angle - 0.04, length * 0.8, length * 0.22, 0.1);
        }
    }

    private static void blossom(Path2D into, double x, double y, double r, double turn) {
        for (int k = 0; k < 5; k++) {
            double[] at = AuraShapes.round(x, y, turn + k * EnemyEffects.TAU / 5, r * 0.8);
            AuraShapes.addDisc(into, at[0], at[1], r * 0.62);
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        Path2D.Double under = AuraShapes.path();
        Path2D.Double over = AuraShapes.path();
        Color lit = LOOK.light(wave.last());
        switch (wave.moment()) {
            case ENTERS -> {
                for (int i = 0; i < 9; i++) {
                    double up = Math.sin(Math.PI * Math.clamp(t * 1.2 - 0.2 * Noise.of(i + 4), 0, 1));
                    double angle = (i + 0.4 * Noise.of(i)) * EnemyEffects.TAU / 9;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (0.35 + 0.35 * Noise.of(i + 2)));
                    leaf(under, over, at[0], at[1], angle - 0.5, cell * 0.65 * up);
                    leaf(under, over, at[0], at[1], angle + 0.6, cell * 0.5 * up);
                }
                paint(g2, under, over, lit, 1);
            }
            case GATHERS -> tendrils(g2, wave, cell, t);
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, lit, 0.9 * Math.max(0, 1 - t * 2));
                whirl(under, over, wave, 40, cell * 0.85, 2.2, t);
                paint(g2, under, over, lit, AuraShapes.ends(t));
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, lit, 0.9 * (1 - t) * (1 - t));
                whirl(under, over, wave, 13, cell * 0.62, 0.8, t);
                paint(g2, under, over, lit, AuraShapes.ends(t));
            }
            case FALLS -> comesIntoLeaf(g2, wave, cell, t);
        }
    }

    private static void paint(Graphics2D g2, Path2D under, Path2D over, Color lit, double alpha) {
        AuraShapes.fill(g2, SHADE, 0.95 * alpha, under);
        AuraShapes.fill(g2, lit, alpha, over);
    }

    /** Leaves torn off and whirled round it as they fly out, {@code turns} how far round. */
    private static void whirl(Path2D under, Path2D over, BossWaveDraw wave, int n, double size, double turns, double t) {
        for (int i = 0; i < n; i++) {
            double out = Easing.out(Math.clamp(t * 1.15 - 0.15 * Noise.of(i + 17), 0, 1));
            double angle = i * 2.399963 + turns * out;
            double far = size * 0.8 + (wave.reach() - size) * out * (0.35 + 0.65 * Math.sqrt((i + 0.5) / n));
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, far);
            leaf(under, over, at[0], at[1], angle + 1.2 + 4 * t * (Noise.of(i + 19) - 0.3), size * (0.7 + 0.5 * Noise.of(i + 18)) * (1 - 0.6 * t * t));
        }
    }

    /** Tendrils creeping in along curls, putting out leaves as they come. */
    private static void tendrils(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double stems = AuraShapes.path();
        Path2D.Double under = AuraShapes.path();
        Path2D.Double over = AuraShapes.path();
        int joints = 16;
        for (int i = 0; i < 7; i++) {
            double grown = Easing.inOut(Math.clamp(t * 1.15 - 0.15 * Noise.of(i + 3), 0, 1));
            double[][] stem = new double[joints][];
            for (int k = 0; k < joints; k++) {
                double in = grown * k / (joints - 1);
                double angle = i * EnemyEffects.TAU / 7 + 2.1 * in * in;
                stem[k] = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (1.05 - in) + cell * 0.9 * in);
                if (k % 3 == 2) {
                    double size = cell * 0.5 * Math.clamp((grown - (double) k / joints * 0.8) * 5, 0, 1);
                    leaf(under, over, stem[k][0], stem[k][1], angle + (k % 2 == 0 ? 2.4 : -1.2), size);
                }
            }
            if (grown > 0.02) {
                stems.append(BoltShapes.band(stem, share -> cell * 0.09 * (1.1 - share)), false);
            }
        }
        AuraShapes.fill(g2, SHADE, 0.95, stems);
        paint(g2, under, over, LOOK.light(wave.last()), 1);
    }

    /** Plants springing up over the whole board as the front comes by, in flower, then orange and gone. */
    private static void comesIntoLeaf(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
        Path2D.Double under = AuraShapes.path();
        Path2D.Double over = AuraShapes.path();
        Path2D.Double blooms = AuraShapes.path();
        int n = 46;
        for (int i = 1; i < n; i++) {
            double age = t - 0.7 * AuraShapes.passes(AuraShapes.spreadFar(i, n, wave.reach()), wave.reach());
            double up = Easing.out(Math.clamp(age * 5, 0, 1)) * (1 - Easing.inOut(0.8, 1, t + 0.08 * Noise.of(i)));
            if (up <= 0.02) {
                continue;
            }
            double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach());
            double size = cell * (0.5 + 0.4 * Noise.of(i + 21)) * up;
            for (int k = 0; k < 3; k++) {
                leaf(under, over, at[0], at[1], -Math.PI / 2 + (k - 1) * 1.1 + 0.4 * Noise.of(i + k), size * (k == 1 ? 1 : 0.8));
            }
            if (i % 2 == 0) {
                blossom(blooms, at[0], at[1] - size * 0.9, size * 0.2 * Easing.inOut(0.1, 0.25, age), i);
            }
        }
        double withered = Easing.inOut(0.55, 0.95, t);
        AuraShapes.fill(g2, BeingPainter.mix(SHADE, LOOK.material().dark(), withered), 0.95, under);
        AuraShapes.fill(g2, BeingPainter.mix(LEAF, BLOOM, withered), 1, over);
        AuraShapes.fill(g2, BLOOM, 1, blooms);
    }
}
