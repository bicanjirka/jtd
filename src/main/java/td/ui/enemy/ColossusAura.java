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
 * The Iron Colossus's light: the grate of its furnace on the ground under it, riveted iron with the fire showing between
 * the bars, wider each phase and white in its last. It steps on in the print of its iron foot. Sparks are drawn in as it
 * turns, and it bursts in sparks and iron plates.
 */
final class ColossusAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.COLOSSUS);
    private static final Color IRON = LOOK.material().lit();
    private static final Color IRON_SIDE = LOOK.material().dark();
    private static final Color FIRE = LOOK.light();
    private static final Color WHITE_HOT = LOOK.lastLight();

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r * 0.95, LOOK.light(last), 0.7);
        grate(g2, 0, 0, r * (last ? 0.72 : 0.62), last ? 1 : stage, 0.9, last);
    }

    /**
     * The grate {@code r} wide round ({@code x, y}): fire, and the bars over it with their rivets, apart by {@code open};
     * a {@code white} one burns white through bars glowing red.
     */
    private static void grate(Graphics2D g2, double x, double y, double r, double open, double alpha, boolean white) {
        // The fire under the bars is light, not a plate.
        Glows.paint(g2, x, y, r * 1.15, white ? WHITE_HOT : FIRE, alpha * (white ? 0.85 : 0.65));
        SolidPieces bars = new SolidPieces();
        Path2D.Double rivets = AuraShapes.path();
        int n = 6;
        double pitch = 2 * r / n;
        for (int i = 0; i < n; i++) {
            double across = -r + pitch * (i + 0.5);
            double half = Math.sqrt(Math.max(0, r * r - across * across)) * 0.92;
            bars.add(r * 0.05, AuraShapes.block(x, y + across, half, pitch * (0.36 - 0.14 * open), 0));
            for (int k = -1; k <= 1; k += 2) {
                AuraShapes.addDisc(rivets, x + k * half * 0.82, y + across, pitch * 0.12);
            }
        }
        // Until they glow, the bars and their rivets are darker than its iron and its door, or the body is lost on them.
        bars.paint(g2, BeingPainter.mix(IRON, white ? FIRE : IRON_SIDE, white ? 0.6 : 0.85), IRON_SIDE, alpha);
        AuraShapes.fill(g2, white ? WHITE_HOT : BeingPainter.mix(FIRE, IRON_SIDE, 0.5), alpha, rivets);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> {
                // The print of its iron foot, glowing where it pressed and cooling, and sparks struck off it.
                double pressed = Easing.out(Math.min(1, t * 6));
                SolidPieces sole = new SolidPieces();
                double[] at = AuraShapes.round(wave.x(), wave.y(), Math.PI * 0.8, cell * 0.5);
                sole.add(cell * 0.06, AuraShapes.block(at[0], at[1], cell * 0.62 * pressed, cell * 0.36 * pressed, -0.5));
                sole.paint(g2, IRON_SIDE, IRON_SIDE, 0.95 * AuraShapes.ends(t));
                Path2D.Double glow = AuraShapes.path();
                AuraShapes.add(glow, AuraShapes.block(at[0], at[1], cell * 0.46 * pressed, cell * 0.22 * pressed, -0.5));
                AuraShapes.fill(g2, BeingPainter.mix(FIRE, IRON_SIDE, Easing.inOut(0.1, 0.7, t)), AuraShapes.ends(t), glow);
                sparks(g2, wave, cell, 8, t, false);
            }
            case GATHERS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * (1.2 + t), FIRE, 0.85 * t * t);
                sparks(g2, wave, cell, 24, t, true);
            }
            case BURSTS, FALLS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3.5, WHITE_HOT, 0.95 * Math.max(0, 1 - t * 1.8));
                sparks(g2, wave, cell, 30, t, false);
                plates(g2, wave, cell, 9, 0.7, t);
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, FIRE, 0.9 * (1 - t) * (1 - t));
                plates(g2, wave, cell, 8, 0.4, t);
            }
        }
    }

    /** Plates of iron flying off it, each with its rivets. */
    private static void plates(Graphics2D g2, BossWaveDraw wave, int cell, int n, double size, double t) {
        SolidPieces plates = new SolidPieces();
        Path2D.Double rivets = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / n;
            double[] at = AuraShapes.round(wave.x(), wave.y(), angle, cell * 0.6 + AuraShapes.thrown(wave.reach() - cell * 0.6, i, t));
            double own = cell * size * (0.75 + 0.5 * Noise.of(i + 3)) * (1 - 0.6 * t * t);
            double turn = angle + 3 * t * (Noise.of(i + 4) - 0.5);
            plates.add(own * 0.3, AuraShapes.block(at[0], at[1], own, own * 0.6, turn));
            for (int k = -1; k <= 1; k += 2) {
                double[] rivet = AuraShapes.round(at[0], at[1], turn, own * 0.7 * k);
                AuraShapes.addDisc(rivets, rivet[0], rivet[1], own * 0.12);
            }
        }
        plates.paint(g2, IRON, IRON_SIDE, AuraShapes.ends(t));
        AuraShapes.fill(g2, BeingPainter.mix(IRON, WHITE_HOT, 0.5), AuraShapes.ends(t), rivets);
    }

    /** Sparks: streaks drawn in to it, or thrown out of it. */
    private static void sparks(Graphics2D g2, BossWaveDraw wave, int cell, int n, double t, boolean in) {
        Path2D.Double streaks = AuraShapes.path();
        for (int i = 0; i < n; i++) {
            double angle = (i + 0.6 * Noise.of(i + 20)) * EnemyEffects.TAU / n;
            double run = in ? EnemyEffects.frac(t * 1.7 + Noise.of(i + 21)) : Easing.out(t);
            double far = in ? wave.reach() * (1 - run) + cell : cell * 0.5 + wave.reach() * run * (0.5 + 0.5 * Noise.of(i + 22));
            double length = cell * (in ? 0.6 + 0.8 * run : 1.2 * (1 - t) + 0.2);
            AuraShapes.addKite(streaks, wave.x(), wave.y(), angle, far, far + length, cell * 0.09, in ? 0.15 : 0.85);
        }
        AuraShapes.fill(g2, WHITE_HOT, in ? Math.min(1, t * 3) : 1 - t * t, streaks);
    }
}
