package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Untouchable's light: the strokes of her blade hanging in a ring round her, more and deeper red each phase. Points
 * close on her as she turns, then cuts cross the whole board; as she falls, petals are thrown to her. Her opening guard
 * is what her shield's break shows.
 */
final class UntouchableAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.UNTOUCHABLE);
    private static final Color PALE = LOOK.material().lit();
    private static final Color WINE = BeingPainter.mix(LOOK.lastLight(), LOOK.dark(), 0.35);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, LOOK.light(last), 0.6);
    }

    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        double r = light.radius();
        int n = 3 + Math.round(3 * light.stage());
        Path2D.Double outer = AuraShapes.path();
        Path2D.Double inner = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double at = i * EnemyEffects.TAU / n;
            AuraShapes.addSickle(outer, light.x(), light.y(), r * 0.94, at + light.seconds() * 0.22, 1.25 / n + 0.18, r * 0.1);
            AuraShapes.addSickle(inner, light.x(), light.y(), r * 0.72, at + 0.5 - light.seconds() * 0.3, 1.1 / n + 0.12, r * 0.08);
        }
        AuraShapes.fill(g2, LOOK.light(light.last()), shows * 0.85, outer);
        AuraShapes.fill(g2, PALE, shows * 0.8, inner);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                Path2D.Double strokes = AuraShapes.path();
                for (int i = 0; i < 2; i++) {
                    AuraShapes.addSickle(strokes, wave.x(), wave.y(), wave.reach() * (0.55 + 0.4 * Easing.out(t)), i * Math.PI + 2.4 * Easing.out(t),
                            0.9 * Math.sin(Math.PI * Math.min(1, 0.15 + t)), cell * 0.5 * (1 - t));
                }
                AuraShapes.fill(g2, PALE, AuraShapes.ends(t), strokes);
            }
            case GATHERS -> points(g2, wave, cell, t);
            case BURSTS -> cuts(g2, wave, cell, t);
            case SHIELD_BREAKS -> {
                // The blades of her opening guard tell it.
            }
            case FALLS -> petals(g2, wave, cell, t);
        }
    }

    /** Points of blades closing on her from all sides, turning into line as they come. */
    private static void points(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double lit = AuraShapes.path();
        Path2D.Double shade = AuraShapes.path();
        double in = Easing.inOut(t);
        for (int i = 0; i < 12; i++) {
            double far = wave.reach() * (1 - in) * (0.8 + 0.2 * Noise.of(i)) + cell * 0.9;
            double angle = i * EnemyEffects.TAU / 12 + 0.9 * (1 - in);
            double long0 = cell * (0.7 + 0.8 * t);
            double[] tip = AuraShapes.round(wave.x(), wave.y(), angle, far);
            double[] end = AuraShapes.round(wave.x(), wave.y(), angle, far + long0);
            double[] left = AuraShapes.round(wave.x(), wave.y(), angle + cell * 0.1 / far, far + long0 * 0.35);
            double[] right = AuraShapes.round(wave.x(), wave.y(), angle - cell * 0.1 / far, far + long0 * 0.35);
            AuraShapes.add(lit, tip, left, end);
            AuraShapes.add(shade, tip, right, end);
        }
        double shows = Math.min(1, t * 4);
        Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
        AuraShapes.fill(g2, LOOK.light(wave.last()), shows, shade);
        AuraShapes.fill(g2, PALE, shows, lit);
    }

    /** Cut after cut right across the board, each there at once and closing from its ends. */
    private static void cuts(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double wide = AuraShapes.path();
        Path2D.Double edge = AuraShapes.path();
        for (int i = 0; i < 9; i++) {
            double age = (t - 0.045 * i) / 0.55;
            if (age <= 0 || age >= 1) {
                continue;
            }
            double angle = i * 2.1 + 0.4;
            double aside = (Noise.of(i + 4) - 0.5) * 5 * cell;
            double x = wave.x() - Math.sin(angle) * aside;
            double y = wave.y() + Math.cos(angle) * aside;
            double half = wave.reach() * (0.75 + 0.25 * Noise.of(i + 6)) * Math.min(1, age * 7) * (1 - 0.35 * Easing.inOut(0.5, 1, age));
            double thick = cell * 0.5 * (1 - age);
            AuraShapes.addKite(wide, x, y, angle, -half, half, thick, 0.4);
            AuraShapes.addKite(edge, x, y, angle, -half * 0.9, half * 0.9, thick * 0.4, 0.4);
        }
        Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.light(wave.last()), 0.9 * Math.max(0, 1 - t * 2));
        AuraShapes.fill(g2, LOOK.light(wave.last()), 0.95, wide);
        AuraShapes.fill(g2, Color.WHITE, 0.95, edge);
    }

    private static void petals(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, LOOK.light(), 0.9 * (1 - t) * (1 - t));
        Path2D.Double[] tones = {AuraShapes.path(), AuraShapes.path(), AuraShapes.path()};
        int n = 110;
        for (int i = 0; i < n; i++) {
            double far = AuraShapes.spreadFar(i, n, wave.reach());
            double own = Math.clamp((t - 0.25 * Noise.of(i + 3)) / 0.5, 0, 1);
            double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach() * (1 - 0.25 * (1 - Easing.out(own))));
            double lifted = (1 - Easing.inOut(own)) * cell * (1.5 + 2 * Noise.of(i + 5));
            double size = cell * (0.46 + 0.36 * Noise.of(i + 9)) * Math.min(1, own * 5) * (1 - Easing.inOut(0.78, 1, t - 0.05 * far / wave.reach()));
            if (size > 0) {
                double turn = i + 2.2 * Math.sin(own * 4 + i);
                AuraShapes.addLeaf(tones[i % 3], at[0] + Math.sin(own * 6 + i) * cell * 0.3 * (1 - own), at[1] - lifted, turn, size, size * 0.62, 0.15);
            }
        }
        AuraShapes.fill(g2, WINE, 0.95, tones[0]);
        AuraShapes.fill(g2, LOOK.light(), 0.95, tones[1]);
        AuraShapes.fill(g2, PALE, 0.95, tones[2]);
    }
}
