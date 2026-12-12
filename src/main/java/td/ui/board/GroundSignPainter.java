package td.ui.board;

import td.board.BoardGround;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.GroundSignDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Paints the marks a level's sign lays in its ground, once, into the ground's kept picture. They are made of the ground's
 * own tones, its floor sunk toward black or its motif lifted toward its light, so a sign reads as part of the floor and
 * never as a signal over it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundSignPainter {

    /** How far a seam zigzags off its course, as a share of the step between its points, and how wide it is in cells. */
    private static final double SEAM_JAG = 0.4;
    private static final double SEAM_CELLS = 0.035;
    private static final int STAR_RAYS = 7;
    /** How wide the fan of soot opens, in degrees. */
    private static final double SOOT_OPENS = 74;
    private static final double PLATE_CELLS = 0.86;
    private static final int HUSKS = 3;
    private static final int HOUR_MARKS = 4;

    private GroundSignPainter() {
    }

    /** Paints {@code signs} on {@code ground}'s floor, {@code scale} pixels a cell. */
    static void paint(Graphics2D g2, List<GroundSignDraw> signs, BoardGround ground, int scale) {
        if (signs.isEmpty()) {
            return;
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Stroke stroke = g2.getStroke();
        Tones tones = Tones.of(ground);
        for (GroundSignDraw sign : signs) {
            switch (sign) {
                case GroundSignDraw.Seam seam -> paintSeam(g2, seam, tones);
                case GroundSignDraw.Star star -> paintStar(g2, star, tones, scale);
                case GroundSignDraw.Soot soot -> paintSoot(g2, soot, tones, scale);
                case GroundSignDraw.Husks husks -> paintHusks(g2, husks, tones, scale);
                case GroundSignDraw.Sand sand -> paintSand(g2, sand, tones, scale);
                case GroundSignDraw.StandMark mark -> paintStandMark(g2, mark, tones, scale);
            }
        }
        g2.setStroke(stroke);
    }

    /** The ground's own tones a sign is made of. */
    private record Tones(Color deep, Color pale, Color sand) {

        static Tones of(BoardGround ground) {
            int key = ground.light().keyRgb();
            return new Tones(new Color(mix(ground.floorRgb(), 0x000000, 0.68)), new Color(mix(ground.motifRgb(), key, 0.35)),
                    new Color(mix(ground.motifRgb(), key, 0.45)));
        }
    }

    /** Unlit, through the same points the Monolith's seam tears along, so it lies where the torn one will. */
    private static void paintSeam(Graphics2D g2, GroundSignDraw.Seam seam, Tones tones) {
        ArcLengthPath course = seam.course();
        double step = GroundSignDraw.Seam.STEP_CELLS * seam.cell();
        Path2D.Double line = new Path2D.Double();
        int points = (int) Math.ceil(course.totalLength() / step);
        for (int i = 0; i <= points; i++) {
            PathPose pose = course.poseAt(Math.min(course.totalLength(), i * step));
            double aside = (Noise.of(i) - 0.5) * 2 * SEAM_JAG * step;
            double x = pose.position().x() - Math.sin(pose.facingRadians()) * aside;
            double y = pose.position().y() + Math.cos(pose.facingRadians()) * aside;
            if (i == 0) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
        }
        g2.setStroke(new BasicStroke((float) (SEAM_CELLS * seam.cell()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(faded(tones.deep(), 0.85));
        g2.draw(line);
    }

    /** Thin rays of uneven length, as a strike leaves on stone. */
    private static void paintStar(Graphics2D g2, GroundSignDraw.Star star, Tones tones, int scale) {
        g2.setColor(faded(tones.pale(), 0.65));
        for (int i = 0; i < STAR_RAYS; i++) {
            double angle = i * 2 * Math.PI / STAR_RAYS + (Noise.of(star.seed(), i) - 0.5) * 0.6;
            double length = star.reach() * (0.4 + 0.6 * Noise.of(star.seed() + 31, i));
            g2.fill(FlatShapes.sliver(star.x(), star.y(), star.x() + Math.cos(angle) * length, star.y() + Math.sin(angle) * length,
                    scale * 0.055));
        }
        double dot = scale * 0.05;
        g2.fill(new Ellipse2D.Double(star.x() - dot, star.y() - dot, 2 * dot, 2 * dot));
    }

    /** Soot fanned both ways along the lane that cuts there, and over it a riveted iron plate set square to that lane. */
    private static void paintSoot(Graphics2D g2, GroundSignDraw.Soot soot, Tones tones, int scale) {
        double reach = soot.reach();
        for (int way = 0; way < 2; way++) {
            double facing = soot.facing() + way * Math.PI;
            double degrees = -Math.toDegrees(facing);
            Shape fan = new Arc2D.Double(soot.x() - reach, soot.y() - reach, 2 * reach, 2 * reach, degrees - SOOT_OPENS / 2, SOOT_OPENS,
                    Arc2D.PIE);
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(soot.x(), soot.y()), (float) reach, new float[] {0f, 0.35f, 1f},
                    new Color[] {faded(tones.deep(), 0.45), faded(tones.deep(), 0.28), faded(tones.deep(), 0f)},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g2.fill(fan);
            g2.setPaint(faded(tones.deep(), 0.3));
            for (int i = 0; i < 3; i++) {
                double angle = facing + Math.toRadians((Noise.of(soot.seed() + way * 13, i) - 0.5) * SOOT_OPENS * 0.8);
                double length = reach * (0.55 + 0.3 * Noise.of(soot.seed() + 7 + way * 13, i));
                g2.fill(FlatShapes.sliver(soot.x(), soot.y(), soot.x() + Math.cos(angle) * length, soot.y() + Math.sin(angle) * length,
                        scale * 0.09));
            }
        }
        paintPlate(g2, soot, tones, scale);
    }

    /** A square of dark iron, scorched at its middle, a rivet at each corner and a seam across it the way the lane runs. */
    private static void paintPlate(Graphics2D g2, GroundSignDraw.Soot soot, Tones tones, int scale) {
        AffineTransform board = g2.getTransform();
        g2.translate(soot.x(), soot.y());
        g2.rotate(soot.facing());
        double half = scale * PLATE_CELLS / 2;
        double round = half * 0.35;
        g2.setPaint(faded(tones.deep(), 0.6));
        g2.fill(new RoundRectangle2D.Double(-half, -half, 2 * half, 2 * half, round, round));
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (scale * 0.035)));
        g2.setPaint(faded(tones.pale(), 0.32));
        g2.draw(new RoundRectangle2D.Double(-half, -half, 2 * half, 2 * half, round, round));
        g2.draw(new Line2D.Double(-half * 0.8, 0, half * 0.8, 0));
        g2.setStroke(stroke);
        double rivet = scale * 0.045;
        g2.setPaint(faded(tones.pale(), 0.5));
        for (int corner = 0; corner < 4; corner++) {
            double rx = (corner % 2 == 0 ? -1 : 1) * half * 0.68;
            double ry = (corner < 2 ? -1 : 1) * half * 0.68;
            g2.fill(new Ellipse2D.Double(rx - rivet, ry - rivet, 2 * rivet, 2 * rivet));
        }
        double scorch = half * 0.45;
        g2.setPaint(faded(tones.deep(), 0.6));
        g2.fill(new Ellipse2D.Double(-scorch, -scorch * 0.8, 2 * scorch, 1.6 * scorch));
        g2.setTransform(board);
    }

    /** Emptied cells of the comb the ground is laid in, dark inside, their walls broken. */
    private static void paintHusks(Graphics2D g2, GroundSignDraw.Husks husks, Tones tones, int scale) {
        double r = scale * 0.5;
        double stepX = r * 1.5;
        double stepY = Math.sqrt(3) * r;
        int column = (int) Math.round(husks.x() / stepX);
        g2.setStroke(new BasicStroke((float) (scale * 0.05), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int[][] cluster = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}};
        for (int i = 0; i < HUSKS; i++) {
            int c = column + cluster[(i + husks.seed()) % cluster.length][0];
            double offset = Math.floorMod(c, 2) == 0 ? 0 : stepY / 2;
            int row = (int) Math.round((husks.y() - offset) / stepY) + cluster[(i + husks.seed()) % cluster.length][1];
            double cx = c * stepX;
            double cy = row * stepY + offset;
            g2.setColor(faded(tones.deep(), 0.34));
            g2.fill(hexagon(cx, cy, husks.reach(), 0, 6));
            g2.setColor(faded(tones.pale(), 0.5));
            int from = (int) Math.floor(Noise.of(husks.seed() * 5 + i) * 6);
            g2.draw(hexagon(cx, cy, husks.reach(), from, 4));
        }
    }

    /** The corners of a flat-topped hexagon {@code r} across, {@code edges} of its edges from corner {@code from}. */
    private static Path2D.Double hexagon(double cx, double cy, double r, int from, int edges) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i <= edges; i++) {
            double angle = Math.PI / 3 * (from + i);
            double x = cx + Math.cos(angle) * r;
            double y = cy + Math.sin(angle) * r;
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        if (edges == 6) {
            p.closePath();
        }
        return p;
    }

    /** A low heap just past the waist and the fine thread of sand that falls onto it. */
    private static void paintSand(Graphics2D g2, GroundSignDraw.Sand sand, Tones tones, int scale) {
        double wide = sand.reach() * (0.35 + 0.65 * sand.heap());
        double high = wide * 0.3;
        double foot = sand.y() + scale * 0.32;
        Path2D.Double heap = new Path2D.Double();
        heap.moveTo(sand.x() - wide / 2, foot);
        heap.curveTo(sand.x() - wide * 0.2, foot - high * 0.2, sand.x() - wide * 0.12, foot - high, sand.x(), foot - high);
        heap.curveTo(sand.x() + wide * 0.12, foot - high, sand.x() + wide * 0.2, foot - high * 0.2, sand.x() + wide / 2, foot);
        heap.closePath();
        g2.setColor(faded(tones.sand(), 0.6));
        g2.fill(heap);
        g2.setStroke(new BasicStroke((float) (scale * 0.03), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(faded(tones.sand(), 0.7));
        g2.draw(new Line2D.Double(sand.x(), sand.y() - scale * 1.1, sand.x(), foot - high));
    }

    /** A sunk disc rimmed in the sand's tone, with the four hour marks of a dial set in its rim. */
    private static void paintStandMark(Graphics2D g2, GroundSignDraw.StandMark mark, Tones tones, int scale) {
        double r = mark.reach() / 2;
        g2.setColor(faded(tones.deep(), 0.45));
        g2.fill(new Ellipse2D.Double(mark.x() - r, mark.y() - r, 2 * r, 2 * r));
        g2.setStroke(new BasicStroke((float) (scale * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(faded(tones.sand(), 0.7));
        g2.draw(new Ellipse2D.Double(mark.x() - r, mark.y() - r, 2 * r, 2 * r));
        for (int hour = 0; hour < HOUR_MARKS; hour++) {
            double angle = hour * 2 * Math.PI / HOUR_MARKS;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            g2.draw(new Line2D.Double(mark.x() + cos * r * 0.55, mark.y() + sin * r * 0.55, mark.x() + cos * r * 0.85,
                    mark.y() + sin * r * 0.85));
        }
        double pin = scale * 0.045;
        g2.fill(new Ellipse2D.Double(mark.x() - pin, mark.y() - pin, 2 * pin, 2 * pin));
    }

    private static Color faded(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(Math.clamp(alpha, 0, 1) * 255));
    }

    private static int mix(int from, int to, double share) {
        int r = (int) Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * share);
        int g = (int) Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * share);
        int b = (int) Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * share);
        return r << 16 | g << 8 | b;
    }
}
