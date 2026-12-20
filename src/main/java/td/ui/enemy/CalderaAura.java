package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BoltShapes;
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
 * The Caldera's light: the ground's crust in plates over lava, the gaps between them wider each phase until they are
 * floes. Lava runs to it in cracks as it turns, and runs out over the board and cools as it falls; its own eruption is
 * the burst.
 */
final class CalderaAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.CALDERA);
    private static final Color CRUST = new Color(0x4A2A28);
    private static final Color CRUST_SIDE = new Color(0x24100F);
    private static final Color HOT = new Color(0xFFD27A);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r, LOOK.light(last), 0.75);
        Path2D.Double lava = AuraShapes.path();
        AuraShapes.addPool(lava, 0, 0, r * 0.78, 3);
        AuraShapes.fill(g2, LOOK.light(last), 0.5, lava);
        SolidPieces crust = new SolidPieces();
        double gap = 0.07 + 0.16 * stage;
        for (int ring = 0; ring < 2; ring++) {
            int n = ring == 0 ? 7 : 11;
            double far = r * (ring == 0 ? 0.42 : 0.68);
            for (int i = 0; i < n; i++) {
                double half = Math.PI / n * (1 - gap * 1.6);
                double middle = (i + 0.3 * Noise.of(i + ring * 9)) * EnemyEffects.TAU / n;
                double thick = r * 0.12 * (1 - gap);
                double[][] plate = AuraShapes.arc(0, 0, far - thick, far + thick * (0.8 + 0.5 * Noise.of(i + 4)), middle - half, middle + half);
                crust.add(r * 0.025, plate);
            }
        }
        crust.paint(g2, CRUST, CRUST_SIDE, 0.8);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> slabs(g2, wave, 7, cell * 0.3, t);
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * (1.4 + t), LOOK.lastLight(), 0.8 * t * t);
                cracks(g2, wave, cell, 9, wave.reach() * (1 - Easing.inOut(t)), wave.reach() * 1.1, 0.1 + 0.16 * t, t);
            }
            case BURSTS -> {
                // Its eruption tells it.
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, HOT, 0.9 * (1 - t) * (1 - t));
                slabs(g2, wave, 9, cell * 0.42, t);
            }
            case FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.4, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
                double cooled = Easing.inOut(0.3, 0.95, t);
                cracks(g2, wave, cell, 10, cell * 0.4 + wave.reach() * 0.8 * Easing.inOut(0.62, 1, t), wave.reach() * Easing.out(t * 1.5), 0.42 * (1 - 0.7 * cooled), 1 - cooled);
            }
        }
    }

    /** Lava in cracks from {@code from} to {@code to} out, {@code half} a cell wide to a side, {@code heat} 0 to 1. */
    private static void cracks(Graphics2D g2, BossWaveDraw wave, int cell, int n, double from, double to, double half, double heat) {
        Path2D.Double edge = AuraShapes.path();
        Path2D.Double core = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.5 * Noise.of(i + 40)) * EnemyEffects.TAU / n;
            double length = (to - from) * (0.72 + 0.28 * Noise.of(i + 41));
            if (length <= cell * 0.2) {
                continue;
            }
            double[][] joints = AuraShapes.jagged(AuraShapes.round(wave.x(), wave.y(), angle, from), angle, length, i + 3, 5, 0.06);
            double wide = half * cell;
            edge.append(BoltShapes.band(joints, t -> wide * (1.2 - 0.6 * t)), false);
            core.append(BoltShapes.band(joints, t -> wide * 0.45 * (1 - 0.55 * t)), false);
            double[] end = joints[joints.length - 1];
            double pool = wide * (1.1 + 0.6 * Noise.of(i * 5));
            AuraShapes.addPool(edge, end[0], end[1], pool, i);
            AuraShapes.addPool(core, end[0], end[1], pool * 0.5, i + 3);
        }
        Color hot = BeingPainter.mix(LOOK.light(), HOT, heat);
        AuraShapes.fill(g2, BeingPainter.mix(CRUST_SIDE, LOOK.light(), heat), 0.9, edge);
        AuraShapes.fill(g2, hot, 0.95 * heat, core);
    }

    /** Slabs of crust thrown off, hot underneath. */
    private static void slabs(Graphics2D g2, BossWaveDraw wave, int n, double size, double t) {
        SolidPieces slabs = new SolidPieces();
        for (int i = 0; i < n; i++) {
            double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i + 3)) * EnemyEffects.TAU / n, size + AuraShapes.thrown(wave.reach() - size, i, t));
            double own = size * (0.7 + 0.6 * Noise.of(i + 2)) * (1 - 0.6 * t * t);
            slabs.add(own * 0.4, AuraShapes.stone(at[0], at[1], own, i + t * 2, i));
        }
        slabs.paint(g2, CRUST, LOOK.lastLight(), AuraShapes.ends(t));
    }
}
