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
 * The Vigil's light: a rose window thrown on the floor, its lancets lit ring by ring from phase to phase. Shafts close
 * on it as it turns and are thrown out over the board; as it falls, candles are lit over the board ring after ring and
 * snuffed.
 * Its last phase bursts in its own cross of light.
 */
final class VigilAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.VIGIL);
    private static final Color GOLD = new Color(0xE0B62E);
    private static final Color PALE = new Color(0xFFF6C2);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r, last ? PALE : GOLD, 0.45);
        Window window = new Window();
        int lit = 1 + (int) Math.round(2 * stage);
        for (int ring = 0; ring < lit; ring++) {
            window.ring(0, 0, 10, r * (0.42 + 0.2 * ring), r * 0.17, ring % 2 * 0.5, 1);
        }
        window.paint(g2, last ? Color.WHITE : PALE, GOLD, last ? 0.9 : 0.7);
    }

    /** Lancet panes of a round window: gold glass, and the half of each the light stands in. */
    private static final class Window {

        private final Path2D.Double glass = AuraShapes.path();
        private final Path2D.Double lit = AuraShapes.path();

        /** A ring of {@code n} from {@code in} outward, {@code length} long; {@code open} 0 to 1. */
        void ring(double x, double y, int n, double in, double length, double shift, double open) {
            if (open <= 0.02) {
                return;
            }
            double wide = Math.min(length * 0.24, Math.PI * in / n * 0.42) * open;
            for (int i = 0; i < n; i++) {
                double angle = (i + shift) * EnemyEffects.TAU / n;
                this.lancet(this.glass, x, y, angle, in, length, wide, wide);
                this.lancet(this.lit, x, y, angle, in + length * 0.08, length * 0.8, -wide * 0.12, wide * 0.38);
            }
        }

        private void lancet(Path2D into, double x, double y, double angle, double in, double length, double left, double right) {
            double[] foot = AuraShapes.round(x, y, angle, in);
            double[] shoulder = AuraShapes.round(x, y, angle, in + length * 0.68);
            double[] tip = AuraShapes.round(x, y, angle, in + length);
            double nx = -Math.sin(angle);
            double ny = Math.cos(angle);
            AuraShapes.add(into, new double[] {foot[0] + nx * left, foot[1] + ny * left}, new double[] {shoulder[0] + nx * left, shoulder[1] + ny * left}, tip,
                    new double[] {shoulder[0] - nx * right, shoulder[1] - ny * right}, new double[] {foot[0] - nx * right, foot[1] - ny * right});
        }

        void paint(Graphics2D g2, Color lit, Color glass, double alpha) {
            AuraShapes.fill(g2, glass, alpha * 0.85, this.glass);
            AuraShapes.fill(g2, lit, alpha, this.lit);
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        Window window = new Window();
        switch (wave.moment()) {
            case ENTERS -> {
                window.ring(wave.x(), wave.y(), 8, wave.reach() * (0.2 + 0.45 * Easing.out(t)), wave.reach() * 0.3, t * 0.4, Math.sin(Math.PI * Math.min(1, 0.2 + t * 0.8)));
                window.paint(g2, PALE, GOLD, 0.9);
            }
            case GATHERS -> {
                // Shafts of light that narrow and draw in.
                Path2D.Double shafts = AuraShapes.path();
                double in = Easing.inOut(t);
                for (int i = 0; i < 10; i++) {
                    double far = wave.reach() * (1.15 - in) + cell * 0.8;
                    AuraShapes.addKite(shafts, wave.x(), wave.y(), (i + 0.3 * Noise.of(i)) * EnemyEffects.TAU / 10 + 0.5 * in, cell * 0.6, far, cell * (0.7 - 0.4 * t), 0.8);
                }
                Glows.paint(g2, wave.x(), wave.y(), cell * 2.2, PALE, 0.8 * t * t);
                AuraShapes.fill(g2, PALE, 0.15 + 0.6 * t, shafts);
            }
            case BURSTS -> {
                if (!wave.last()) {
                    Glows.paint(g2, wave.x(), wave.y(), cell * 3, PALE, 0.9 * Math.max(0, 1 - t * 2));
                    shafts(g2, wave, cell, t);
                }
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, PALE, 0.9 * (1 - t) * (1 - t));
                shards(g2, wave, cell, t);
            }
            case FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 4, PALE, 0.95 * Math.max(0, 1 - t * 1.6));
                candles(g2, wave, cell, t, 0.45);
            }
        }
    }

    /** Shafts of light thrown out over the board as from a window opened, widening as they fade. */
    private static void shafts(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double shafts = AuraShapes.path();
        double out = Easing.out(Math.min(1, t * 1.6));
        for (int i = 0; i < 10; i++) {
            double angle = (i + 0.3 * Noise.of(i)) * EnemyEffects.TAU / 10;
            AuraShapes.addKite(shafts, wave.x(), wave.y(), angle, cell * 0.6, cell + wave.reach() * out, cell * (0.5 + 0.9 * t), 0.85);
        }
        AuraShapes.fill(g2, PALE, 0.7 * AuraShapes.ends(t), shafts);
    }

    /** Candles over the whole board, ring after ring, each lit for {@code stays} of the moment and then snuffed. */
    private static void candles(Graphics2D g2, BossWaveDraw wave, int cell, double t, double stays) {
        Path2D.Double wax = AuraShapes.path();
        Path2D.Double flames = AuraShapes.path();
        Path2D.Double hearts = AuraShapes.path();
        for (int ring = 0; ring < 6; ring++) {
            double age = t - 0.085 * ring;
            double up = Easing.out(Math.clamp(age * 8, 0, 1)) * (1 - Easing.inOut(stays + 0.1, stays + 0.25, age));
            double lit = Easing.out(Math.clamp(age * 8 - 0.4, 0, 1)) * (1 - Easing.inOut(stays, stays + 0.08, age));
            if (up <= 0.02) {
                continue;
            }
            int n = 7 + ring * 5;
            for (int i = 0; i < n; i++) {
                double[] at = AuraShapes.round(wave.x(), wave.y(), (i + ring * 0.5) * EnemyEffects.TAU / n, wave.reach() * (0.1 + 0.15 * ring));
                double tall = cell * (0.5 + 0.35 * Noise.of(i + ring * 30)) * up;
                AuraShapes.add(wax, AuraShapes.block(at[0], at[1] - tall / 2, cell * 0.12, tall / 2, 0));
                AuraShapes.addFlame(flames, at[0], at[1] - tall - cell * 0.18 * lit, cell * 0.16 * lit, Math.sin(age * 9 + i) * 0.3);
                AuraShapes.addFlame(hearts, at[0], at[1] - tall - cell * 0.14 * lit, cell * 0.07 * lit, 0);
            }
        }
        AuraShapes.fill(g2, PALE, 0.95, wax);
        AuraShapes.fill(g2, GOLD, 0.95, flames);
        AuraShapes.fill(g2, Color.WHITE, 0.95, hearts);
    }

    /** Its windows broken: lancet panes flying out and turning as they go. */
    private static void shards(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Window panes = new Window();
        for (int i = 0; i < 9; i++) {
            double angle = (i + 0.6 * Noise.of(i)) * EnemyEffects.TAU / 9;
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t));
            double length = cell * (0.55 + 0.3 * Noise.of(i + 8)) * (1 - 0.5 * t * t);
            double turn = angle + (Noise.of(i + 9) - 0.5) * 6 * t;
            double[] foot = AuraShapes.round(at[0], at[1], turn + Math.PI, length / 2);
            panes.lancet(panes.glass, foot[0], foot[1], turn, 0, length, length * 0.2, length * 0.2);
            panes.lancet(panes.lit, foot[0], foot[1], turn, length * 0.1, length * 0.75, -length * 0.03, length * 0.1);
        }
        panes.paint(g2, Color.WHITE, GOLD, AuraShapes.ends(t));
    }
}
