package td.ui.board;

import td.board.BoardGround;
import td.path.Point;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Hud;
import td.ui.render.WallPlan;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints a maze's walls into the ground's kept picture: low courses of dressed stone in the floor's own hue, the
 * cells no one walks any more, and what a fallen wall leaves.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WallPainter {

    /** In cells, as every length here is. */
    private static final double WALL_WIDTH = 0.13;
    private static final double KERB_WIDTH = 0.07;
    private static final double RISE = 0.1;
    private static final double KERB_RISE = 0.04;
    private static final double LIT_WIDTH = 0.03;
    private static final int RISE_LAYS = 5;

    /** How far the floor leans: a top and its lit edge toward the key light, a face toward the shadow. */
    private static final float WALL_LIT = 0.15f;
    private static final float KERB_LIT = 0.09f;
    private static final float EDGE_LIT = 0.2f;
    private static final float FACE_SHADED = 0.5f;
    private static final int CAST_LAYS = 4;
    private static final int CAST_ALPHA = 26;
    private static final float EDGE_IN_DARK = 0.45f;

    private static final Color DEAD = new Color(8, 9, 12, 150);

    /** How much of a fallen wall stands at each end of it. */
    private static final double STUB = 0.2;
    private static final int FOOTING_ALPHA = 60;
    private static final int STONES = 14;
    private static final Color LIGHT = new Color(0xF2C57A);
    private static final int LIGHT_LAYS = 4;
    private static final int LIGHT_ALPHA = 24;
    private static final double LIGHT_BEFORE = 0.9;
    private static final double LIGHT_BEYOND = 1.3;

    private WallPainter() {
    }

    /** A stone's tones under the level's light. */
    private record Stone(Color top, Color edge, Color face, Color cast) {

        static Stone of(BoardGround ground, float lit) {
            Color floor = new Color(ground.floorRgb());
            Color key = new Color(ground.light().keyRgb());
            Color shade = new Color(ground.light().shadowRgb());
            return new Stone(Hud.mix(floor, key, lit), Hud.mix(floor, key, lit + EDGE_LIT), Hud.mix(floor, shade, FACE_SHADED),
                    ColorAlpha.withAlpha(shade, CAST_ALPHA));
        }
    }

    static void paint(Graphics2D g2, GroundPainter.Layout layout) {
        WallPlan plan = layout.walls();
        if (plan.isNone()) {
            return;
        }
        int scale = layout.scale();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        for (WallPlan.Dead cell : plan.dead()) {
            dead(g2, cell, scale);
        }
        plan.gaps().forEach(gap -> light(g2, gap, scale));
        g2.setColor(ColorAlpha.withAlpha(Stone.of(layout.ground(), WALL_LIT).edge(), FOOTING_ALPHA));
        plan.gaps().forEach(gap -> g2.fill(footing(gap, scale)));
        course(g2, kerbs(plan, scale), KERB_RISE, scale, Stone.of(layout.ground(), KERB_LIT));
        Stone wall = Stone.of(layout.ground(), WALL_LIT);
        course(g2, walls(plan, scale), RISE, scale, wall);
        for (WallPlan.Gap gap : plan.gaps()) {
            for (int i = 0; i < STONES; i++) {
                course(g2, stone(gap, i, scale), RISE * (0.8 - 0.5 * i / STONES), scale, wall);
            }
        }
    }

    /** Dark all over, but fading out toward the cell still walked. */
    private static void dead(Graphics2D g2, WallPlan.Dead dead, int scale) {
        Point cell = dead.cell();
        g2.setPaint(dead.walked().<Paint>map(walked -> new GradientPaint(between(cell, walked, scale), ColorAlpha.withAlpha(DEAD, 0),
                between(cell, dead.further(), scale), DEAD)).orElse(DEAD));
        g2.fillRect(cell.x() * scale, cell.y() * scale, scale, scale);
    }

    private static Point2D between(Point cell, Point other, int scale) {
        return new Point2D.Double((cell.x() + other.x() + 1) / 2.0 * scale, (cell.y() + other.y() + 1) / 2.0 * scale);
    }

    /** The lit edges of its stones and what light lies there, over ground a boss's fight has darkened {@code share} of the way. */
    static void paintInDark(Graphics2D g2, GroundPainter.Layout layout, float share) {
        if (layout.walls().isNone() || share <= 0f) {
            return;
        }
        WallPlan plan = layout.walls();
        int scale = layout.scale();
        plan.gaps().forEach(gap -> light(g2, gap, scale));
        Color edge = Stone.of(layout.ground(), WALL_LIT).edge();
        g2.setColor(ColorAlpha.withAlpha(edge, Math.round(255 * share * EDGE_IN_DARK)));
        g2.fill(litEdge(kerbs(plan, scale), scale));
        g2.fill(litEdge(walls(plan, scale), scale));
        for (WallPlan.Gap gap : plan.gaps()) {
            for (int i = 0; i < STONES; i++) {
                g2.fill(litEdge(stone(gap, i, scale), scale));
            }
        }
    }

    /** One course of stone, seen from above and a little from the south. */
    private static void course(Graphics2D g2, Area top, double rise, int scale, Stone stone) {
        AffineTransform board = g2.getTransform();
        g2.setColor(stone.cast());
        for (int i = 1; i <= CAST_LAYS; i++) {
            double out = rise * scale * 1.2 * i / CAST_LAYS;
            g2.translate(out, rise * scale + out);
            g2.fill(top);
            g2.setTransform(board);
        }
        g2.setColor(stone.face());
        for (int i = RISE_LAYS; i > 0; i--) {
            g2.translate(0, rise * scale * i / RISE_LAYS);
            g2.fill(top);
            g2.setTransform(board);
        }
        g2.setColor(stone.top());
        g2.fill(top);
        g2.setColor(stone.edge());
        g2.fill(litEdge(top, scale));
    }

    /** Along the top and left sides of {@code top}, where the key light catches it. */
    private static Area litEdge(Area top, int scale) {
        Area edge = new Area(top);
        double in = scale * LIT_WIDTH;
        edge.subtract(top.createTransformedArea(AffineTransform.getTranslateInstance(in, in)));
        return edge;
    }

    private static Area kerbs(WallPlan plan, int scale) {
        Area area = new Area();
        plan.kerbs().forEach(run -> area.add(new Area(slab(run, KERB_WIDTH, scale))));
        return area;
    }

    private static Area walls(WallPlan plan, int scale) {
        Area area = new Area();
        plan.walls().forEach(run -> area.add(new Area(slab(run, WALL_WIDTH, scale))));
        for (WallPlan.Gap gap : plan.gaps()) {
            area.add(new Area(stub(gap, -1, scale)));
            area.add(new Area(stub(gap, 1, scale)));
        }
        return area;
    }

    private static Shape slab(WallPlan.Run run, double width, int scale) {
        return new Rectangle2D.Double((run.fromX() - width / 2) * scale, (run.fromY() - width / 2) * scale,
                (run.toX() - run.fromX() + width) * scale, (run.toY() - run.fromY() + width) * scale);
    }

    /** What is left of a fallen wall at one end of it, broken off ragged. */
    private static Shape stub(WallPlan.Gap gap, int end, int scale) {
        double half = WALL_WIDTH / 2;
        double broken = 0.5 - STUB;
        return placed(gap, scale, new double[][] {{-half, end * (0.5 + half)}, {half, end * (0.5 + half)},
                {half, end * (broken - 0.07)}, {half * 0.2, end * (broken + 0.05)}, {-half * 0.4, end * broken},
                {-half, end * (broken + 0.08)}});
    }

    /** The bare strip a fallen wall stood on. */
    private static Shape footing(WallPlan.Gap gap, int scale) {
        double half = WALL_WIDTH / 2;
        return placed(gap, scale, new double[][] {{-half, -0.5}, {half * 0.8, -0.5}, {half, -0.12}, {half * 0.6, 0.1}, {half, 0.5},
                {-half * 0.8, 0.5}, {-half, 0.16}, {-half * 0.7, -0.08}});
    }

    /** Stone {@code i} of a fallen wall: the farther thrown, the smaller. */
    private static Area stone(WallPlan.Gap gap, int i, int scale) {
        double far = (i + 0.5) / STONES;
        double side = i % 2 == 0 ? 1 : -1;
        double out = 0.12 + 1.05 * far * far + 0.1 * GroundPainter.jitter(i, 3);
        double along = side * (0.24 + 0.14 * GroundPainter.jitter(i, 7)) * (0.95 + 0.3 * far);
        double size = 0.125 - 0.09 * far + 0.02 * GroundPainter.jitter(i, 11);
        double turn = GroundPainter.jitter(i, 5) * Math.PI;
        double[][] corners = new double[4 + i % 2][];
        for (int c = 0; c < corners.length; c++) {
            double angle = turn + 2 * Math.PI * c / corners.length;
            double r = size * (0.85 + 0.2 * GroundPainter.jitter(i, c + 20));
            corners[c] = new double[] {out + Math.cos(angle) * r, along + Math.sin(angle) * r};
        }
        return new Area(placed(gap, scale, corners));
    }

    /** The light of the corridor beyond, lying through the gap over the floor. */
    private static void light(Graphics2D g2, WallPlan.Gap gap, int scale) {
        Color gone = ColorAlpha.withAlpha(LIGHT, 0);
        Color lit = ColorAlpha.withAlpha(LIGHT, LIGHT_ALPHA);
        Point2D middle = at(gap, scale, 0, 0);
        for (int lay = 0; lay < LIGHT_LAYS; lay++) {
            double near = 0.16 + 0.05 * lay;
            double far = 0.3 + 0.1 * lay;
            g2.setPaint(new GradientPaint(at(gap, scale, -LIGHT_BEFORE, 0), gone, middle, lit));
            g2.fill(placed(gap, scale, new double[][] {{-LIGHT_BEFORE, -near / 2}, {0, -near}, {0, near}, {-LIGHT_BEFORE, near / 2}}));
            g2.setPaint(new GradientPaint(middle, lit, at(gap, scale, LIGHT_BEYOND, 0), gone));
            g2.fill(placed(gap, scale, new double[][] {{0, -near}, {LIGHT_BEYOND, -far}, {LIGHT_BEYOND, far}, {0, near}}));
        }
    }

    /** {@code corners} in cells from where the wall stood: how far the way it was thrown, and how far along it. */
    private static Path2D placed(WallPlan.Gap gap, int scale, double[][] corners) {
        Path2D.Double shape = new Path2D.Double();
        for (double[] corner : corners) {
            Point2D at = at(gap, scale, corner[0], corner[1]);
            if (shape.getCurrentPoint() == null) {
                shape.moveTo(at.getX(), at.getY());
            } else {
                shape.lineTo(at.getX(), at.getY());
            }
        }
        shape.closePath();
        return shape;
    }

    private static Point2D at(WallPlan.Gap gap, int scale, double out, double along) {
        return new Point2D.Double((gap.x() + gap.throwX() * out - gap.throwY() * along) * scale,
                (gap.y() + gap.throwY() * out + gap.throwX() * along) * scale);
    }
}
