package td.ui.enemy;

import td.ui.being.BeingSketch;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/** The cloth a being of cloth is, cut in flat faces: every piece of it hangs from the hood that nobody wears. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class HauntingShroud {

    static final Color HOOD = new Color(0xDCEBE1);
    private static final Color HOOD_SHADE = BossLooks.of(EnemyLook.HAUNTING).material().lit();
    private static final Color MANTLE = new Color(0x9DB9AA);
    private static final Color SKIRT = new Color(0x718F83);
    private static final Color RAG = BossLooks.of(EnemyLook.HAUNTING).material().dark();
    private static final Color NOTHING = BossLooks.of(EnemyLook.HAUNTING).dark();
    private static final int SIDES = 8;
    private static final int STRIPS = 11;
    private static final double[] STRIPS_LOW = {0.9, -0.1, 1.3, 0.3};
    /** The rim of the hood, aside and up from its foot, and what it is drawn back to. */
    private static final double[][] RIM = {{-0.4, 0}, {-0.66, 0.62}, {-0.5, 1.2}, {0, 1.9}, {0.5, 1.2}, {0.66, 0.62}, {0.4, 0}};
    private static final double[][] BACK = {{-0.36, -0.1}, {-0.56, 0.35}, {-0.4, 0.85}, {0, 1.45}, {0.4, 0.85}, {0.56, 0.35}, {0.36, -0.1}};

    private final BeingSketch being;
    private final double tall;
    private final double wide;

    /** On {@code being}, its heights {@code tall} of what they are and its widths {@code wide}: less and more, as it falls in on itself. */
    HauntingShroud(BeingSketch being, double tall, double wide) {
        this.being = being;
        this.tall = tall;
        this.wide = wide;
    }

    /** From the hem up, its tips hanging from it. */
    void skirt(double swing, double hem, double hemWide, double waist, double waistWide) {
        for (int i = 0; i < SIDES; i++) {
            double[] a = round(i, hemWide, hemWide, swing, hem);
            double[] b = round(i + 1, hemWide, hemWide, swing, hem);
            this.face(SKIRT, a, b, round(i + 1, waistWide, waistWide, 0, waist), round(i, waistWide, waistWide, 0, waist));
            this.face(RAG, a, b, round(i + (i % 2 == 0 ? 0.8 : 0.35), hemWide * 1.04, hemWide * 1.04, swing * 2, hem - (i % 2 == 0 ? 0.45 : 0.2)));
        }
    }

    /** Its shoulders, broader than they are deep. */
    void mantle(double waist, double waistWide, double neck) {
        double shoulder = neck - 0.5;
        double deep = waistWide * 0.95;
        double broad = waistWide * 1.3;
        for (int i = 0; i < SIDES; i++) {
            double[] a = round(i, deep, broad, 0, shoulder);
            double[] b = round(i + 1, deep, broad, 0, shoulder);
            this.face(MANTLE, round(i, waistWide, waistWide, 0, waist), round(i + 1, waistWide, waistWide, 0, waist), b, a);
            this.face(HOOD_SHADE, a, b, round(i + 1, 0.4, 0.4, 0, neck), round(i, 0.4, 0.4, 0, neck));
        }
    }

    /** What is left of skirt and mantle: strips from the neck, the board between them. */
    void strips(double swing) {
        for (int i = 0; i < STRIPS; i++) {
            double low = STRIPS_LOW[i % STRIPS_LOW.length];
            double turn = (i + 0.5) * SIDES / STRIPS;
            this.sheet(i % 2 == 0 ? MANTLE : SKIRT, round(turn - 0.3, 0.36, 0.5, 0, 2.9), round(turn + 0.3, 0.36, 0.5, 0, 2.9),
                    round(turn + 0.27, 0.62, 0.9, swing * 0.3, 2.2), round(turn + 0.24, 0.9, 0.95, swing * 1.6, low + 0.3),
                    round(turn, 1, 1.05, swing * 2, low), round(turn - 0.14, 0.95, 1, swing * 1.8, low + 0.35),
                    round(turn - 0.24, 0.62, 0.9, swing * 0.3, 2.1));
        }
    }

    /** Rags drawn out behind it {@code far}. */
    void tail(double swing, double far, double out) {
        for (int i = -1; i <= 1; i++) {
            double reach = -far * (i == 0 ? 1 : 0.75);
            this.sheet(i == 0 ? SKIRT : RAG, new double[] {-out * 0.4, i * 0.4 - 0.28, 0.55}, new double[] {-out * 0.4, i * 0.4 + 0.28, 0.55},
                    new double[] {reach, i * 0.5 - swing * 3 + 0.14, 0.05}, new double[] {reach * 0.8, i * 0.5 - swing * 2, 0.15},
                    new double[] {reach * 1.04, i * 0.5 - swing * 3 - 0.16, 0});
        }
    }

    /** Its empty sleeves, hanging at its sides or {@code held} out to what it sees, 0 to 1, their cloth drooping from them. */
    void sleeves(double held, double swing, double shoulder) {
        for (int side = -1; side <= 1; side += 2) {
            double[] hand = {0.2 + 1.2 * held, side * (1.05 + 0.4 * held) + swing, shoulder - 1.4 + 1.1 * held};
            double[] cuff = {hand[0] * 0.85, hand[1], hand[2] - 0.6};
            double[] elbow = {-0.1, side * 0.7, shoulder - 0.6};
            this.sheet(MANTLE, new double[] {0.15, side * 0.55, shoulder + 0.1}, hand, cuff, elbow);
            this.sheet(RAG, cuff, elbow, new double[] {-0.15, side * 0.85 + swing, shoulder - 1.3}, new double[] {hand[0] * 0.4, side * 0.95 + swing, shoulder - 1.6 + 0.4 * held});
        }
    }

    /** The hood, its foot at {@code up}, and the nothing in it, {@code open} of the way to its rim. */
    void hood(double swing, double up, double size, double open) {
        double[] peak = {-1.0 * size, swing * 3, up + 0.35 * size};
        for (int i = 0; i + 1 < RIM.length; i++) {
            double[] a = rim(i, swing, up, size);
            double[] b = rim(i + 1, swing, up, size);
            double[] c = back(i + 1, swing, up, size);
            double[] d = back(i, swing, up, size);
            this.face(i == 0 || i == RIM.length - 2 ? HOOD_SHADE : HOOD, a, b, c, d);
            this.face(HOOD_SHADE, d, c, peak);
            this.face(MANTLE, a, b, mouth(i + 1, swing, up, size, open), mouth(i, swing, up, size, open));
        }
        this.face(NOTHING, IntStream.range(0, RIM.length).mapToObj(i -> mouth(i, swing, up, size, open)).toArray(double[][]::new));
    }

    private static double[] rim(int i, double swing, double up, double size) {
        return new double[] {(0.62 - 0.22 * RIM[i][1]) * size, swing + RIM[i][0] * size, up + RIM[i][1] * size};
    }

    private static double[] mouth(int i, double swing, double up, double size, double open) {
        double high = 0.12 + RIM[i][1] * (0.55 + 0.33 * open);
        return new double[] {(0.62 - 0.22 * RIM[i][1]) * size, swing + RIM[i][0] * size * open * 0.8, up + high * size};
    }

    private static double[] back(int i, double swing, double up, double size) {
        return new double[] {-0.5 * size, swing + BACK[i][0] * size, up + BACK[i][1] * size};
    }

    private static double[] round(double turn, double ahead, double aside, double swing, double z) {
        double angle = EnemyEffects.TAU * turn / SIDES;
        return new double[] {Math.cos(angle) * ahead - Math.abs(swing), Math.sin(angle) * aside + swing, z};
    }

    /** A face turned out from the middle of the cloth. */
    private void face(Color color, double[]... corners) {
        double z = Arrays.stream(corners).mapToDouble(corner -> corner[2]).average().orElse(0);
        this.being.facet(color, false, 0, 0, z * this.tall - 0.02, this.hung(corners));
    }

    /** A face seen from both its sides. */
    private void sheet(Color color, double[]... corners) {
        List<double[]> hung = this.hung(corners);
        this.being.facet(color, false, 0, 0, -9, hung).facet(color, false, 0, 0, 9, hung);
    }

    private List<double[]> hung(double[]... corners) {
        return Arrays.stream(corners)
                .map(corner -> new double[] {corner[0] * this.wide, corner[1] * this.wide, corner[2] * this.tall}).toList();
    }
}
