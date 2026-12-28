package td.ui.menu;

import td.ui.paint.Easing;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/** Who walks the road between the city and the comb: soldiers with torches one way, the brood in files the other. */
final class HiveTraffic {

    private static final int SOLDIERS = 6;
    private static final double MARCH_SECONDS = 15;
    private static final int DRONES = 7;
    /** How many files go low over the road, and the room between two. */
    private static final int FILES = 4;
    private static final double FILE_GAP = 90;
    /** Where a flight ends, as a share of the land it crosses: out of sight. */
    private static final double BEYOND = 1.05;

    private static final Color SOLDIER = new Color(0x1A130E);
    private static final Color HELMET = new Color(0x8C8478);
    private static final Color TORCH = new Color(0xFFB545);
    private static final Color TORCH_HEART = new Color(0xFFF0BE);
    private static final Color DRONE = new Color(0xF0AF28);
    private static final Color DRONE_DARK = new Color(0x2B1A0A);
    private static final Color DRONE_HEAD = new Color(0x8A5A1C);
    private static final Color WING = new Color(0xFFF0CC);

    private HiveTraffic() {
    }

    /**
     * A file of soldiers, each fading in at the gate and out before the comb.
     *
     * @param way   where the gate is, where the comb is, and the road's line
     * @param shown how much of them shows
     */
    static void paintMarch(Graphics2D g, double[] way, double u, double seconds, double shown) {
        for (int i = 0; i < SOLDIERS; i++) {
            double gone = SceneInk.wrapped(seconds / MARCH_SECONDS + (double) i / SOLDIERS, 1);
            double solid = shown * Easing.inOut(gone / 0.12) * Easing.inOut((1 - gone) / 0.12);
            if (solid > 0.01) {
                paintSoldier(g, way[0] + (way[1] - way[0]) * gone, way[2] + (3 + 3 * gone) * u - Math.abs(Math.sin(seconds * 5 + i)) * 0.8 * u, u, solid);
            }
        }
    }

    private static void paintSoldier(Graphics2D g, double x, double foot, double u, double solid) {
        SceneInk.glow(g, x - 4 * u, foot - 13 * u, 17 * u, TORCH, 0.55 * solid);
        g.setColor(SceneInk.faded(SOLDIER, solid));
        g.fill(new Rectangle2D.Double(x - 2.4 * u, foot - 8 * u, 4.8 * u, 8 * u));
        g.fill(new Rectangle2D.Double(x - 4.5 * u, foot - 12 * u, u, 8 * u));
        g.setColor(SceneInk.faded(HELMET, solid));
        g.fill(new Ellipse2D.Double(x - 2.3 * u, foot - 11.6 * u, 4.6 * u, 4.4 * u));
        g.setColor(SceneInk.faded(TORCH, solid));
        g.fill(new Ellipse2D.Double(x - 5.8 * u, foot - 16.5 * u, 3.6 * u, 5.4 * u));
        g.setColor(SceneInk.faded(TORCH_HEART, solid));
        g.fill(new Ellipse2D.Double(x - 4.9 * u, foot - 14.4 * u, 1.8 * u, 2.8 * u));
    }

    /**
     * The brood out of the comb over the whole land: small files low over the road, a large one high over the peaks.
     *
     * @param gone how much of the flight is over, 0 to 1; nobody flies before or after
     */
    static void paintSwarm(Graphics2D g, SceneView view, double hive, double gone, double seconds) {
        if (gone <= 0 || gone >= 1) {
            return;
        }
        double u = view.unit();
        paintFiles(g, new double[] {hive, view.focusY() - 6 * u, view.width() - hive, 26 * u, 8.5 * u}, new double[] {FILES, 26 * u, FILE_GAP * u}, gone, seconds);
        paintFiles(g, new double[] {-40 * u, view.focusY() - 128 * u, view.width() + 80 * u, 30 * u, 16 * u}, new double[] {1, 52 * u, 0}, gone, seconds);
    }

    /** Files one after another over one flight, the last drone at its end as {@code gone} is 1. {@code order} is their number, the way between two drones and that between two files. */
    private static void paintFiles(Graphics2D g, double[] flight, double[] order, double gone, double seconds) {
        int drones = (int) order[0] * DRONES;
        double length = ((drones - 1) * order[1] + (order[0] - 1) * order[2]) / flight[2];
        for (int i = 0; i < drones; i++) {
            double behind = (i * order[1] + Math.floorDiv(i, DRONES) * order[2]) / flight[2];
            paintFlown(g, flight, gone * (BEYOND + length) - behind, seconds, i);
        }
    }

    /** @param flight where it begins, how far it goes, how far it swings up and down, and a drone's size */
    private static void paintFlown(Graphics2D g, double[] flight, double along, double seconds, int seed) {
        if (along <= 0 || along >= BEYOND) {
            return;
        }
        double turn = along * 11;
        double size = flight[4] * Easing.inOut(along / 0.02);
        paintDrone(g, flight[0] + flight[2] * along, flight[1] - flight[3] * Math.sin(turn),
                Math.atan2(-flight[3] * 11 * Math.cos(turn), flight[2]), size, seconds * 34 + seed);
    }

    private static void paintDrone(Graphics2D g, double x, double y, double heading, double size, double beat) {
        AffineTransform before = g.getTransform();
        g.translate(x, y);
        g.rotate(heading);
        g.scale(size, size);
        Shape body = new Ellipse2D.Double(-1.1, -0.58, 1.75, 1.16);
        g.setColor(DRONE);
        g.fill(body);
        Shape clip = g.getClip();
        g.clip(body);
        g.setColor(DRONE_DARK);
        g.fill(new Rectangle2D.Double(-0.82, -1, 0.26, 2));
        g.fill(new Rectangle2D.Double(-0.32, -1, 0.26, 2));
        g.setClip(clip);
        g.setColor(DRONE_HEAD);
        g.fill(new Ellipse2D.Double(0.38, -0.44, 0.8, 0.88));
        double open = 0.75 + 0.25 * Math.sin(beat);
        for (int side = -1; side <= 1; side += 2) {
            g.setColor(SceneInk.faded(WING, 0.55));
            AffineTransform placed = g.getTransform();
            g.rotate(side * (0.55 + 0.35 * open), 0.1, 0);
            g.fill(new Ellipse2D.Double(-1.15, side * 0.55 - 0.32, 1.25, 0.64));
            g.setTransform(placed);
        }
        g.setTransform(before);
    }
}
