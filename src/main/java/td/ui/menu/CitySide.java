package td.ui.menu;

import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** A walled city on the horizon and the village before it. Its gate and the village are lit while it sends its soldiers out. */
final class CitySide {

    private static final Color WALL = new Color(0x3C332B);
    private static final Color WALL_LIT = new Color(0x554A3F);
    private static final Color WALL_DARK = new Color(0x2A231E);
    private static final Color ROOF = new Color(0x54392A);
    private static final Color ROOF_DARK = new Color(0x38261C);
    private static final Color LIGHT = new Color(0xFFC25A);
    private static final Color DARK = new Color(0x0F0A07);
    private static final Color HOUSE = new Color(0x4A3A2B);
    private static final Color HOUSE_ROOF = new Color(0x70402F);
    private static final Color HOUSE_ROOF_DARK = new Color(0x4E2A20);

    /** Each roof behind the wall: how far right of the gate, how wide, how tall its house stands, and its roof. */
    private static final double[][] ROOFS = {{-30, 20, 40, 13}, {27, 24, 43, 15}, {-9, 22, 54, 17}, {12, 17, 60, 24}, {-20, 16, 39, 11}, {25, 18, 38, 12}};
    /** Each house of the village: its place from the scene's middle and the ground, and its size. */
    private static final double[][] HOUSES = {{27, 27, 20}, {128, 25, 19}, {166, 35, 23}, {64, 40, 24}};

    /** The city, its gate at {@code x}, on {@code ground}. {@code awake} is how far the hive is. */
    void paint(Graphics2D g, double x, double ground, double u, double awake) {
        for (double[] roof : ROOFS) {
            paintHouse(g, new double[] {x + roof[0] * u, ground, roof[1] * u, roof[2] * u, roof[3] * u}, new Color[] {WALL_DARK, ROOF, ROOF_DARK}, awake);
        }
        double wall = 25 * u;
        g.setColor(WALL);
        g.fill(new Rectangle2D.Double(x - 44 * u, ground - wall, 88 * u, wall));
        g.setColor(WALL_LIT);
        for (int i = 0; i < 11; i++) {
            g.fill(new Rectangle2D.Double(x + (-44 + i * 8.3) * u, ground - wall - 4 * u, 5 * u, 5 * u));
        }
        for (int side = -1; side <= 1; side += 2) {
            paintTower(g, x + side * 45 * u, ground, new double[] {8 * u, 38 * u, 15 * u});
            paintTower(g, x + side * 14 * u, ground, new double[] {5.5 * u, 36 * u, 11 * u});
        }
        SceneInk.glow(g, x, ground - 7 * u, 46 * u, LIGHT, 0.5 * (1 - awake));
        g.setColor(SceneInk.between(LIGHT, DARK, awake));
        g.fill(arch(x, ground, 7 * u, 18 * u));
        g.setColor(WALL_DARK);
        double shut = awake * 18 * u;
        for (int bar = -2; bar <= 2; bar++) {
            g.fill(new Rectangle2D.Double(x + (bar * 2.8 - 0.5) * u, ground - 18 * u + Math.abs(bar) * 1.8 * u, u, Math.max(0, shut - Math.abs(bar) * 1.8 * u)));
        }
    }

    /** The village round the scene's middle {@code x}, a little nearer than the city. */
    void paintVillage(Graphics2D g, double x, double ground, double u, double awake) {
        for (double[] house : HOUSES) {
            double size = house[2] * u;
            SceneInk.glow(g, x + house[0] * u, ground + house[1] * u - size * 0.2, size * 1.5, LIGHT, 0.3 * (1 - awake));
            paintHouse(g, new double[] {x + house[0] * u, ground + house[1] * u, size, size * 0.5, size * 0.55},
                    new Color[] {HOUSE, HOUSE_ROOF, HOUSE_ROOF_DARK}, 1 - awake);
        }
    }

    /** @param at its middle, its foot, its width and the heights of its wall and its roof; {@code lit} is how bright its window is */
    private static void paintHouse(Graphics2D g, double[] at, Color[] tones, double lit) {
        double left = at[0] - at[2] / 2;
        double eaves = at[1] - at[3];
        g.setColor(tones[0]);
        g.fill(new Rectangle2D.Double(left, eaves, at[2], at[3]));
        double over = at[2] * 0.1;
        double ridge = left + at[2] * 0.4;
        g.setColor(tones[1]);
        g.fill(FlatShapes.polygon(new double[] {left - over, eaves}, new double[] {ridge, eaves - at[4]}, new double[] {left + at[2] * 0.66, eaves}));
        g.setColor(tones[2]);
        g.fill(FlatShapes.polygon(new double[] {ridge, eaves - at[4]}, new double[] {left + at[2] + over, eaves}, new double[] {left + at[2] * 0.66, eaves}));
        double pane = Math.min(at[2], at[3]) * 0.24;
        g.setColor(SceneInk.between(DARK, LIGHT, lit));
        g.fill(new Rectangle2D.Double(left + at[2] * 0.2, eaves + pane * 0.8, pane, pane * 1.2));
    }

    /** @param size half its width, its height and its roof's */
    private static void paintTower(Graphics2D g, double x, double ground, double[] size) {
        g.setColor(WALL_LIT);
        g.fill(new Rectangle2D.Double(x - size[0], ground - size[1], size[0], size[1]));
        g.setColor(WALL);
        g.fill(new Rectangle2D.Double(x, ground - size[1], size[0], size[1]));
        double over = size[0] * 1.25;
        g.setColor(ROOF);
        g.fill(FlatShapes.polygon(new double[] {x - over, ground - size[1]}, new double[] {x, ground - size[1] - size[2]}, new double[] {x, ground - size[1]}));
        g.setColor(ROOF_DARK);
        g.fill(FlatShapes.polygon(new double[] {x + over, ground - size[1]}, new double[] {x, ground - size[1] - size[2]}, new double[] {x, ground - size[1]}));
    }

    private static Path2D.Double arch(double x, double ground, double half, double tall) {
        Path2D.Double arch = new Path2D.Double();
        arch.moveTo(x - half, ground);
        arch.lineTo(x - half, ground - tall + half);
        arch.quadTo(x - half, ground - tall, x, ground - tall);
        arch.quadTo(x + half, ground - tall, x + half, ground - tall + half);
        arch.lineTo(x + half, ground);
        arch.closePath();
        return arch;
    }
}
