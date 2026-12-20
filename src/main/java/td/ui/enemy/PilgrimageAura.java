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
import java.util.function.DoubleUnaryOperator;

/**
 * The Pilgrimage's light: a ring of lamps that walks round it, more of them each phase; on its last mile they are eyes.
 * It draws in files of lamps and bursts in what its hood was full of: eyes that open all over the dark board as it
 * passes, and shut one after another as it falls.
 */
final class PilgrimageAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.PILGRIMAGE);
    private static final Color HOOD = PilgrimageBeing.HOOD;
    private static final Color PALE = new Color(0xFFF1CC);
    private static final Color WARM = new Color(0xFFC860);
    /** Turns that spread what is laid over a disc evenly. */
    private static final double GOLDEN = 2.399963;

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.8, LOOK.light(last), 0.6);
    }

    @Override
    public double lies() {
        return 0.8;
    }

    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        double r = light.radius();
        int n = light.last() ? 8 : 6 + Math.round(6 * light.stage());
        double march = light.seconds() * 0.16;
        Path2D.Double pools = AuraShapes.path();
        Path2D.Double lamps = AuraShapes.path();
        Eyes eyes = new Eyes();
        for (int i = 0; i < n; i++) {
            double[] at = AuraShapes.round(light.x(), light.y(), march + i * EnemyEffects.TAU / n, r * 0.78);
            if (light.last()) {
                double blink = 1 - Math.pow(Math.max(0, Math.sin(light.seconds() * 0.8 + i * 2.6)), 24);
                eyes.add(at[0], at[1], r * 0.17, blink);
            } else {
                diamond(pools, at[0], at[1], r * 0.13);
                diamond(lamps, at[0], at[1], r * 0.06);
            }
        }
        AuraShapes.fill(g2, WARM, shows * 0.65, pools);
        AuraShapes.fill(g2, PALE, shows, lamps);
        eyes.paint(g2, shows);
    }

    private static void diamond(Path2D into, double x, double y, double r) {
        AuraShapes.add(into, new double[] {x, y - r * 1.35}, new double[] {x + r, y}, new double[] {x, y + r * 1.35}, new double[] {x - r, y});
    }

    /** Eyes in the dark of a hood, gathered by tone. */
    private static final class Eyes {

        private final Path2D.Double lids = AuraShapes.path();
        private final Path2D.Double rims = AuraShapes.path();
        private final Path2D.Double darks = AuraShapes.path();
        private final Path2D.Double pupils = AuraShapes.path();

        /** One {@code half} wide to each side, {@code open} 0 to 1. */
        void add(double x, double y, double half, double open) {
            if (open > 0.03) {
                almond(this.lids, x, y - half * 0.1 * open, half * 1.3, half * (0.1 + 0.74 * open));
                almond(this.rims, x, y, half * 1.14, half * (0.08 + 0.54 * open));
                almond(this.darks, x, y + half * 0.03, half * 0.95, half * 0.42 * open);
                diamond(this.pupils, x, y, half * 0.34 * open);
            }
        }

        private static void almond(Path2D into, double x, double y, double half, double tall) {
            into.moveTo(x - half, y);
            into.quadTo(x - half * 0.1, y - tall * 2, x + half, y);
            into.quadTo(x + half * 0.1, y + tall * 1.7, x - half, y);
            into.closePath();
        }

        void paint(Graphics2D g2, double alpha) {
            AuraShapes.fill(g2, PilgrimageArt.HOOD_DARK, alpha * 0.9, this.lids);
            AuraShapes.fill(g2, HOOD, alpha * 0.95, this.rims);
            AuraShapes.fill(g2, LOOK.dark(), alpha, this.darks);
            AuraShapes.fill(g2, PALE, alpha, this.pupils);
        }
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> lampsLit(g2, wave, cell, t);
            case GATHERS -> gather(g2, wave, cell);
            case BURSTS -> {
                tatters(g2, wave, 10, cell * 1.5, 4.5 * cell, t * 1.6);
                if (wave.last()) {
                    eyesOpen(g2, wave, cell, t);
                } else {
                    lampsOver(g2, wave, cell, t);
                }
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, PALE, 0.9 * (1 - t) * (1 - t));
                tatters(g2, wave, 9, cell * 0.95, wave.reach(), t);
            }
            case FALLS -> eyesShut(g2, wave, cell, t);
        }
    }

    /** The tap of its staff: a small ring of lamps lit one after another, then out. */
    private static void lampsLit(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double pools = AuraShapes.path();
        Path2D.Double lamps = AuraShapes.path();
        for (int i = 0; i < 9; i++) {
            double up = Math.sin(Math.clamp((t - i * 0.035) / 0.7, 0, 1) * Math.PI);
            double[] at = AuraShapes.round(wave.x(), wave.y(), i * EnemyEffects.TAU / 9 - 1.2, wave.reach() * (0.3 + 0.65 * Easing.out(t)));
            diamond(pools, at[0], at[1], cell * 0.36 * up);
            diamond(lamps, at[0], at[1], cell * 0.16 * up);
        }
        AuraShapes.fill(g2, WARM, 0.55, pools);
        AuraShapes.fill(g2, PALE, 0.95, lamps);
    }

    /** Files of lamps coming in from all sides, faster the nearer, and the light they make together. */
    private static void gather(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        Glows.paint(g2, wave.x(), wave.y(), cell * (1.2 + 1.6 * t), LOOK.light(wave.last()), 0.8 * t * t);
        Path2D.Double pools = AuraShapes.path();
        Path2D.Double lamps = AuraShapes.path();
        for (int file = 0; file < 7; file++) {
            for (int i = 0; i < 6; i++) {
                double own = t * 1.9 - i * 0.17 - 0.1 * Noise.of(file);
                if (own <= 0 || own >= 1) {
                    continue;
                }
                double in = own * own * (3 - 2 * own);
                double angle = file * EnemyEffects.TAU / 7 + 1.1 * (1 - in) * (1 - in);
                double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * 1.15 * (1 - in) + cell * 0.5);
                double size = Math.min(1, own * 5) * Math.min(1, (1 - own) * 6);
                diamond(pools, at[0], at[1], cell * 0.28 * size);
                diamond(lamps, at[0], at[1], cell * 0.14 * size);
            }
        }
        AuraShapes.fill(g2, WARM, 0.55, pools);
        AuraShapes.fill(g2, PALE, 0.95, lamps);
    }

    /** Strips of its hood flying off it. */
    private static void tatters(Graphics2D g2, BossWaveDraw wave, int n, double size, double reach, double t) {
        if (t >= 1) {
            return;
        }
        Path2D.Double shade = AuraShapes.path();
        Path2D.Double lit = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.5 * Noise.of(i + 5)) * EnemyEffects.TAU / n;
            double far = reach * (0.15 + 0.85 * Easing.out(t) * (0.75 + 0.25 * Noise.of(i + 6)));
            double length = size * (0.7 + 0.5 * Noise.of(i + 8)) * (1 - t * t);
            strip(shade, wave, angle, far, length, 0.34);
            strip(lit, wave, angle, far, length, 0.2);
        }
        double shows = Math.min(1, 2 * (1 - t));
        AuraShapes.fill(g2, PilgrimageArt.HOOD_SHADE, shows, shade);
        AuraShapes.fill(g2, HOOD, shows, lit);
    }

    /** One strip of cloth {@code far} out, {@code length} long and curled, {@code wide} of that across. */
    private static void strip(Path2D into, BossWaveDraw wave, double angle, double far, double length, double wide) {
        double bend = length * 0.45 / far;
        double[] tail = AuraShapes.round(wave.x(), wave.y(), angle - bend, far - length * 0.55);
        double[] tip = AuraShapes.round(wave.x(), wave.y(), angle, far + length * 0.45);
        double[] swell = AuraShapes.round(wave.x(), wave.y(), angle + length * (0.1 + wide) / far, far - length * 0.05);
        double[] hollow = AuraShapes.round(wave.x(), wave.y(), angle + length * (0.1 - wide) / far, far - length * 0.05);
        into.moveTo(tail[0], tail[1]);
        into.quadTo(swell[0], swell[1], tip[0], tip[1]);
        into.quadTo(hollow[0], hollow[1], tail[0], tail[1]);
        into.closePath();
    }

    /** When the front, {@code reach} far at 1, comes by what lies {@code far} out. */
    private static double passes(double far, double reach) {
        return 1 - Math.sqrt(Math.max(0, 1 - far / reach));
    }

    private static void lampsOver(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double pools = AuraShapes.path();
        Path2D.Double lamps = AuraShapes.path();
        int n = 36;
        for (int i = 2; i < n; i++) {
            double far = wave.reach() * Math.sqrt((i + 0.5) / n);
            double age = t - passes(far, wave.reach()) * 0.8;
            double up = Easing.inOut(0, 0.07, age) * (1 - Easing.inOut(0.08, 0.3, age));
            if (up > 0.02) {
                double[] at = AuraShapes.round(wave.x(), wave.y(), i * GOLDEN, far);
                diamond(pools, at[0], at[1], cell * 0.9 * up);
                diamond(lamps, at[0], at[1], cell * 0.4 * up);
            }
        }
        AuraShapes.fill(g2, WARM, 0.55, pools);
        AuraShapes.fill(g2, PALE, 0.95, lamps);
    }

    /** The eyes that lie over the board, each {@code open} by when the front comes by it. */
    private static void eyes(Graphics2D g2, BossWaveDraw wave, int cell, DoubleUnaryOperator open) {
        Eyes eyes = new Eyes();
        int n = 46;
        for (int i = 2; i < n; i++) {
            double far = wave.reach() * Math.sqrt((i + 0.5) / n);
            double[] at = AuraShapes.round(wave.x(), wave.y(), i * GOLDEN, far);
            eyes.add(at[0], at[1], cell * (0.42 + 0.4 * Noise.of(i + 44)), open.applyAsDouble(passes(far, wave.reach())));
        }
        eyes.paint(g2, 1);
    }

    private static void eyesOpen(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        eyes(g2, wave, cell, passed -> {
            double age = t - passed * 0.6;
            return Easing.inOut(0, 0.1, age) * (1 - Easing.inOut(0.3, 0.4, age)) * (1 - Easing.inOut(0.9, 1, t));
        });
    }

    /** Its eyes look up all over the board once more and shut, the nearest first. */
    private static void eyesShut(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * (2 + 3 * Easing.out(t)), LOOK.lastLight(), 0.8 * (1 - t) * (1 - t));
        eyes(g2, wave, cell, passed -> {
            double shuts = 0.16 + 0.7 * passed;
            return Easing.inOut(0, 0.12, t) * (1 - Easing.inOut(shuts, shuts + 0.12, t));
        });
    }
}
