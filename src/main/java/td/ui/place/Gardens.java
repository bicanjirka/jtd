package td.ui.place;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.paint.Tones;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The gardens by the doors of the village, each of another kind, in cells round the middle of its near edge: as they are tended, or
 * what has come up in each since nobody weeds it.
 */
final class Gardens {

    private static final Tones LEAF = new Tones(new Color(0x1B2210), new Color(0x2A3419), new Color(0x323E1F));
    private static final Tones WITHERED = new Tones(new Color(0x1F1D13), new Color(0x2C2A1B), new Color(0x343122));
    private static final Tones GOURD = new Tones(new Color(0x301B0C), new Color(0x452810), new Color(0x4C3015));
    private static final Tones GOURD_OLD = new Tones(new Color(0x211813), new Color(0x30241B), new Color(0x382B21));
    private static final Tones POLE = new Tones(new Color(0x21170E), new Color(0x33261A), new Color(0x3C2E20));
    private static final Color SOIL = new Color(0x25180D);
    private static final Color SOIL_GREY = new Color(0x211913);
    private static final Color RIDGE = new Color(0x30200F);

    private Gardens() {
    }

    private static Tones leaf(boolean lives) {
        return lives ? LEAF : WITHERED;
    }

    private static LaidPieces bed(double wide, double tall, boolean lives, int seed) {
        LaidPieces bed = new LaidPieces();
        bed.lay(SoftShapes.plot(0, -tall / 2, wide, tall, seed), lives ? SOIL : SOIL_GREY);
        return bed;
    }

    /** Rows of vegetables: heads, a row of low greens, and one just dug over. Left alone: hogweed over grass, and two heads run to seed. */
    static LaidPieces rows(boolean lives) {
        LaidPieces garden = bed(1.1, 0.86, lives, 31);
        if (!lives) {
            garden.lay(SoftShapes.mass(0.12, -0.34, 0.4, 0.27, 0.22, 33), WITHERED.shade());
            head(garden, -0.36, -0.62, 0.1, WITHERED, 34);
            grass(garden, -0.34, -0.16, 0.22, WITHERED);
            hogweed(garden, 0.02, -0.2, 0.23, 3, WITHERED);
            hogweed(garden, 0.3, -0.1, 0.31, 4, WITHERED);
            grass(garden, 0.14, -0.03, 0.18, WITHERED);
            return garden;
        }
        double[][] heads = {{-0.38, 0.105}, {-0.14, 0.12}, {0.12, 0.1}, {0.37, 0.115}};
        for (int i = 0; i < heads.length; i++) {
            head(garden, heads[i][0], -0.62, heads[i][1], LEAF, 35 + i);
        }
        garden.lay(SoftShapes.band(-0.46, 0.2, -0.36, 0.17, 0), LEAF.shade());
        garden.lay(SoftShapes.band(-0.45, 0.18, -0.385, 0.13, 0), LEAF.body());
        head(garden, 0.36, -0.35, 0.09, LEAF, 39);
        garden.lay(SoftShapes.band(-0.47, 0.46, -0.12, 0.11, 0), RIDGE);
        return garden;
    }

    /** Beans on poles that lean together in pairs, or the poles down and bindweed over them. */
    static LaidPieces beans(boolean lives) {
        LaidPieces garden = bed(1.02, 0.5, lives, 41);
        Tones leaf = leaf(lives);
        if (!lives) {
            StandingPieces.beam(garden, POLE.shade(), 0.035, -0.42, -0.1, 0.12, -0.3);
            StandingPieces.beam(garden, POLE.body(), 0.035, -0.3, -0.34, 0.3, -0.12);
            garden.lay(SoftShapes.mass(0.02, -0.2, 0.36, 0.13, 0.26, 43), leaf.shade());
            garden.lay(SoftShapes.mass(-0.06, -0.24, 0.2, 0.07, 0.26, 44), leaf.body());
            leaningPoles(garden, 0.36, -0.06, POLE);
            nettle(garden, 0.24, -0.02, 0.42, leaf);
            nettle(garden, 0.44, 0.01, 0.32, leaf);
            return garden;
        }
        double[] poles = {-0.375, -0.125, 0.125, 0.375};
        garden.lay(SoftShapes.mass(0.06, -0.03, 0.5, 0.06, 0.08, 45), StandingPieces.CAST);
        StandingPieces.beam(garden, POLE.body(), 0.03, -0.44, -0.44, 0.44, -0.45);
        for (double x : poles) {
            leaningPoles(garden, x, -0.05, POLE);
        }
        garden.lay(vines(poles, -0.03, 0.4, 46), leaf.shade());
        garden.lay(vines(poles, -0.08, 0.32, 46), leaf.body());
        return garden;
    }

    /** What climbs {@code poles} and has grown together above: highest along each, and open between their feet. */
    private static Path2D.Double vines(double[] poles, double foot, double tall, int seed) {
        List<double[]> rim = new ArrayList<>();
        for (int i = 0; i < poles.length; i++) {
            rim.add(new double[] {poles[i] - 0.11, foot - tall * 0.62});
            rim.add(new double[] {poles[i] + 0.04 * (Noise.of(seed, i) - 0.5), foot - tall * (0.86 + 0.2 * Noise.of(seed, i + 5))});
        }
        rim.add(new double[] {poles[poles.length - 1] + 0.11, foot - tall * 0.6});
        for (int i = poles.length - 1; i >= 0; i--) {
            rim.add(new double[] {poles[i] + 0.07, foot});
            rim.add(new double[] {poles[i] - 0.07, foot});
            if (i > 0) {
                rim.add(new double[] {(poles[i] + poles[i - 1]) / 2, foot - tall * (0.3 + 0.2 * Noise.of(seed, i + 9))});
            }
        }
        return FlatShapes.smooth(rim.toArray(double[][]::new));
    }

    private static void leaningPoles(LaidPieces onto, double x, double foot, Tones wood) {
        StandingPieces.beam(onto, wood.shade(), 0.03, x + 0.08, foot, x - 0.03, foot - 0.46);
        StandingPieces.beam(onto, wood.highlight(), 0.03, x - 0.08, foot, x + 0.03, foot - 0.46);
    }

    /** Gourds under broad leaves on one long vine, or burdock where they were, and one of them gone soft. */
    static LaidPieces gourds(boolean lives) {
        LaidPieces garden = new LaidPieces();
        Tones leaf = leaf(lives);
        garden.lay(SoftShapes.mass(0, -0.32, 0.5, 0.34, 0.12, 51), lives ? SOIL : SOIL_GREY);
        if (!lives) {
            gourd(garden, -0.3, -0.13, 0.09, GOURD_OLD);
            burdock(garden, 0.1, -0.26, 0.34, leaf);
            burdock(garden, -0.22, -0.46, 0.2, leaf);
            grass(garden, 0.4, -0.08, 0.2, leaf);
            return garden;
        }
        Path2D.Double vine = new Path2D.Double();
        vine.moveTo(-0.4, -0.42);
        vine.curveTo(-0.2, -0.7, 0.05, -0.1, 0.42, -0.44);
        garden.lay(new BasicStroke(0.035f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(vine), leaf.shade());
        double[][] leaves = {{-0.3, -0.5, 0.13}, {0.05, -0.5, 0.11}, {0.32, -0.42, 0.14}, {-0.02, -0.26, 0.1}};
        for (int i = 0; i < leaves.length; i++) {
            double[] at = leaves[i];
            garden.lay(SoftShapes.mass(at[0] + 0.02, at[1] + 0.03, at[2], at[2] * 0.72, 0.14, 52 + i), leaf.shade());
            garden.lay(SoftShapes.mass(at[0], at[1], at[2], at[2] * 0.72, 0.14, 52 + i), leaf.body());
        }
        gourd(garden, -0.27, -0.21, 0.12, GOURD);
        gourd(garden, 0.2, -0.16, 0.095, GOURD);
        return garden;
    }

    private static void gourd(LaidPieces onto, double x, double y, double size, Tones rind) {
        onto.lay(SoftShapes.oval(x + size * 0.35, y + size * 0.35, size * 1.05, size * 0.55), StandingPieces.CAST);
        Path2D.Double body = SoftShapes.mass(x, y, size, size * 0.76, 0.05, 57);
        onto.lay(body, rind.shade());
        onto.layWithin(body, SoftShapes.oval(x - size * 0.3, y - size * 0.18, size * 0.85, size * 0.78), rind.body());
        onto.layWithin(body, SoftShapes.oval(x - size * 0.38, y - size * 0.32, size * 0.42, size * 0.34), rind.highlight());
        StandingPieces.beam(onto, LEAF.shade(), size * 0.24, x, y - size * 0.6, x + size * 0.2, y - size * 0.98);
    }

    /** Two young fruit trees tied to their stakes, or one of them broken down and the other bare. */
    static LaidPieces orchard(boolean lives) {
        LaidPieces garden = new LaidPieces();
        for (double[] at : new double[][] {{-0.2, -0.42}, {0.2, -0.04}}) {
            garden.lay(SoftShapes.mass(at[0], at[1], 0.17, 0.09, 0.12, 61), lives ? SOIL : SOIL_GREY);
        }
        if (lives) {
            sapling(garden, -0.2, -0.42, 0.17, 63);
            sapling(garden, 0.2, -0.04, 0.2, 65);
            return garden;
        }
        for (double[] twig : new double[][] {{0, -0.3, -0.17, -0.46}, {0, -0.22, 0.15, -0.4}, {0, -0.34, 0.06, -0.54}, {-0.09, -0.385, -0.08, -0.5}}) {
            StandingPieces.beam(garden, POLE.body(), 0.028, -0.2 + twig[0], -0.42 + twig[1], -0.2 + twig[2], -0.42 + twig[3]);
        }
        StandingPieces.beam(garden, POLE.body(), 0.05, -0.2, -0.42, -0.2, -0.78);
        garden.cut(POLE.highlight(), 0.17, -0.02, 0.18, -0.17, 0.2, -0.12, 0.225, -0.18, 0.23, -0.02);
        StandingPieces.beam(garden, POLE.body(), 0.045, 0.22, -0.13, -0.06, 0.02);
        garden.lay(SoftShapes.mass(-0.14, 0.04, 0.19, 0.1, 0.24, 67), WITHERED.shade());
        garden.lay(SoftShapes.mass(-0.17, 0.01, 0.12, 0.06, 0.24, 68), WITHERED.body());
        grass(garden, 0.34, 0.03, 0.2, WITHERED);
        return garden;
    }

    private static void sapling(LaidPieces onto, double x, double foot, double size, int seed) {
        onto.lay(SoftShapes.oval(x + size * 0.7, foot + 0.01, size * 0.95, size * 0.32), StandingPieces.CAST);
        StandingPieces.beam(onto, POLE.highlight(), 0.03, x + 0.075, foot + 0.01, x + 0.06, foot - size * 1.4);
        StandingPieces.beam(onto, POLE.shade(), 0.045, x, foot, x, foot - size * 1.4);
        double crown = foot - size * 1.9;
        onto.lay(SoftShapes.mass(x, crown, size, size * 0.88, 0.1, seed), LEAF.shade());
        onto.lay(SoftShapes.mass(x - size * 0.16, crown - size * 0.14, size * 0.76, size * 0.64, 0.1, seed), LEAF.body());
        onto.lay(SoftShapes.mass(x - size * 0.3, crown - size * 0.32, size * 0.4, size * 0.28, 0.1, seed + 1), LEAF.highlight());
    }

    private static void head(LaidPieces onto, double x, double y, double size, Tones leaf, int seed) {
        onto.lay(SoftShapes.mass(x + 0.015, y + 0.025, size, size * 0.8, 0.12, seed), leaf.shade());
        onto.lay(SoftShapes.mass(x - 0.01, y - 0.01, size * 0.8, size * 0.62, 0.12, seed), leaf.body());
    }

    /** A tuft of grass, bowed to one side. */
    private static void grass(LaidPieces onto, double x, double foot, double tall, Tones leaf) {
        for (int i = 0; i < 4; i++) {
            double lean = tall * (-0.5 + 0.38 * i);
            onto.lay(FlatShapes.sliver(x + 0.03 * i, foot, x + 0.03 * i + lean, foot - tall * (1 - 0.18 * Math.abs(i - 1.3)), 0.05), i % 2 == 0 ? leaf.body() : leaf.highlight());
        }
    }

    /** A stalk that branches into {@code heads} small flat heads, none as high as the next, over a few low leaves. */
    private static void hogweed(LaidPieces onto, double x, double foot, double tall, int heads, Tones leaf) {
        onto.lay(blade(x, foot - 0.02, x - tall * 0.75, foot - tall * 0.12, 0.1), leaf.shade());
        onto.lay(blade(x, foot - 0.02, x + tall * 0.7, foot - tall * 0.2, 0.09), leaf.body());
        for (int i = 0; i < heads; i++) {
            double side = (i + 0.5) / heads - 0.5;
            double top = foot - tall * (i % 2 == 0 ? 0.78 : 1);
            double headX = x + side * tall * 1.5;
            StandingPieces.beam(onto, leaf.body(), 0.02, x + side * 0.03, foot - tall * 0.35, headX, top);
            onto.lay(SoftShapes.mass(headX, top, 0.055, 0.026, 0.12, 81 + i), leaf.highlight());
        }
        StandingPieces.beam(onto, leaf.body(), 0.028, x, foot, x, foot - tall * 0.4);
    }

    /** A stalk with pointed leaves in pairs, smaller toward its top. */
    private static void nettle(LaidPieces onto, double x, double foot, double tall, Tones leaf) {
        StandingPieces.beam(onto, leaf.shade(), 0.025, x, foot, x, foot - tall);
        for (int i = 0; i < 4; i++) {
            double y = foot - tall * (0.22 + 0.24 * i);
            double reach = tall * (0.36 - 0.07 * i);
            onto.lay(blade(x, y, x - reach, y + tall * 0.08, 0.07 - 0.01 * i), leaf.highlight());
            onto.lay(blade(x, y, x + reach, y + tall * 0.05, 0.07 - 0.01 * i), leaf.body());
        }
    }

    /** Broad leaves low on the ground round one root. */
    private static void burdock(LaidPieces onto, double x, double y, double size, Tones leaf) {
        double[][] tips = {{-0.95, 0.12}, {0.98, 0.06}, {-0.62, -0.72}, {0.66, -0.66}, {0.12, 0.42}};
        for (int i = 0; i < tips.length; i++) {
            onto.lay(blade(x, y, x + tips[i][0] * size, y + tips[i][1] * size, size * 0.62), i < 2 ? leaf.shade() : leaf.body());
        }
        onto.lay(blade(x, y, x + tips[2][0] * size * 0.9, y + tips[2][1] * size * 0.9, size * 0.26), leaf.highlight());
        onto.lay(blade(x, y, x + tips[4][0] * size * 0.9, y + tips[4][1] * size * 0.9, size * 0.24), leaf.highlight());
    }

    /** A leaf from its stalk to its tip, broadest nearer the stalk. */
    private static Shape blade(double x0, double y0, double x1, double y1, double wide) {
        double length = Math.max(1e-6, Math.hypot(x1 - x0, y1 - y0));
        Path2D.Double leaf = new Path2D.Double();
        leaf.moveTo(0, 0);
        leaf.curveTo(length * 0.2, -wide * 0.72, length * 0.7, -wide * 0.5, length, 0);
        leaf.curveTo(length * 0.7, wide * 0.5, length * 0.2, wide * 0.72, 0, 0);
        leaf.closePath();
        AffineTransform at = AffineTransform.getTranslateInstance(x0, y0);
        at.rotate(x1 - x0, y1 - y0);
        return at.createTransformedShape(leaf);
    }
}
