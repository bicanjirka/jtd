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
 * The Haunting's light: grave mist lying round it, and corpse lights that drift round it in it, more each phase. They
 * swirl in as it turns and flee out over the board; as it falls, lights all over the board rise and go out.
 */
final class HauntingAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.HAUNTING);
    private static final Color MIST = BeingPainter.mix(LOOK.material().lit(), LOOK.dark(), 0.45);
    private static final Color CORE = new Color(0xE9FFF6);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.85, LOOK.light(last), 0.45);
        Path2D.Double mist = AuraShapes.path();
        for (int i = 0; i < 7; i++) {
            double[] at = AuraShapes.round(0, 0, i * EnemyEffects.TAU / 7 + 0.3, r * (0.35 + 0.25 * Noise.of(i + 4)));
            AuraShapes.addPool(mist, at[0] * 1.3, at[1] * 0.75, r * (0.22 + 0.1 * Noise.of(i + 5)), i);
        }
        AuraShapes.fill(g2, MIST, 0.35, mist);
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
            wisps.add(at[0], at[1] * 0.85 + light.y() * 0.15, r * 0.06, angle - Math.PI / 2 + 0.3 * Math.sin(light.seconds() * 2 + i));
        }
        wisps.paint(g2, light.last(), shows);
    }

    /** Corpse lights: a round flame of the boss's colour with its tail, and its pale heart. */
    private static final class Wisps {

        private final Path2D.Double flames = AuraShapes.path();
        private final Path2D.Double hearts = AuraShapes.path();

        /** One {@code r} wide, its tail streaming the way {@code behind} points. */
        void add(double x, double y, double r, double behind) {
            if (r > 0) {
                AuraShapes.addDisc(this.flames, x, y, r);
                AuraShapes.addKite(this.flames, x, y, behind, -r * 0.2, r * 3.4, r * 1.7, 0.1);
                AuraShapes.addDisc(this.hearts, x, y, r * 0.55);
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
                    wisps.add(at[0], at[1] - cell * 1.2 * t * t, cell * 0.18 * Math.sin(Math.PI * Math.min(1, t * 1.2)), Math.PI / 2 + 0.4 * Math.sin(t * 6 + i));
                }
                wisps.paint(g2, false, 1);
            }
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                for (int i = 0; i < 14; i++) {
                    double run = EnemyEffects.frac(t * 1.4 + Noise.of(i + 3));
                    double angle = i * EnemyEffects.TAU / 14 + 2.6 * run;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (1 - run) + cell * 0.8);
                    wisps.add(at[0], at[1], cell * 0.16 * Math.min(1, t * 4) * Math.sin(Math.PI * run), angle - 0.6);
                }
                wisps.paint(g2, wave.last(), 1);
            }
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.light(wave.last()), 0.9 * Math.max(0, 1 - t * 2));
                flee(wisps, wave, cell, 24, 0.3, t);
                wisps.paint(g2, wave.last(), AuraShapes.ends(t));
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, CORE, 0.9 * (1 - t) * (1 - t));
                curls(g2, wave, cell, t);
                flee(wisps, wave, cell, 7, 0.22, t);
                wisps.paint(g2, wave.last(), AuraShapes.ends(t));
            }
            case FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
                int n = 50;
                for (int i = 1; i < n; i++) {
                    double age = t - 0.55 * AuraShapes.passes(AuraShapes.spreadFar(i, n, wave.reach()), wave.reach());
                    double up = Math.clamp(age * 4, 0, 1);
                    double size = cell * (0.17 + 0.12 * Noise.of(i + 8)) * Math.sin(Math.PI * Math.min(1, up * 0.6 + Easing.inOut(0.2, 0.45, age) * 0.4));
                    double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach());
                    wisps.add(at[0] + Math.sin(age * 9 + i) * cell * 0.15, at[1] - Easing.inOut(Math.clamp(age * 2.2, 0, 1)) * cell * 1.8, size * 0.8, Math.PI / 2 + 0.3 * Math.sin(age * 7 + i));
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
            wisps.add(at[0], at[1], cell * size * 0.8 * (1 - 0.5 * t), angle + Math.PI);
        }
    }

    /** Its shroud torn into curls of smoke. */
    private static void curls(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double smoke = AuraShapes.path();
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.4 * Noise.of(i + 20)) * EnemyEffects.TAU / 8;
            double far = cell * 0.4 + wave.reach() * 0.8 * Easing.out(t);
            AuraShapes.addSickle(smoke, wave.x(), wave.y(), far, angle + 0.8 * t, 0.35, cell * 0.35 * (1 - t));
        }
        AuraShapes.fill(g2, MIST, AuraShapes.ends(t), smoke);
    }
}
