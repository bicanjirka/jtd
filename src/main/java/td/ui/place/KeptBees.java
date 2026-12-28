package td.ui.place;

import td.board.Landmark;
import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** The bees of the hive the village keeps, as specks: some circle it, the others go out by its mouth and come home. */
final class KeptBees {

    private static final Color BEE = new Color(0xC79A45);
    private static final Color MOUTH = new Color(0xC07A22);
    /** In cells from the middle of the hive's foot: where its mouth lies, and the middle of the way round it. */
    private static final double MOUTH_X = -0.42;
    private static final double MOUTH_Y = -0.38;
    private static final double MIDDLE_Y = -0.95;
    private static final double SIZE = 0.052;

    private final int circling;
    private final int going;
    private final double haste;

    /** So many {@code circling} and {@code going} out and home, {@code haste} times as fast as they do in peace. */
    private KeptBees(int circling, int going, double haste) {
        this.circling = circling;
        this.going = going;
        this.haste = haste;
    }

    /** A hive in peace. */
    static KeptBees calm() {
        return new KeptBees(4, 2, 1);
    }

    /** One that stirs, and lets out no more than specks between waves. */
    static KeptBees restless() {
        return new KeptBees(5, 8, 1.9);
    }

    static KeptBees none() {
        return new KeptBees(0, 0, 1);
    }

    void paintBehind(Graphics2D g, Landmark hive, double seconds, double life) {
        this.circle(g, HiveMap.foot(hive), seconds, life, false);
    }

    void paintBefore(Graphics2D g, Landmark hive, double seconds, double life) {
        Vec2 foot = HiveMap.foot(hive);
        if (this.haste > 1) {
            Glows.paint(g, foot.x() + MOUTH_X, foot.y() + MOUTH_Y, 0.62, MOUTH, life * (0.08 + 0.2 * HiveTimes.breath(seconds, 4.2)));
        }
        this.circle(g, foot, seconds, life, true);
        for (int i = 0; i < this.going; i++) {
            this.go(g, foot, seconds, life, i);
        }
    }

    private void circle(Graphics2D g, Vec2 foot, double seconds, double life, boolean isNear) {
        for (int i = 0; i < this.circling; i++) {
            double angle = 2 * Math.PI * Noise.of(i, 841) + seconds * this.haste * (0.5 + 0.35 * Noise.of(i, 842)) * (i % 2 == 0 ? 1 : -1);
            if (Math.sin(angle) > 0 == isNear) {
                double out = 1.05 + 0.25 * Noise.of(i, 843) + 0.08 * Math.sin(seconds * 2.3 + i);
                double y = MIDDLE_Y - 0.5 * Noise.of(i, 844) + 0.45 * Math.sin(angle) + 0.09 * Math.sin(seconds * 3.1 + 2 * i);
                bee(g, foot.x() + Math.cos(angle) * out, foot.y() + y, life);
            }
        }
    }

    /** Bee {@code i} out from the mouth in a bow, each time another one, and in again. */
    private void go(Graphics2D g, Vec2 foot, double seconds, double life, int i) {
        double turn = seconds * this.haste / (5 + 3 * Noise.of(i, 845)) + Noise.of(i, 846);
        int flight = (int) Math.floor(turn);
        double at = turn - flight;
        double way = Math.PI * (0.72 + 0.5 * Noise.of(i + 17 * flight, 847)) + 0.9 * (at - 0.5);
        double out = (0.7 + 0.8 * Noise.of(i + 17 * flight, 848)) * Math.sin(Math.PI * at);
        double x = MOUTH_X + Math.cos(way) * out;
        double y = MOUTH_Y - Math.sin(way) * out * 0.7 + 0.05 * Math.sin(seconds * 5 + i);
        bee(g, foot.x() + x, foot.y() + y, life * Math.min(1, 6 * Math.min(at, 1 - at)));
    }

    private static void bee(Graphics2D g, double x, double y, double shown) {
        g.setColor(ColorAlpha.faded(BEE, 0.9 * shown));
        g.fill(new Ellipse2D.Double(x - SIZE / 2, y - SIZE / 2, SIZE, SIZE * 0.8));
    }
}
