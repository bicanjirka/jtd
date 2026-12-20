package td.ui.tower;

import td.ui.paint.FlatShapes;
import td.ui.paint.MarkerLooks;
import td.ui.render.BulletHitDraw;
import td.ui.render.EffectLook;
import td.ui.render.ExecutionDraw;
import td.ui.render.MarkerLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Where the Sniper's shots land, in flat shapes: what each round throws on out of the body the way it flew, and an
 * execution's cut, which falls through it.
 */
final class SniperHitArt {

    private static final Beat FLASH = new Beat(0, 0.45);
    private static final Beat THROWN = new Beat(0, 0.75);
    private static final Beat THINS = new Beat(0.25, 1);

    /**
     * A headsman's blow as it falls, then the pale of it closing and the dark red after it; how long and wide the cut is, in cells, how far
     * it leans from upright and how far that varies, in radians.
     */
    private static final Beat FALLS = new Beat(0, 0.15);
    private static final Beat PALE_CLOSES = new Beat(0.25, 0.75);
    private static final Beat RED_CLOSES = new Beat(0.4, 1);
    private static final double CUT_LONG = 1.6;
    private static final double CUT_WIDE = 0.26;
    private static final double CUT_LEANS = 0.8;
    private static final double CUT_VARIES = 0.3;

    private SniperHitArt() {
    }

    /** What {@code round} throws out of the body it strikes. */
    static void hit(Graphics2D g2, BulletHitDraw hit) {
        double f = hit.progress();
        if (f < 0 || f >= 1) {
            return;
        }
        Color color = SniperShotArt.colorOf(hit.round());
        Color light = SniperShotArt.lightOf(hit.round());
        BlastPen.round(g2, hit.x(), hit.y(), hit.cellPixels(), pen -> {
            pen.g().rotate(hit.headingRadians());
            switch (hit.round()) {
                case PLAIN -> slivers(pen, hit, 3, 0.55, 0.3, 0.15, 0.045, color);
                case FOURTH_SHOT -> {
                    slivers(pen, hit, 5, 0.8, 0.46, 0.26, 0.08, color);
                    star(pen, f, 0.34, 0.2, light);
                }
                case HOLLOW_POINT -> drops(pen, hit, light);
                case SILVER_ROUND -> {
                    star(pen, f * 0.7, 0.5, 0.36, color);
                    star(pen, f * 0.9, 0.36, 0.26, light);
                }
                case SNAP_SHOT -> halves(pen, f, color, light);
                case LONG_SHOT -> {
                    slivers(pen, hit, 5, 0.6, 0.95, 0.5, 0.11, color);
                    star(pen, f, 0.5, 0.32, light);
                }
            }
        });
    }

    /** {@code count} slivers thrown up to {@code far} on, within {@code spread} to each side of the way. */
    private static void slivers(BlastPen pen, BulletHitDraw hit, int count, double spread, double far, double length, double wide,
                                Color color) {
        double f = hit.progress();
        double out = THROWN.thrown(f);
        double left = THINS.left(f);
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < count; i++) {
            double angle = spread * (2.0 * i / (count - 1) - 1) + (TowerLifeArt.hash(hit.seed(), i) - 0.5) * spread * 0.5;
            double reach = 0.08 + far * (0.65 + 0.35 * TowerLifeArt.hash(hit.seed(), i + 20)) * out;
            double[] tip = BlastShapes.at(angle, reach + length * 0.5 * left);
            double[] tail = BlastShapes.at(angle, reach - length * 0.5 * left);
            all.append(FlatShapes.sliver(tail[0], tail[1], tip[0], tip[1], wide * left), false);
        }
        pen.fill(all, color, 1);
    }

    /** A star of four points that leaps up and thins to nothing, {@code along} the way and {@code across} it. */
    private static void star(BlastPen pen, double f, double along, double across, Color color) {
        double left = FLASH.left(f);
        if (left > 0) {
            double waist = 0.07 * left;
            double a = along * (0.7 + 0.3 * left);
            double c = across * left;
            pen.fill(FlatShapes.polygon(new double[] {a, 0}, new double[] {waist, waist}, new double[] {0, c}, new double[] {-waist, waist},
                    new double[] {-a, 0}, new double[] {-waist, -waist}, new double[] {0, -c}, new double[] {waist, -waist}), color, 1);
        }
    }

    /** Blood flung on in heavy drops, out of a wound that opens and closes. */
    private static void drops(BlastPen pen, BulletHitDraw hit, Color light) {
        double f = hit.progress();
        double out = THROWN.thrown(f);
        double left = THINS.left(f);
        Color blood = MarkerLooks.color(MarkerLook.BLEEDING);
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < 5; i++) {
            double angle = 0.8 * (i / 2.0 - 1) + (TowerLifeArt.hash(hit.seed(), i) - 0.5) * 0.35;
            double reach = 0.06 + 0.56 * (0.6 + 0.4 * TowerLifeArt.hash(hit.seed(), i + 20)) * out;
            double r = 0.052 * (0.7 + 0.5 * TowerLifeArt.hash(hit.seed(), i + 40)) * Math.sqrt(out) * left;
            double[] at = BlastShapes.at(angle, reach);
            double[] tail = BlastShapes.at(angle, reach - 0.24 * left * out);
            if (r > 0) {
                all.append(BlastShapes.drop(at[0], at[1], tail[0], tail[1], r), false);
            }
        }
        star(pen, f, 0.24, 0.15, light);
        pen.fill(all, blood, 1);
    }

    /** What it broke: two arrowheads flung apart to either side. */
    private static void halves(BlastPen pen, double f, Color color, Color light) {
        double out = THROWN.thrown(f);
        double left = THINS.left(f);
        for (int s = -1; s <= 1; s += 2) {
            double x = 0.05 + 0.18 * out;
            double y = s * (0.06 + 0.26 * out);
            double size = 0.24 * left;
            pen.fill(FlatShapes.polygon(new double[] {x + size, y}, new double[] {x - size * 0.2, y + s * size * 0.75},
                    new double[] {x - size * 0.8, y + s * size * 0.75}, new double[] {x + size * 0.2, y}), color, 1);
        }
        star(pen, f, 0.26, 0.18, light);
    }

    /** A headsman's blow: a straight cut that falls through the body at once, lies on it and closes where it lies. */
    static void execution(Graphics2D g2, ExecutionDraw execution) {
        double p = execution.progress();
        if (p < 0 || p >= 1) {
            return;
        }
        BlastPen.round(g2, execution.x(), execution.groundY() - execution.bodyLift(), execution.cellPixels(), pen -> {
            pen.g().rotate(CUT_LEANS + (TowerLifeArt.hash(execution.seed(), 0) - 0.5) * CUT_VARIES);
            double fallen = FALLS.thrown(p);
            cut(pen, fallen, CUT_WIDE * RED_CLOSES.left(p), EffectLook.EXECUTION_GLOW);
            cut(pen, fallen, CUT_WIDE * 0.6 * PALE_CLOSES.left(p), EffectLook.EXECUTION_EDGE);
        });
    }

    /** The cut as far as it has {@code fallen}, a share of its length. */
    private static void cut(BlastPen pen, double fallen, double wide, EffectLook look) {
        if (wide > 0 && fallen > 0) {
            pen.fill(FlatShapes.sliver(0, -CUT_LONG / 2, 0, CUT_LONG * (fallen - 0.5), wide), look, 1);
        }
    }
}
