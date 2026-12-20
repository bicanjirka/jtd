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
 * The Warden's light: her comb under her in amber and brown, the colours of her body, a ring of cells more each phase
 * and full of honey in her last. Her drones fly in as she turns, her comb spreads over the board cell by cell as she
 * bursts, and as she falls the comb over the whole board fills and melts away.
 */
final class WardenAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.WARDEN);
    private static final Color AMBER = LOOK.material().lit();
    private static final Color WAX = BeingPainter.mix(LOOK.material().dark(), LOOK.dark(), 0.3);
    private static final Color HONEY = BeingPainter.mix(AMBER, LOOK.lastLight(), 0.4);
    private static final double SQRT3 = Math.sqrt(3);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.9, AMBER, 0.45);
        Path2D.Double walls = AuraShapes.path();
        Path2D.Double honey = AuraShapes.path();
        double side = r * 0.13;
        int rings = last ? 4 : 2 + (int) Math.round(1.5 * stage);
        for (int q = -rings; q <= rings; q++) {
            for (int s = -rings; s <= rings; s++) {
                int ring = Math.max(Math.abs(q), Math.max(Math.abs(s), Math.abs(q + s)));
                if (ring < 2 || ring > rings) {
                    continue;
                }
                double x = side * SQRT3 * (q + s / 2.0);
                double y = side * 1.5 * s;
                AuraShapes.add(walls, AuraShapes.hexagon(x, y, side * 0.95, Math.PI / 6));
                if (last || (q * 7 + s * 3) % 3 == 0) {
                    AuraShapes.add(honey, AuraShapes.hexagon(x, y, side * 0.68, Math.PI / 6));
                }
            }
        }
        AuraShapes.fill(g2, WAX, 0.7, walls);
        AuraShapes.fill(g2, last ? HONEY : AMBER, 0.75, honey);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> comb(g2, wave, cell, 0.55, wave.reach(), t, 0.5);
            case GATHERS -> drones(g2, wave, cell, t);
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, AMBER, 0.9 * Math.max(0, 1 - t * 2));
                comb(g2, wave, cell, 0.8, wave.reach(), t, 0.3);
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, HONEY, 0.9 * (1 - t) * (1 - t));
                SolidPieces flakes = new SolidPieces();
                for (int i = 0; i < 9; i++) {
                    double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 9, cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t));
                    double size = cell * (0.26 + 0.12 * Noise.of(i + 3)) * (1 - 0.6 * t * t);
                    flakes.add(size * 0.35, AuraShapes.hexagon(at[0], at[1], size, i + 4 * t));
                }
                flakes.paint(g2, AMBER, WAX, AuraShapes.ends(t));
            }
            case FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, HONEY, 0.9 * (1 - t) * (1 - t));
                comb(g2, wave, cell, 1.0, wave.reach(), t, 0.5);
            }
        }
    }

    /**
     * Comb built cell by cell out to {@code reach} as the front comes by, each cell {@code size} of a cell across: hollow
     * wax walls, honey in some of them. It fades as one after {@code stays} of the moment.
     */
    private static void comb(Graphics2D g2, BossWaveDraw wave, int cell, double size, double reach, double t, double stays) {
        Path2D.Double walls = AuraShapes.path();
        walls.setWindingRule(Path2D.WIND_EVEN_ODD);
        Path2D.Double honey = AuraShapes.path();
        double side = cell * size;
        int rings = (int) Math.ceil(reach / (side * 1.5));
        for (int q = -rings; q <= rings; q++) {
            for (int s = -rings; s <= rings; s++) {
                double x = side * SQRT3 * (q + s / 2.0);
                double y = side * 1.5 * s;
                double far = Math.hypot(x, y);
                double kept = Noise.of(Math.floorMod(q * 31 + s * 17, 997) + 900);
                // Only some cells of the comb, so that it stays open and what walks under it is seen.
                if (far > reach || far < cell * 0.8 || kept > 0.55 - 0.25 * far / reach) {
                    continue;
                }
                double up = Easing.out(Math.clamp((t - 0.65 * AuraShapes.passes(far, reach)) * 8, 0, 1));
                if (up <= 0.02) {
                    continue;
                }
                double cx = wave.x() + x;
                double cy = wave.y() + y;
                AuraShapes.add(walls, AuraShapes.hexagon(cx, cy, side * 0.92 * up, Math.PI / 6));
                AuraShapes.add(walls, AuraShapes.hexagon(cx, cy, side * 0.7 * up, Math.PI / 6));
                if (kept < 0.25) {
                    AuraShapes.add(honey, AuraShapes.hexagon(cx, cy, side * 0.6 * up, Math.PI / 6));
                }
            }
        }
        double shows = 1 - Easing.inOut(stays, Math.min(1, stays + 0.4), t);
        AuraShapes.fill(g2, WAX, 0.9 * shows, walls);
        AuraShapes.fill(g2, HONEY, 0.9 * shows, honey);
    }

    /** Her drones flying in to her from all sides, weaving as they come. */
    private static void drones(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 1.8, AMBER, 0.8 * t * t);
        Path2D.Double bodies = AuraShapes.path();
        Path2D.Double wings = AuraShapes.path();
        for (int i = 0; i < 16; i++) {
            double run = EnemyEffects.frac(t * 1.3 + Noise.of(i + 7));
            double angle = i * EnemyEffects.TAU / 16 + 0.5 * Math.sin(run * 9 + i);
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, wave.reach() * (1 - run) + cell * 0.8);
            double size = cell * 0.2 * Math.min(1, t * 4) * Math.min(1, (1 - run) * 6);
            double towards = angle + Math.PI;
            AuraShapes.addKite(bodies, at[0], at[1], towards, -size, size, size * 0.8, 0.5);
            double flap = 0.6 + 0.4 * Math.sin(t * 80 + i);
            AuraShapes.addLeaf(wings, at[0], at[1], towards + 2.1, size * 1.2 * flap, size * 0.4, 0);
            AuraShapes.addLeaf(wings, at[0], at[1], towards - 2.1, size * 1.2 * flap, size * 0.4, 0);
        }
        AuraShapes.fill(g2, BeingPainter.mix(AMBER, Color.WHITE, 0.6), 0.75, wings);
        AuraShapes.fill(g2, AMBER, 1, bodies);
    }
}
