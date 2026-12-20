package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Grandmaster's light: a patch of chessboard under it, more of the board each phase. Its own
 * board over the whole ground is its turn and its fall.
 */
final class GrandmasterAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.GRANDMASTER);
    private static final Color IVORY = new Color(0xFFE6F8);
    private static final Color PLUM = BeingPainter.mix(LOOK.light(), LOOK.dark(), 0.45);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r, LOOK.light(last), 0.5);
        // A patch of chessboard under it, whole squares of both tones, more of the board each phase.
        Path2D.Double pale = AuraShapes.path();
        Path2D.Double dark = AuraShapes.path();
        double side = r * 0.22;
        double reach = r * (0.5 + 0.4 * stage);
        for (int row = -5; row <= 5; row++) {
            for (int column = -5; column <= 5; column++) {
                if (Math.hypot(row, column) * side < reach) {
                    AuraShapes.add((row + column) % 2 == 0 ? pale : dark, AuraShapes.block(column * side, row * side, side * 0.5, side * 0.5, 0));
                }
            }
        }
        AuraShapes.fill(g2, last ? BeingPainter.mix(PLUM, LOOK.lastLight(), 0.35) : PLUM, 0.6, dark);
        AuraShapes.fill(g2, IVORY, 0.5, pale);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        switch (wave.moment()) {
            case ENTERS -> squares(g2, wave, cell, t);
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, IVORY, 0.9 * (1 - t) * (1 - t));
                pawns(g2, wave, cell, t);
            }
            case GATHERS, BURSTS, FALLS -> {
                // Its board tells them.
            }
        }
    }

    /** The few squares under it turned over one after another, as a piece set down. */
    private static void squares(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double pale = AuraShapes.path();
        Path2D.Double dark = AuraShapes.path();
        double side = cell * 0.62;
        for (int row = -5; row <= 5; row++) {
            for (int column = -5; column <= 5; column++) {
                double out = Math.hypot(row, column) * side;
                double turned = (t - 0.5 * out / (cell * 1.4)) / 0.5;
                if (out < cell * 1.4 && turned > 0 && turned < 1) {
                    double wide = side * 0.48 * Math.sin(Math.PI * turned);
                    AuraShapes.add((row + column) % 2 == 0 ? pale : dark, AuraShapes.block(wave.x() + column * side, wave.y() + row * side, wide, side * 0.48, 0));
                }
            }
        }
        AuraShapes.fill(g2, PLUM, 0.75, dark);
        AuraShapes.fill(g2, IVORY, 0.8, pale);
    }

    /** Pawns thrown off the board, head over foot. */
    private static void pawns(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Path2D.Double pale = AuraShapes.path();
        Path2D.Double dark = AuraShapes.path();
        for (int i = 0; i < 9; i++) {
            double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 9, cell * 0.6 + AuraShapes.thrown(wave.reach() - cell * 0.6, i, t));
            double size = cell * 0.44 * (1 - 0.6 * t * t);
            double turn = i * 2.3 + 5 * t;
            Path2D.Double into = i % 2 == 0 ? pale : dark;
            double[] foot = AuraShapes.round(at[0], at[1], turn + Math.PI, size * 0.6);
            double[] neck = AuraShapes.round(at[0], at[1], turn, size * 0.25);
            double[] head = AuraShapes.round(at[0], at[1], turn, size * 0.5);
            double nx = -Math.sin(turn) * size;
            double ny = Math.cos(turn) * size;
            AuraShapes.add(into, new double[] {foot[0] + nx * 0.5, foot[1] + ny * 0.5}, new double[] {neck[0] + nx * 0.16, neck[1] + ny * 0.16},
                    new double[] {neck[0] - nx * 0.16, neck[1] - ny * 0.16}, new double[] {foot[0] - nx * 0.5, foot[1] - ny * 0.5});
            AuraShapes.addDisc(into, head[0], head[1], size * 0.34);
        }
        AuraShapes.fill(g2, PLUM, AuraShapes.ends(t), dark);
        AuraShapes.fill(g2, IVORY, AuraShapes.ends(t), pale);
    }
}
