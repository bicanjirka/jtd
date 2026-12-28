package td.ui.place;

import td.ui.paint.Easing;
import td.ui.paint.HeightField;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.List;
import java.util.function.DoubleBinaryOperator;

/**
 * Ground that rises and falls in broad, soft-edged steps, each of one flat tone and the lowest with a dark foot on the side
 * away from the light: earth, or moss. It is measured in cells.
 */
final class Rises {

    /** In cells: how finely it is cut, and over how much room a rise comes to its full height. */
    private static final double FINE = 0.16;
    private static final double ROOM = 0.7;
    /** How high its steps begin, of a height from 0 to 1. */
    private static final double LOWEST = 0.45;
    private static final double STEP = 0.17;
    private static final int SOFTENED = 8;
    private static final double FOOT_ASIDE = 0.04;
    private static final double FOOT_DOWN = 0.07;

    private final double x;
    private final double y;
    private final double wide;
    private final double tall;

    /** Over the block {@code wide} by {@code tall} from {@code x, y} on. */
    Rises(double x, double y, double wide, double tall) {
        this.x = x;
        this.y = y;
        this.wide = wide;
        this.tall = tall;
    }

    /**
     * Lays on {@code relief} what is {@code high}, from 0 to 1, wherever there is {@code room} for it, in cells and none
     * from 0 down: a step for each of {@code tones}, the lowest first, over its {@code foot}.
     */
    void lay(LaidPieces relief, DoubleBinaryOperator high, DoubleBinaryOperator room, Color foot, List<Color> tones) {
        HeightField field = new HeightField(this.x, this.y, FINE, (int) (this.wide / FINE), (int) (this.tall / FINE));
        for (int row = 1; row < field.down() - 1; row++) {
            for (int at = 1; at < field.across() - 1; at++) {
                double px = this.x + at * FINE;
                double py = this.y + row * FINE;
                field.set(at, row, (float) (high.applyAsDouble(px, py) * Easing.inOut(room.applyAsDouble(px, py) / ROOM)));
            }
        }
        soften(field);
        for (int i = 0; i < tones.size(); i++) {
            Shape step = field.above(LOWEST + i * STEP);
            if (i == 0) {
                relief.lay(AffineTransform.getTranslateInstance(FOOT_ASIDE, FOOT_DOWN).createTransformedShape(step), foot);
            }
            relief.lay(step, tones.get(i));
        }
    }

    /** Evens out the creases a height has half way between two roads. */
    private static void soften(HeightField field) {
        for (int pass = 0; pass < SOFTENED; pass++) {
            float[] above = new float[field.across()];
            for (int row = 1; row < field.down() - 1; row++) {
                float before = 0;
                for (int at = 1; at < field.across() - 1; at++) {
                    float own = field.height(at, row);
                    field.set(at, row, (2 * own + before + field.height(at + 1, row) + above[at] + field.height(at, row + 1)) / 6);
                    before = own;
                    above[at] = own;
                }
            }
        }
    }

    /** From 0 to 1, softly from one uneven point to the next: heights about {@code across} by {@code down} cells large. */
    static DoubleBinaryOperator uneven(double across, double down, int seed) {
        return (x, y) -> between(x / across, y / down, seed);
    }

    private static double between(double u, double v, int seed) {
        int i = (int) Math.floor(u);
        int j = (int) Math.floor(v);
        double s = Easing.inOut(u - i);
        double t = Easing.inOut(v - j);
        double above = point(i, j, seed) * (1 - s) + point(i + 1, j, seed) * s;
        double below = point(i, j + 1, seed) * (1 - s) + point(i + 1, j + 1, seed) * s;
        return above * (1 - t) + below * t;
    }

    private static double point(int i, int j, int seed) {
        return Noise.of(seed + i * 31, j + 7);
    }
}
