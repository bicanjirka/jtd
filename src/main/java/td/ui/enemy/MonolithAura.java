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
 * The Monolith's light: a ring of standing stones round it, more each phase, light of its last phase showing between
 * them. They slide in and stand up as it turns, and tears open in the board's ground as it bursts; its own tear is its
 * fall.
 */
final class MonolithAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MONOLITH);
    private static final Color STONE = LOOK.material().lit();
    private static final Color SIDE = LOOK.material().dark();

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, LOOK.light(last), 0.6);
        SolidPieces stones = new SolidPieces();
        int n = 5 + (int) Math.round(4 * stage);
        for (int i = 0; i < n; i++) {
            double angle = i * EnemyEffects.TAU / n + 0.2;
            double[] at = AuraShapes.round(0, 0, angle, r * 0.72);
            stones.add(r * 0.1, AuraShapes.block(at[0], at[1], r * 0.055, r * 0.1, angle));
        }
        stones.paint(g2, STONE, SIDE, 0.85);
        if (last) {
            Path2D.Double light = AuraShapes.path();
            for (int i = 0; i < n; i++) {
                double angle = (i + 0.5) * EnemyEffects.TAU / n + 0.2;
                AuraShapes.addKite(light, 0, 0, angle, r * 0.5, r * 0.95, r * 0.08, 0.4);
            }
            AuraShapes.fill(g2, LOOK.lastLight(), 0.75, light);
        }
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
                SolidPieces stones = new SolidPieces();
                for (int i = 0; i < 9; i++) {
                    double in = Easing.inOut(Math.clamp(t * 1.2 - 0.2 * Noise.of(i), 0, 1));
                    double angle = i * EnemyEffects.TAU / 9 + 0.2;
                    double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (1 - in) + cell * 1.4 * in);
                    // Lying flat as they come, standing up as they arrive.
                    double stands = Easing.inOut(0.6, 1, t);
                    stones.add(cell * 0.6 * stands, AuraShapes.block(at[0], at[1] - cell * 0.3 * stands, cell * (0.3 - 0.12 * stands), cell * 0.22, angle + (1 - in) * 1.5));
                }
                stones.paint(g2, STONE, SIDE, Math.min(1, t * 3));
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
