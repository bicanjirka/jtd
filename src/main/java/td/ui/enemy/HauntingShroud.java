package td.ui.enemy;

import td.ui.being.BeingSketch;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
    private static final double[] STRIPS_LOW = {0.1, -0.5, 1.0, 0.25, -0.35, 0.7, -0.1};
    /** The rim of the hood, aside and up from its foot, and what it is drawn back to. */
    private static final double[][] RIM = {{-0.4, 0}, {-0.66, 0.62}, {-0.5, 1.2}, {0, 1.9}, {0.5, 1.2}, {0.66, 0.62}, {0.4, 0}};
    private static final double[][] BACK = {{-0.36, -0.1}, {-0.56, 0.35}, {-0.4, 0.85}, {0, 1.45}, {0.4, 0.85}, {0.56, 0.35}, {0.36, -0.1}};

    /** The rim of a hood drawn back at its sides, its brow and its foot ahead of them: aside, up from its foot and ahead. */
    private static final double[][] COWL = {{-0.34, 0, 0.55}, {-0.7, 0.6, -0.12}, {-0.54, 1.25, 0.05}, {0, 1.95, 0.26}, {0.54, 1.25, 0.05},
        {0.7, 0.6, -0.12}, {0.34, 0, 0.55}};
    private static final int BROW = 3;
    private static final double LINING = 0.17;
    private static final int FOOT = 3;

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
            this.sheet(i % 2 == 0 ? HOOD_SHADE : MANTLE, round(turn - 0.34, 0.36, 0.5, 0, 2.9), round(turn + 0.34, 0.36, 0.5, 0, 2.9),
                    round(turn + 0.42, 0.62, 0.78, swing * 0.3, 2.1), round(turn + 0.38, 0.86, 0.9, swing * 1.6, low + 0.5),
                    round(turn + 0.1, 0.98, 1, swing * 2, low), round(turn - 0.1, 0.92, 0.94, swing * 1.8, low + 0.45),
                    round(turn - 0.22, 0.94, 0.96, swing * 2, low + 0.3), round(turn - 0.38, 0.84, 0.88, swing * 1.6, low + 0.8),
                    round(turn - 0.42, 0.62, 0.78, swing * 0.3, 2.1));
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

    /** Its sleeves hanging a little before it: thin at the shoulder, their cloth longer to the hand, open there on nothing. */
    void arms(double swing, double shoulder) {
        for (int side = -1; side <= 1; side += 2) {
            double[] elbow = {0, side * 1.1 + swing, shoulder - 1.25};
            double[] hand = {0.48, side * 1.18 + swing, shoulder - 1.75};
            this.sleeve(new double[] {0, side * 0.45, shoulder - 0.4}, elbow, 0.14, 0.17, MANTLE);
            this.being.facet(MANTLE, false, -9, 0, 0, this.hung(from(hand, -0.04, -0.2, -0.4), from(hand, -0.04, 0.2, -0.4), from(hand, -0.04, 0.27, -0.6),
                    from(hand, -0.1, 0.18 + swing, -1.15), from(hand, -0.06, 0.04, -0.66), from(hand, -0.1, -0.14 + swing, -1.35), from(hand, -0.05, -0.27, -0.62)));
            this.being.facet(NOTHING, false, -9, 0, 0, this.hung(from(hand, 0.02, -0.08, 0.04), from(hand, 0.02, 0.08, 0.04), from(hand, 0, 0.17, -0.42),
                    from(hand, 0, 0.02, -0.62), from(hand, 0, -0.17, -0.42)));
            this.sheet(MANTLE, from(elbow, -0.12, -0.1, 0.14), from(elbow, -0.12, 0.1, 0.14), from(hand, 0, 0.14, 0.1), from(hand, 0, -0.14, 0.1));
            for (int half = -1; half <= 1; half += 2) {
                double lower = half * side > 0 ? 0 : 0.25;
                List<double[]> cloth = this.hung(from(elbow, -0.12, half * 0.1, 0.14), from(hand, 0, half * 0.14, 0.1), from(hand, 0.05, half * 0.27, -0.5),
                        from(hand, -0.04, half * 0.27 + swing, -1.3 + lower), from(hand, -0.16, half * 0.25, -0.5),
                        from(hand, -0.32, half * 0.22 + swing, -0.85 - lower * 0.5), from(hand, -0.35, half * 0.18, -0.2),
                        from(elbow, -0.05, half * 0.15, -0.35),
                        from(elbow, -0.13, half * 0.12, 0));
                Color color = half * side > 0 ? HOOD_SHADE : MANTLE;
                this.being.facet(color, false, 0, -9, 0, cloth).facet(color, false, 0, 9, 0, cloth);
            }
        }
    }

    private static double[] from(double[] place, double ahead, double aside, double up) {
        return new double[] {place[0] + ahead, place[1] + aside, place[2] + up};
    }

    private void sleeve(double[] from, double[] to, double wide, double wideTo, Color color) {
        this.being.cut(from[0] * this.wide, from[1] * this.wide, from[2] * this.tall, wide, to[0] * this.wide, to[1] * this.wide, to[2] * this.tall,
                wideTo, 5, color);
    }

    /** A hood drawn back at both sides, so that the nothing in it is seen from the side too. */
    void cowl(double swing, double up, double size) {
        double[] peak = {-1.05 * size, swing * 3, up + 0.45 * size};
        for (int i = 0; i + 1 < COWL.length; i++) {
            double[] a = cowl(i, 1, swing, up, size);
            double[] b = cowl(i + 1, 1, swing, up, size);
            double[] c = back(i + 1, swing, up, size);
            double[] d = back(i, swing, up, size);
            this.face(i == 0 || i == COWL.length - 2 ? HOOD_SHADE : HOOD, a, b, c, d);
            this.face(HOOD_SHADE, d, c, peak);
            double[] in = lining(i, swing, up, size);
            double[] next = lining(i + 1, swing, up, size);
            this.sheet(MANTLE, a, b, next, in);
        }
        this.nothing(swing, up, size);
    }

    /** One sheet from rim to rim, dark however the head turns. */
    private void nothing(double swing, double up, double size) {
        double[][] corners = new double[COWL.length + FOOT][];
        for (int i = 0; i < COWL.length; i++) {
            int rim = (BROW + i) % COWL.length;
            corners[rim < BROW ? i + FOOT : i] = lining(rim, swing, up, size);
        }
        // Its foot counts often, so that it sorts under the flame.
        int left = COWL.length - 1 - BROW;
        for (int i = 1; i <= FOOT; i++) {
            corners[left + i] = between(corners[left], corners[left + FOOT + 1], i / (FOOT + 1.0));
        }
        List<double[]> ahead = this.hung(corners);
        // It is bent, and a face goes by its first three corners: from behind by the same three, so that one of the two always shows.
        List<double[]> behind = new ArrayList<>(ahead.reversed());
        Collections.rotate(behind, 3);
        this.being.facet(NOTHING, true, 9, 0, 0, ahead).facet(NOTHING, true, -9, 0, 0, behind);
    }

    private static double[] between(double[] from, double[] to, double share) {
        return new double[] {from[0] + (to[0] - from[0]) * share, from[1] + (to[1] - from[1]) * share, from[2] + (to[2] - from[2]) * share};
    }

    private static double[] cowl(int i, double share, double swing, double up, double size) {
        return new double[] {COWL[i][2] * size, swing + COWL[i][0] * share * size, up + (0.7 + (COWL[i][1] - 0.7) * share) * size};
    }

    /** The rim's cloth turned in: it runs back too, so that its far edge shows from the side. */
    private static double[] lining(int i, double swing, double up, double size) {
        double[] rim = cowl(i, 0.84, swing, up, size);
        return from(rim, -LINING * size, 0, 0);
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
