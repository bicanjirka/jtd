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

/**
 * The Citadel's light: the merlons of another wall standing round it, a row more each phase, thrown out of line by its
 * last. Its waves keep a fortress's square plan: blocks slide in and lock, are pushed out as a rampart, and as it falls
 * stand up over the whole board and topple.
 */
final class CitadelAura implements BossAura {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.CITADEL);
    private static final Color STONE = BeingPainter.mix(LOOK.material().lit(), LOOK.lastLight(), 0.45);
    private static final Color SIDE = BeingPainter.mix(LOOK.material().dark(), LOOK.light(), 0.4);

    @Override
    public void lying(Graphics2D g2, double r, boolean last, double stage) {
        Glows.paint(g2, 0, 0, r, LOOK.light(last), 0.65);
        SolidPieces wall = new SolidPieces();
        int rows = last ? 3 : 1 + (int) Math.round(1.4 * stage);
        for (int row = 0; row < rows; row++) {
            int side = 4 + row;
            double out = r * (0.52 + 0.17 * row);
            for (int i = 0; i < side * 4; i++) {
                double[] at = onSquare(i, side, out);
                double off = last ? Noise.of(i + row * 20) - 0.5 : 0;
                wall.add(r * 0.035, AuraShapes.block(at[0] + off * r * 0.04, at[1] + off * r * 0.03, r * 0.062, r * 0.04, at[2] + off * 0.7));
            }
        }
        wall.paint(g2, STONE, SIDE, 0.75);
    }

    /** Where the {@code i}th block stands of a square wall with {@code side} to a side, {@code out} from its middle; and its turn. */
    private static double[] onSquare(int i, int side, double out) {
        double along = ((i % side) + 0.5) / side * 2 - 1;
        double turn = i / side * Math.PI / 2;
        double x = along * out;
        double y = -out;
        // Its corners cut, as a bastion's are.
        double cut = Math.max(0, Math.abs(along) - 0.6) * out * 0.8;
        return new double[] {x * Math.cos(turn) - (y + cut) * Math.sin(turn), x * Math.sin(turn) + (y + cut) * Math.cos(turn),
            turn + (cut > 0 ? Math.signum(along) * 0.67 : 0)};
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        SolidPieces blocks = new SolidPieces();
        switch (wave.moment()) {
            case ENTERS -> {
                rampart(blocks, wave, 2, wave.reach() * (0.25 + 0.6 * Easing.out(t)), cell * 0.26 * (1 - 0.6 * t), 0);
                blocks.paint(g2, STONE, SIDE, AuraShapes.ends(t));
            }
            case GATHERS -> {
                double in = Easing.inOut(t);
                Glows.paint(g2, wave.x(), wave.y(), cell * 2, LOOK.lastLight(), 0.7 * t * t);
                rampart(blocks, wave, 4, wave.reach() * (1 - in) + cell * 1.35 * in, cell * 0.3, 0);
                rampart(blocks, wave, 5, wave.reach() * 1.3 * (1 - in) + cell * 1.9 * in, cell * 0.3, 0);
                blocks.paint(g2, STONE, SIDE, Math.min(1, t * 3));
            }
            case BURSTS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 3, LOOK.lastLight(), 0.9 * Math.max(0, 1 - t * 2));
                double out = Easing.out(t);
                rampart(blocks, wave, 6, cell + (wave.reach() - cell) * out, cell * (0.35 + 0.4 * out), 1.5 * t * t);
                rampart(blocks, wave, 6, cell + (wave.reach() * 0.72 - cell) * out, cell * (0.3 + 0.2 * out), 2.5 * t * t);
                blocks.paint(g2, STONE, SIDE, Math.min(1, t * 10) * AuraShapes.ends(t));
            }
            case SHIELD_BREAKS -> {
                Glows.paint(g2, wave.x(), wave.y(), cell * 1.9, LOOK.lastLight(), 0.9 * (1 - t) * (1 - t));
                for (int i = 0; i < 11; i++) {
                    double[] at = AuraShapes.round(wave.x(), wave.y(), (i + 0.5 * Noise.of(i)) * EnemyEffects.TAU / 11, cell * 0.5 + AuraShapes.thrown(wave.reach() - cell * 0.5, i, t));
                    double size = cell * (0.24 + 0.16 * Noise.of(i + 9)) * (1 - 0.6 * t * t);
                    blocks.add(size * 0.7, AuraShapes.block(at[0], at[1], size, size * 0.65, i * 2 + t * 4));
                }
                blocks.paint(g2, STONE, SIDE, AuraShapes.ends(t));
            }
            case FALLS -> topple(g2, wave, cell, t);
        }
    }

    /** One square wall of blocks {@code size} big, {@code side} to a side and {@code out} from the middle, each {@code turned} out of line. */
    private static void rampart(SolidPieces into, BossWaveDraw wave, int side, double out, double size, double turned) {
        for (int i = 0; i < side * 4; i++) {
            double[] at = onSquare(i, side, out);
            into.add(size * 0.6, AuraShapes.block(wave.x() + at[0], wave.y() + at[1], size, size * 0.62, at[2] + turned * (Noise.of(i + 13) - 0.5)));
        }
    }

    /** Wall after wall standing up over the board, the nearest first, and toppling outward. */
    private static void topple(Graphics2D g2, BossWaveDraw wave, int cell, double t) {
        Glows.paint(g2, wave.x(), wave.y(), cell * 4, LOOK.lastLight(), 0.9 * Math.max(0, 1 - t * 1.6));
        SolidPieces standing = new SolidPieces();
        SolidPieces lying = new SolidPieces();
        for (int wall = 0; wall < 5; wall++) {
            double out = wave.reach() * (0.16 + 0.17 * wall);
            double age = t - 0.11 * wall;
            if (age <= 0) {
                continue;
            }
            int side = 3 + wall * 2;
            double up = Easing.out(Math.min(1, age * 9));
            for (int i = 0; i < side * 4; i++) {
                double[] at = onSquare(i, side, out);
                double falls = Easing.inOut(0.1, 0.3, age - 0.08 * Noise.of(i + wall * 31));
                double left = 1 - Easing.inOut(0.36, 0.5, age);
                double size = cell * 0.36 * up * left;
                if (size <= 0) {
                    continue;
                }
                double angle = Math.atan2(at[1], at[0]);
                double x = wave.x() + at[0] + Math.cos(angle) * falls * cell * 0.7;
                double y = wave.y() + at[1] + Math.sin(angle) * falls * cell * 0.7;
                (falls < 0.5 ? standing : lying).add(size * (1.5 - 1.2 * falls), AuraShapes.block(x, y, size * (1 + 0.5 * falls), size * 0.65,
                        at[2] + falls * (Noise.of(i + wall) - 0.5) * 1.8));
            }
        }
        lying.paint(g2, STONE, SIDE, 0.95);
        standing.paint(g2, STONE, SIDE, 1);
    }
}
