package td.ui.enemy;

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
 * The Long Winter's light: one crystal of snow lying under it, that grows more barbs each phase. As it breaks into a
 * phase that crystal grows over the whole board, and thins away.
 */
final class LongWinterAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.LONG_WINTER);
    private static final Color LIT = new Color(0xD2EEFF);
    private static final Color SHADE = new Color(0x3F9BEA);
    private static final int ARMS = 6;
    private static final double TURNED = 0.26;

    @Override
    public void light(Graphics2D g2, BossLightDraw light, int cell) {
        double r = light.radius();
        double s = light.strength();
        Glows.paint(g2, light.x(), light.y(), r * 0.85, LOOK.light(light.last()), s * 0.6);
        Path2D.Double plate = AuraShapes.path();
        double[][] corners = new double[ARMS][];
        for (int i = 0; i < ARMS; i++) {
            corners[i] = AuraShapes.round(light.x(), light.y(), TURNED + (i + 0.5) * EnemyEffects.TAU / ARMS, r * (0.36 + 0.12 * light.stage()));
        }
        AuraShapes.add(plate, corners);
        AuraShapes.fill(g2, SHADE, s * 0.5, plate);
        Crystal crystal = new Crystal(light.x(), light.y());
        crystal.grow(r * (1 + 0.02 * Math.sin(light.seconds() * 1.2)), r, 1 + Math.round(3 * light.stage()), r * 0.13);
        crystal.paint(g2, Math.min(1, s * 1.5), Math.min(1, s * 1.5));
    }

    /** One crystal of snow: a lit and a shaded half to every arm and barb. */
    private static final class Crystal {

        private final double x;
        private final double y;
        private final Path2D.Double lit = AuraShapes.path();
        private final Path2D.Double shade = AuraShapes.path();

        Crystal(double x, double y) {
            this.x = x;
            this.y = y;
        }

        /** Its arms, grown {@code front} out of {@code whole}, with {@code barbs} to a side. */
        void grow(double front, double whole, int barbs, double wide) {
            for (int arm = 0; arm < ARMS; arm++) {
                double angle = TURNED + arm * EnemyEffects.TAU / ARMS;
                this.blade(new double[] {this.x, this.y}, angle, front, wide);
                for (int b = 1; b <= barbs; b++) {
                    double root = whole * (0.2 + 0.68 * b / (barbs + 0.6));
                    double full = whole * 0.36 * (1.15 - root / whole);
                    double grown = Math.min(full, (front - root) * 0.9);
                    double[] at = AuraShapes.round(this.x, this.y, angle, root);
                    this.blade(at, angle + Math.PI / 3, grown, wide * 0.8);
                    this.blade(at, angle - Math.PI / 3, grown, wide * 0.8);
                }
            }
        }

        private void blade(double[] root, double angle, double length, double wide) {
            if (length <= 0 || wide <= 0) {
                return;
            }
            double[] tip = AuraShapes.round(root[0], root[1], angle, length);
            double[] middle = AuraShapes.round(root[0], root[1], angle, length * 0.3);
            double nx = -Math.sin(angle) * wide / 2;
            double ny = Math.cos(angle) * wide / 2;
            AuraShapes.add(ny < 0 ? this.lit : this.shade, root, new double[] {middle[0] + nx, middle[1] + ny}, tip);
            AuraShapes.add(ny < 0 ? this.shade : this.lit, root, new double[] {middle[0] - nx, middle[1] - ny}, tip);
        }

        void paint(Graphics2D g2, double litAlpha, double shadeAlpha) {
            AuraShapes.fill(g2, SHADE, shadeAlpha, this.shade);
            AuraShapes.fill(g2, LIT, litAlpha, this.lit);
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                Crystal crystal = new Crystal(wave.x(), wave.y());
                crystal.grow(wave.reach() * Easing.out(t * 1.6), wave.reach(), 3, cell * 0.28 * (1 - Easing.inOut(0.35, 1, t)));
                crystal.paint(g2, 0.85, 0.6);
            }
            case GATHERS -> gather(g2, wave, cell);
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, LIT, 0.9 * Math.max(0, 1 - t * 2.5));
                Crystal crystal = new Crystal(wave.x(), wave.y());
                crystal.grow(wave.reach() * Easing.out(t * 1.35), wave.reach(), 7, cell * 0.52 * (1 - Easing.inOut(0.45, 1, t)));
                crystal.paint(g2, 0.85, 0.6);
            }
            case SHIELD_BREAKS -> floes(g2, wave, cell, t);
            case FALLS -> {
                // It freezes over and shatters, and the thaw clears the board: nothing of its light runs ahead of that.
            }
        }
    }

    /** Snow sucked in on a wind that turns round it, the crystal growing under it meanwhile. */
    private static void gather(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        Crystal crystal = new Crystal(wave.x(), wave.y());
        crystal.grow(cell * 2.2 * Easing.inOut(0.3, 1, t), cell * 2.2, 2, cell * 0.2);
        crystal.paint(g2, 0.9 * t, 0.7 * t);
        Path2D.Double snow = AuraShapes.path();
        for (int i = 0; i < 40; i++) {
            double own = EnemyEffects.frac(t * 2.1 + Noise.of(i + 21));
            double in = own * own;
            double far = wave.reach() * 1.1 * (1 - in) + cell * 0.6;
            double angle = i * 2.399963 + 2.2 * in;
            double length = cell * (0.25 + 1.1 * own) * (0.5 + 0.5 * t);
            double wide = cell * 0.1 * Math.sin(own * Math.PI) * (0.6 + t);
            double back = angle - length / far * 0.35;
            AuraShapes.add(snow, AuraShapes.round(wave.x(), wave.y(), angle, far), AuraShapes.round(wave.x(), wave.y(), back, far + length * 0.2 + wide),
                    AuraShapes.round(wave.x(), wave.y(), angle - length / far * 0.8, far + length * 0.6),
                    AuraShapes.round(wave.x(), wave.y(), back, far + length * 0.2 - wide));
        }
        AuraShapes.fill(g2, LIT, Math.min(1, t * 3) * 0.9, snow);
    }

    /** The ice under it breaking into floes that drift apart. */
    private static void floes(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 1.7, LIT, 0.9 * (1 - t) * (1 - t));
        Path2D.Double lit = AuraShapes.path();
        Path2D.Double shade = AuraShapes.path();
        int n = 9;
        double out = Easing.out(t);
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.35 * Noise.of(i + 61)) * EnemyEffects.TAU / n;
            double size = cell * (0.42 + 0.3 * Noise.of(i + 63)) * (1 - 0.75 * t * t);
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, cell * 0.5 + (wave.reach() - cell * 0.9) * out * (0.75 + 0.25 * Noise.of(i + 62)));
            double turn = angle + 0.8 * out * (Noise.of(i + 64) - 0.5);
            double[][] c = new double[5][];
            for (int k = 0; k < 5; k++) {
                c[k] = AuraShapes.round(at[0], at[1], turn + k * EnemyEffects.TAU / 5, size * (0.75 + 0.45 * Noise.of(i * 5 + k)));
            }
            AuraShapes.add(lit, c);
            for (double[] corner : c) {
                corner[1] += size * 0.28;
            }
            AuraShapes.add(shade, c);
        }
        double shows = Math.min(1, 2 * (1 - t));
        AuraShapes.fill(g2, SHADE, 0.9 * shows, shade);
        AuraShapes.fill(g2, LIT, 0.95 * shows, lit);
    }
}
