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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * The Monolith's light: a ring of slabs torn out of the ground that float round it, more each phase, light of its last
 * phase showing between them. It tears more out and draws them in as it turns, and tears open in the board's ground as it bursts;
 * its own tear is its fall.
 */
final class MonolithAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MONOLITH);
    private static final Color STONE = LOOK.material().lit();
    private static final Color SIDE = LOOK.material().dark();
    private static final Color SHADOW = new Color(0x05030A);
    /** Where the ring's first slab is, and how far out they float, in shares of the light. */
    private static final double FIRST = 0.2;
    private static final double OUT = 0.72;
    /** How many chunks it tears out of the ground as it gathers itself. */
    private static final int GATHERED = 14;

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, LOOK.light(last), 0.6);
        if (last) {
            int n = slabs(stage);
            Path2D.Double light = AuraShapes.path();
            for (int i = 0; i < n; i++) {
                double angle = (i + 0.5) * EnemyEffects.TAU / n + FIRST;
                AuraShapes.addKite(light, 0, 0, angle, r * 0.5, r * 0.95, r * 0.08, 0.4);
            }
            AuraShapes.fill(g2, LOOK.lastLight(), 0.75, light);
        }
    }

    private static int slabs(double stage) {
        return 5 + (int) Math.round(4 * stage);
    }

    /**
     * The slabs, each in a time of its own: it rises and sinks over its shadow, falls behind the boss and catches up, and
     * rocks as it goes.
     */
    @Override
    public void stirring(Graphics2D g2, BossLightDraw light, double shows) {
        double r = light.radius();
        int n = slabs(light.stage());
        Path2D.Double shadows = AuraShapes.path();
        SolidPieces stones = new SolidPieces();
        for (int i = 0; i < n; i++) {
            double own = 0.8 + 0.45 * Noise.of(i + 11);
            double at = i * 2.4;
            double angle = i * EnemyEffects.TAU / n + FIRST + 0.1 * Math.sin(light.seconds() * 0.45 * own + at);
            double[] ground = AuraShapes.round(light.x(), light.y(), angle, r * (OUT + 0.05 * Math.sin(light.seconds() * 0.6 * own + at * 1.3)));
            double lift = r * (0.13 + 0.045 * Math.sin(light.seconds() * 1.35 * own + at));
            double turn = angle + 0.22 * Math.sin(light.seconds() * 0.7 * own + at * 0.7);
            double wide = r * 0.12 - 0.2 * lift;
            shadows.append(new Ellipse2D.Double(ground[0] - wide, ground[1] + r * 0.06 - wide * 0.45, wide * 2, wide * 0.9), false);
            stones.add(r * 0.06, AuraShapes.stone(ground[0], ground[1] - lift, r * 0.1, turn, i));
        }
        AuraShapes.fill(g2, SHADOW, 0.45 * shows, shadows);
        stones.paint(g2, STONE, SIDE, 0.9 * shows);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                SolidPieces stones = new SolidPieces();
                for (int i = 0; i < 6; i++) {
                    double angle = i * EnemyEffects.TAU / 6 + 0.5;
                    double up = Math.sin(Math.PI * Math.min(1, 0.1 + t));
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (0.35 + 0.4 * Easing.out(t)));
                    stones.add(cell * 0.5 * up, AuraShapes.block(at[0], at[1] - cell * 0.2 * up, cell * 0.16 * up, cell * 0.22, angle));
                }
                stones.paint(g2, STONE, SIDE, 0.95);
            }
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, LOOK.light(wave.last()), 0.8 * t * t);
                Path2D.Double shadows = AuraShapes.path();
                SolidPieces stones = new SolidPieces();
                // Pulled in a step with each note, each in its own time after it.
                for (int i = 0; i < GATHERED; i++) {
                    double in = MonolithBeats.gathered((float) Math.max(0, t - 0.05 * Noise.of(i)));
                    double up = Easing.out(t * 4 - 0.8 * Noise.of(i + 21));
                    double angle = (i + 0.4 * Noise.of(i + 31)) * EnemyEffects.TAU / GATHERED + 0.2 + 0.9 * in;
                    double[] ground = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (0.8 + 0.2 * Noise.of(i)) * (1 - in) + cell * 1.1 * in);
                    double lift = cell * up * (0.25 + 0.75 * in);
                    double size = cell * (0.17 + 0.12 * Noise.of(i + 41)) * up;
                    shadows.append(new Ellipse2D.Double(ground[0] - size, ground[1] - size * 0.45, size * 2, size * 0.9), false);
                    stones.add(size * 0.7, AuraShapes.stone(ground[0], ground[1] - lift, size, i + 2.5 * in, i + 9));
                }
                AuraShapes.fill(g2, SHADOW, 0.45, shadows);
                stones.paint(g2, STONE, SIDE, Math.min(1, t * 6));
            }
            case BURSTS -> tears(g2, wave, cell, t);
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
                SolidPieces shards = new SolidPieces();
                for (int i = 0; i < 10; i++) {
                    double angle = (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 10;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t));
                    double size = cell * (0.2 + 0.14 * Noise.of(i + 7)) * (1 - 0.6 * t * t);
                    double turn = angle + 5 * t;
                    shards.add(size * 0.5, new double[][] {AuraShapes.round(at[0], at[1], turn, size * 1.6), AuraShapes.round(at[0], at[1], turn + 1.9, size * 0.6),
                        AuraShapes.round(at[0], at[1], turn + Math.PI, size), AuraShapes.round(at[0], at[1], turn - 1.9, size * 0.6)});
                }
                shards.paint(g2, STONE, SIDE, AuraShapes.ends(t));
            }
            case FALLS -> {
                // Its own tear tells it.
            }
        }
    }

    /** Tears opening in the ground all over the board as the front comes by, light standing in them, and closing. */
    private static void tears(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.lastLight(), 0.9 * Math.max(0, 1 - t * 2));
        Path2D.Double rims = AuraShapes.path();
        Path2D.Double voids = AuraShapes.path();
        int n = 30;
        for (int i = 1; i < n; i++) {
            double age = t - 0.6 * AuraShapes.passes(AuraShapes.spreadFar(i, n, wave.reach()), wave.reach());
            double open = Math.sin(Math.PI * Math.clamp(age / 0.4, 0, 1));
            if (open > 0.02) {
                double[] at = AuraShapes.spread(wave.x(), wave.y(), i, n, wave.reach());
                double angle = 1.2 + 0.7 * (Noise.of(i + 3) - 0.5);
                double length = cell * (0.8 + 0.7 * Noise.of(i + 4));
                AuraShapes.addKite(rims, at[0], at[1], angle, -length, length, cell * 0.5 * open, 0.5);
                AuraShapes.addKite(voids, at[0], at[1], angle, -length * 0.8, length * 0.8, cell * 0.28 * open, 0.5);
            }
        }
        AuraShapes.fill(g2, LOOK.lastLight(), 0.95, rims);
        AuraShapes.fill(g2, BeingPainter.mix(LOOK.dark(), LOOK.light(), 0.25), 0.95, voids);
    }
}
