package td.ui.menu;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A hive and a city with a village between them, and one of the two sides alive at a time: soldiers carry their torches out
 * of the city's gate to the sleeping comb; then its honey lights up, the gate shuts and the brood flies the other way.
 */
final class HiveScene implements MenuScene {

    /** One side's turn and the other's. */
    private static final double ROUND_SECONDS = 19;
    private static final double WAKES_AT = 6.5;
    private static final double SLEEPS_AT = 16.6;
    private static final double TURN_SECONDS = 1.8;
    /** The ground's line under the scene's middle, in units. */
    private static final double GROUND = 40;

    private static final Color SKY = new Color(0x140E0B);
    private static final Color SKY_LOW = new Color(0x4A2F16);
    private static final Color HAZE = new Color(0xB87420);
    private static final Color FAR_PEAK = new Color(0x2C211A);
    private static final Color FAR_PEAK_LIT = new Color(0x3D2E22);
    private static final Color PEAK = new Color(0x1F1814);
    private static final Color PEAK_LIT = new Color(0x2F251E);
    private static final Color FLOOR = new Color(0x2B1C0E);
    private static final Color FLOOR_NEAR = new Color(0x150E08);
    private static final Color ROAD = new Color(0x49331C);
    private static final Color TREE = new Color(0x222D16);
    private static final Color TREE_DARK = new Color(0x141C0E);

    private final CombWall comb = new CombWall();
    private final CitySide city = new CitySide();

    @Override
    public void paint(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        double ground = view.focusY() + GROUND * u;
        double since = SceneInk.wrapped(seconds, ROUND_SECONDS);
        double awake = Easing.inOut((since - WAKES_AT) / TURN_SECONDS) * (1 - Easing.inOut((since - SLEEPS_AT) / TURN_SECONDS));
        SceneInk.backdrop(g, view, SKY, SKY_LOW);
        SceneInk.glow(g, view.focusX() + 60 * u, ground, 460 * u, HAZE, 0.3);
        paintPeaks(g, view, ground, new double[] {168, 150, 74, 21}, FAR_PEAK, FAR_PEAK_LIT);
        paintPeaks(g, view, ground, new double[] {118, 74, 52, 22}, PEAK, PEAK_LIT);
        this.city.paint(g, view.focusX() + 82 * u, ground, u, awake);
        paintLand(g, view, ground);
        this.city.paintVillage(g, view.focusX(), ground, u, awake);
        double hive = view.focusX() + CombWall.EDGE * u;
        HiveTraffic.paintMarch(g, new double[] {view.focusX() + 82 * u, hive, ground + 5 * u}, u, seconds, 1 - awake);
        this.comb.paint(g, view, seconds, awake);
        double leaves = WAKES_AT + TURN_SECONDS / 2;
        HiveTraffic.paintSwarm(g, view, hive, (since - leaves) / (ROUND_SECONDS - leaves), seconds);
    }

    /** @param ridge its step, its least height, how much taller a peak may be, and its seed */
    private static void paintPeaks(Graphics2D g, SceneView view, double ground, double[] ridge, Color dark, Color lit) {
        double u = view.unit();
        double step = ridge[0] * u;
        int seed = (int) ridge[3];
        int first = (int) Math.floor(-view.focusX() / step) - 1;
        int last = (int) Math.ceil((view.width() - view.focusX()) / step) + 1;
        for (int i = first; i <= last; i++) {
            double x = view.focusX() + (i + 0.4 * Noise.of(i + 50, seed)) * step;
            double top = ground - (ridge[1] + ridge[2] * Noise.of(i + 50, seed + 1)) * u;
            double half = step * (0.72 + 0.2 * Noise.of(i + 50, seed + 2));
            double fold = x + half * 0.16;
            g.setColor(lit);
            g.fill(FlatShapes.polygon(new double[] {x, top}, new double[] {fold, ground}, new double[] {x - half, ground}));
            g.setColor(dark);
            g.fill(FlatShapes.polygon(new double[] {x, top}, new double[] {x + half, ground}, new double[] {fold, ground}));
        }
    }

    /** From the foot of the peaks down: the road from gate to comb, and rows of trees, nearer ones lower and larger. */
    private static void paintLand(Graphics2D g, SceneView view, double ground) {
        double u = view.unit();
        g.setPaint(new GradientPaint(0, (float) ground, FLOOR, 0, view.height(), FLOOR_NEAR));
        g.fill(new Rectangle2D.Double(0, ground, view.width(), view.height() - ground));
        g.setColor(ROAD);
        double gate = view.focusX() + 82 * u;
        double hive = view.focusX() + (CombWall.EDGE - 30) * u;
        g.fill(FlatShapes.polygon(new double[] {gate - 7 * u, ground}, new double[] {gate + 7 * u, ground},
                new double[] {gate + 2 * u, ground + 9 * u}, new double[] {hive, ground + 14 * u}, new double[] {hive, ground + 3 * u}));
        for (double[] row : new double[][] {{0, 150, 30}, {205, 0, 74}, {470, 0, 96}}) {
            paintTrees(g, view, ground + row[0] * u, view.focusX() + row[1] * u, row[2] * u);
        }
    }

    private static void paintTrees(Graphics2D g, SceneView view, double foot, double from, double tall) {
        double step = tall * 0.62;
        List<double[]> trees = new ArrayList<>();
        int seed = (int) Math.round(tall / view.unit());
        for (int i = 0; from + i * step < view.width() + step; i++) {
            if (Noise.of(i, seed) > 0.24) {
                trees.add(new double[] {from + (i + 0.5 * Noise.of(i, seed + 1)) * step, tall * (0.7 + 0.45 * Noise.of(i, seed + 2))});
            }
        }
        for (double[] tree : trees) {
            paintTree(g, tree[0], foot, tree[1]);
        }
    }

    /** Three skirts one over another, the side away from the light dark. */
    private static void paintTree(Graphics2D g, double x, double foot, double tall) {
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double half = new Path2D.Double();
            half.moveTo(x, foot - tall);
            for (int skirt = 1; skirt <= 3; skirt++) {
                double low = foot - tall * (1 - skirt / 3.0);
                half.lineTo(x + side * tall * (0.09 + 0.07 * skirt), low);
                half.lineTo(x + side * tall * 0.045 * skirt, low - tall * 0.02);
            }
            half.lineTo(x, foot);
            half.closePath();
            g.setColor(side < 0 ? TREE : TREE_DARK);
            g.fill(half);
        }
    }
}
