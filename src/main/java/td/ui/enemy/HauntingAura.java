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
 * The Haunting's light: graves round it and corpse lights drifting among them, more each phase. They
 * swirl in as it turns and flee out over the board; as it falls, lights all over the board rise and go out.
 */
final class HauntingAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.HAUNTING);
    private static final Color STONE = BeingPainter.mix(LOOK.material().lit(), LOOK.dark(), 0.35);
    private static final Color STONE_SIDE = BeingPainter.mix(LOOK.material().lit(), LOOK.dark(), 0.75);
    private static final Color CORE = new Color(0xE9FFF6);
    /** What the lights round it show of themselves, so that its lamp stays the brightest thing there. */
    private static final double QUIET = 0.7;
    /** How far a light's tip is blown aside, against how wide it is. */
    private static final double LEANS = 1.1;
    /** The share of its fall's wave in which its lamp goes out. */
    private static final double LAMP_SHARE = (double) HauntingFrameBuilder.LAMP_TICKS / BossFrameBuilder.WAVES_TICKS;

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.85, LOOK.light(last), 0.45);
        // Graves round it, more each phase; in its last they stand tipped, as if what lay in them had risen.
        SolidPieces graves = new SolidPieces();
        int n = 4 + (int) Math.round(6 * stage);
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.5 * Noise.of(i + 4)) * EnemyEffects.TAU / n + 0.4;
            double[] at = AuraShapes.round(0, 0, angle, r * (0.55 + 0.3 * Noise.of(i + 5)));
            double tilt = (Noise.of(i + 6) - 0.5) * (last ? 0.9 : 0.25);
            graves.add(r * 0.025, grave(at[0], at[1], r * (0.055 + 0.02 * Noise.of(i + 7)), tilt));
        }
        graves.paint(g2, STONE, STONE_SIDE, 0.92);
    }

    /** A gravestone standing on ({@code x, y}), {@code half} wide to a side, its round head up, leaning by {@code tilt}. */
    private static double[][] grave(double x, double y, double half, double tilt) {
        double tall = half * 2.6;
        double[][] local = new double[9][];
        local[0] = new double[] {-half, 0};
        local[1] = new double[] {-half, -tall + half};
        for (int k = 0; k <= 4; k++) {
            double a = Math.PI + k * Math.PI / 4;
            local[2 + k] = new double[] {Math.cos(a) * half, -tall + half + Math.sin(a) * half};
        }
        local[7] = new double[] {half, -tall + half};
        local[8] = new double[] {half, 0};
        double cos = Math.cos(tilt);
        double sin = Math.sin(tilt);
        double[][] corners = new double[local.length][];
        for (int k = 0; k < local.length; k++) {
            corners[k] = new double[] {x + local[k][0] * cos - local[k][1] * sin, y + local[k][0] * sin + local[k][1] * cos};
        }
        return corners;
    }

    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        double r = light.radius();
        int n = 3 + Math.round(4 * light.stage());
        Wisps wisps = new Wisps();
        for (int i = 0; i < n; i++) {
            double angle = light.seconds() * (0.25 + 0.06 * (i % 3)) + i * EnemyEffects.TAU / n;
            double far = r * (0.62 + 0.18 * Math.sin(light.seconds() * 0.7 + i * 2.3));
            double[] at = AuraShapes.round(light.x(), light.y(), angle, far);
            wisps.add(at[0], at[1] * 0.85 + light.y() * 0.15, r * (0.034 + 0.012 * Noise.of(i + 21)), angle - Math.PI / 2, light.seconds() * 5 + i * 1.9);
        }
        wisps.paint(g2, light.last(), shows * QUIET);
    }

    /** Corpse lights: small flames of the boss's colour, each round a pale heart, that stand up and lean as they drift. */
    private static final class Wisps {

        private final Path2D.Double flames = AuraShapes.path();
        private final Path2D.Double hearts = AuraShapes.path();

        /** One {@code r} wide, its tip blown the way {@code behind} points, {@code flicker} radians through its flickering. */
        void add(double x, double y, double r, double behind, double flicker) {
            if (r > 0) {
                double lean = LEANS * Math.cos(behind) + 0.35 * Math.sin(flicker);
                AuraShapes.addTongues(this.flames, x, y, r * (1 + 0.1 * Math.sin(flicker * 1.7)), lean);
                AuraShapes.addTongues(this.hearts, x, y + r * 0.3, r * 0.5, lean * 0.8);
            }
        }

        void paint(Graphics2D g2, boolean last, double alpha) {
            AuraShapes.fill(g2, LOOK.light(last), alpha * 0.9, this.flames);
            AuraShapes.fill(g2, CORE, alpha, this.hearts);
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        Wisps wisps = new Wisps();
        switch (wave.moment()) {
            case ENTERS -> {
                for (int i = 0; i < 5; i++) {
                    double[] at = AuraShapes.round(wave.x(), wave.y(), i * EnemyEffects.TAU / 5 + 0.6, wave.reach() * (0.3 + 0.4 * Easing.out(t)));
                    wisps.add(at[0], at[1] - cell * 1.2 * t * t, cell * 0.18 * Math.sin(Math.PI * Math.min(1, t * 1.2)), Math.PI / 2, t * 12 + i);
                }
                wisps.paint(g2, false, 1);
            }
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                for (int i = 0; i < 14; i++) {
                    double run = EnemyEffects.frac(t * 1.4 + Noise.of(i + 3));
                    double angle = i * EnemyEffects.TAU / 14 + 2.6 * run;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (1 - run) + cell * 0.8);
                    wisps.add(at[0], at[1], cell * 0.16 * Math.min(1, t * 4) * Math.sin(Math.PI * run), angle - 0.6, t * 14 + i);
                }
                wisps.paint(g2, wave.last(), 1);
            }
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.light(wave.last()), 0.9 * Math.max(0, 1 - t * 2));
                flee(wisps, wave, cell, 16, 0.42, t);
                wisps.paint(g2, wave.last(), AuraShapes.ends(t));
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, CORE, 0.9 * (1 - t) * (1 - t));
                flee(wisps, wave, cell, 10, 0.3, t);
                wisps.paint(g2, wave.last(), AuraShapes.ends(t));
            }
            case FALLS -> {
                // Nothing rises before its lamp is out.
                double out = Math.max(0, (t - LAMP_SHARE) / (1 - LAMP_SHARE));
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, LOOK.lastLight(), 0.9 * Math.min(1, t / LAMP_SHARE) * (1 - out) * (1 - out));
                int n = 64;
                for (int i = 1; i < n; i++) {
                    double age = out - 0.55 * AuraShapes.passes(AuraShapes.spreadFar(i, n, wave.reach()), wave.reach());
                    double up = Math.clamp(age * 4, 0, 1);
                    double size = cell * (0.3 + 0.2 * Noise.of(i + 8)) * Math.sin(Math.PI * Math.min(1, up * 0.6 + Easing.inOut(0.2, 0.45, age) * 0.4));
                    double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach());
                    wisps.add(at[0] + Math.sin(age * 9 + i) * cell * 0.15, at[1] - Easing.inOut(Math.clamp(age * 2.2, 0, 1)) * cell * 1.8, size * 0.62, Math.PI / 2, age * 16 + i);
                }
                wisps.paint(g2, true, 1);
            }
        }
    }

    /** Lights fleeing out along curves. */
    private static void flee(Wisps wisps, BossWaveDraw wave, int cell, int n, double size, double t) {
        for (int i = 0; i < n; i++) {
            double out = Easing.out(t);
            double angle = (i + 0.5 * Noise.of(i + 11)) * EnemyEffects.TAU / n + 0.8 * Math.sin(out * 3 + i);
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, cell * 0.6 + wave.reach() * out * (0.55 + 0.45 * Noise.of(i + 12)));
            wisps.add(at[0], at[1], cell * size * 0.62 * (1 - 0.5 * t), angle + Math.PI, t * 16 + i);
        }
    }

}
