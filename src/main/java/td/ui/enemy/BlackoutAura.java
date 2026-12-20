package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BoltShapes;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Blackout's light: the cables of its grid round it, square-cornered, with current pulsing out
 * along them, more each phase. Current runs in as it turns and the grid lights up over the board; as it falls the
 * board's lamps come back, every one in a lamp's own colour.
 */
final class BlackoutAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.BLACKOUT);
    private static final Color CABLE = BeingPainter.mix(LOOK.material().dark(), LOOK.light(), 0.35);
    private static final Color CURRENT = new Color(0xCFE0FF);
    private static final int CABLES = 8;

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.85, LOOK.light(last), 0.55);
        Path2D.Double cables = AuraShapes.path();
        Path2D.Double pads = AuraShapes.path();
        int n = last ? 2 * CABLES : 4 + (int) Math.round(4 * stage);
        for (int i = 0; i < n; i++) {
            double[][] run = cable(0, 0, i, r * 0.42, r * 0.95);
            cables.append(BoltShapes.band(run, _ -> r * 0.03), false);
            AuraShapes.add(pads, AuraShapes.block(run[0][0], run[0][1], r * 0.05, r * 0.05, Math.PI / 4));
            AuraShapes.add(pads, AuraShapes.block(run[2][0], run[2][1], r * 0.05, r * 0.05, Math.PI / 4));
        }
        // In its last phase its whole grid carries current.
        AuraShapes.fill(g2, last ? BeingPainter.mix(CABLE, CURRENT, 0.55) : CABLE, 0.92, cables);
        AuraShapes.fill(g2, LOOK.light(last), 0.95, pads);
    }

    /** Cable {@code i}: out from {@code from} to an elbow, then on at a slant to {@code to}. */
    private static double[][] cable(double x, double y, int i, double from, double to) {
        double angle = (i % CABLES) * EnemyEffects.TAU / CABLES + (i >= CABLES ? Math.PI / CABLES : 0);
        double turn = (i % 2 == 0 ? 1 : -1) * Math.PI / 2;
        double[] start = AuraShapes.round(x, y, angle, from);
        double[] elbow = AuraShapes.round(x, y, angle, from + (to - from) * 0.6);
        double[] end = AuraShapes.round(elbow[0], elbow[1], angle + turn, (to - from) * 0.5);
        return new double[][] {start, elbow, end};
    }

    /** The point {@code share} along a cable. */
    private static double[] along(double[][] run, double share) {
        double first = Math.hypot(run[1][0] - run[0][0], run[1][1] - run[0][1]);
        double second = Math.hypot(run[2][0] - run[1][0], run[2][1] - run[1][1]);
        double at = share * (first + second);
        int leg = at < first ? 0 : 1;
        double part = leg == 0 ? at / first : (at - first) / second;
        return new double[] {run[leg][0] + (run[leg + 1][0] - run[leg][0]) * part, run[leg][1] + (run[leg + 1][1] - run[leg][1]) * part};
    }

    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        double r = light.radius();
        int n = 4 + Math.round(4 * light.stage());
        Path2D.Double pulses = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double share = EnemyEffects.frac(light.seconds() * (light.last() ? 0.7 : 0.4) + Noise.of(i));
            double[] at = along(cable(light.x(), light.y(), i, r * 0.42, r * 0.95), share);
            AuraShapes.addDisc(pulses, at[0], at[1], r * 0.035 * Math.sin(Math.PI * share));
        }
        AuraShapes.fill(g2, CURRENT, shows, pulses);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> grid(g2, wave, cell, 6, wave.reach(), t, 0.3);
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                Path2D.Double cables = AuraShapes.path();
                Path2D.Double pulses = AuraShapes.path();
                for (int i = 0; i < 2 * CABLES; i++) {
                    double[][] run = cable(wave.x(), wave.y(), i, cell * 0.6, wave.reach());
                    cables.append(BoltShapes.band(run, _ -> cell * 0.05), false);
                    for (int k = 0; k < 3; k++) {
                        double share = 1 - EnemyEffects.frac(t * 1.8 + k / 3.0 + Noise.of(i));
                        double[] at = along(run, share);
                        AuraShapes.addDisc(pulses, at[0], at[1], cell * 0.12 * Math.min(1, t * 4));
                    }
                }
                AuraShapes.fill(g2, CABLE, Math.min(1, t * 3) * 0.9, cables);
                AuraShapes.fill(g2, CURRENT, 1, pulses);
            }
            case BURSTS -> grid(g2, wave, cell, 2 * CABLES, wave.reach(), t, 1);
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, CURRENT, 0.9 * (1 - t) * (1 - t));
                Path2D.Double sparks = AuraShapes.path();
                for (int i = 0; i < 10; i++) {
                    double angle = (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 10;
                    double far = cell * 0.5 + AuraShapes.thrown(wave.reach(), i, t);
                    double[][] zig = AuraShapes.jagged(AuraShapes.round(wave.x(), wave.y(), angle, far * 0.6), angle, far * 0.4 + cell * 0.2, i, 4, 0.25);
                    sparks.append(BoltShapes.band(zig, _ -> cell * 0.05 * (1 - t)), false);
                }
                AuraShapes.fill(g2, CURRENT, AuraShapes.ends(t), sparks);
            }
            case FALLS -> lampsBack(g2, wave, cell, t);
        }
    }

    /** Its grid lit over {@code reach}: cables drawn out from it, the current running ahead to their ends. */
    private static void grid(Graphics2D g2, BossWaveDraw wave, int cell, int n, double reach, double t, double flash) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 3 * flash + cell, CURRENT, 0.9 * Math.max(0, 1 - t * 2));
        Path2D.Double cables = AuraShapes.path();
        Path2D.Double heads = AuraShapes.path();
        double out = Easing.out(Math.min(1, t * 1.6));
        for (int i = 0; i < n; i++) {
            double[][] run = cable(wave.x(), wave.y(), i, cell * 0.5, reach * (0.65 + 0.35 * Noise.of(i + 3)));
            double[] head = along(run, out);
            double[][] lit = out * 2 < 1 ? new double[][] {run[0], head} : new double[][] {run[0], run[1], head};
            cables.append(BoltShapes.band(lit, _ -> cell * 0.07), false);
            AuraShapes.add(heads, AuraShapes.block(head[0], head[1], cell * 0.16, cell * 0.16, Math.PI / 4));
        }
        double shows = AuraShapes.ends(t);
        AuraShapes.fill(g2, CABLE, shows, cables);
        AuraShapes.fill(g2, CURRENT, shows, heads);
    }

    /** Lamps lit again all over the board as the current comes by them, each in a lamp's colour, and glowing down. */
    private static void lampsBack(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double[] lamps = new Path2D.Double[BlackoutBossDraw.HOST_LIGHT + 1];
        for (int k = 0; k < lamps.length; k++) {
            lamps[k] = AuraShapes.path();
        }
        Path2D.Double hearts = AuraShapes.path();
        Path2D.Double[] halos = new Path2D.Double[lamps.length];
        for (int k = 0; k < lamps.length; k++) {
            halos[k] = AuraShapes.path();
        }
        int n = 30;
        for (int i = 1; i < n; i++) {
            double age = t - 0.6 * AuraShapes.passes(AuraShapes.spreadFar(i, n, wave.reach()), wave.reach());
            double lit = Easing.out(Math.clamp(age * 8, 0, 1)) * (1 - Easing.inOut(0.75, 1, t));
            if (lit > 0.02) {
                double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach());
                double size = cell * (0.42 + 0.2 * Noise.of(i + 5)) * lit * (1 + 0.3 * Math.max(0, 1 - age * 5));
                AuraShapes.addDisc(halos[i % lamps.length], at[0], at[1], size * 2);
                AuraShapes.addDisc(lamps[i % lamps.length], at[0], at[1], size);
                AuraShapes.addDisc(hearts, at[0] - size * 0.15, at[1] - size * 0.2, size * 0.45);
            }
        }
        for (int k = 0; k < lamps.length; k++) {
            AuraShapes.fill(g2, BossLooks.lamp(k), 0.3, halos[k]);
            AuraShapes.fill(g2, BossLooks.lamp(k), 0.95, lamps[k]);
        }
        AuraShapes.fill(g2, Color.WHITE, 0.95, hearts);
    }
}
