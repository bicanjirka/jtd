package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.StillPictures;
import td.ui.render.EnemyLook;
import td.ui.render.MarkerLook;
import td.ui.render.WardenAmberDraw;
import td.ui.render.WardenBossDraw;
import td.ui.render.WardenCombDraw;
import td.ui.render.WardenCordDraw;
import td.ui.render.WardenDropDraw;
import td.ui.render.WardenFlightDraw;
import td.ui.render.WardenThreadDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.util.Comparator;
import java.util.stream.IntStream;

/**
 * Paints the Warden's comb, the threads to her attendants, the cords of her feeders, the amber she sheds and the block
 * that closes over her. The comb, threads and cords are signals: flat, in one fixed
 * light, whatever the camera's angle.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WardenArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.WARDEN);
    private static final Color AMBER = LOOK.material().lit();
    private static final Color AMBER_EDGE = LOOK.material().dark();
    private static final Color FED = MarkerLooks.color(MarkerLook.BLEEDING);
    private static final Color HUSK = BeingPainter.mix(AMBER_EDGE, LOOK.dark(), 0.55);
    private static final Color SHINE = BeingPainter.mix(AMBER, Color.WHITE, 0.6);
    private static final Color WAX = LOOK.lastLight();
    private static final Color SPENT = BeingPainter.mix(AMBER_EDGE, LOOK.dark(), 0.5);
    /** Where each cell of the ring stands beside the one she lies on, in cell widths, clockwise from the top. */
    private static final double[][] CELLS = ring();
    private static final double SQRT3 = Math.sqrt(3);
    private static final float LINE_WIDTH = 0.035f;
    private static final float THREAD_WIDTH = 0.03f;
    private static final float BEAD = 0.13f;

    private WardenArt() {
    }

    static void paintOf(Graphics2D g2, WardenBossDraw draw, int scale) {
        switch (draw) {
            case WardenCombDraw comb -> StillPictures.paint(g2, comb, () -> reach(comb), g -> paintComb(g, comb));
            case WardenThreadDraw thread -> paintThread(g2, thread, scale);
            case WardenCordDraw cord -> paintCord(g2, cord, scale);
            case WardenAmberDraw block -> paintBlock(g2, block);
            case WardenDropDraw drop -> paintDrop(g2, drop);
            case WardenFlightDraw flight -> paintFlight(g2, flight);
        }
    }

    /** The cells of the rings round the middle one, ordered clockwise from straight up. */
    private static double[][] ring() {
        return IntStream.rangeClosed(-2, 2).boxed()
                .flatMap(q -> IntStream.rangeClosed(-2, 2).mapToObj(r -> new int[] {q, r}))
                .filter(c -> {
                    int far = Math.max(Math.abs(c[0]), Math.max(Math.abs(c[1]), Math.abs(c[0] + c[1])));
                    return far == 1 || far == 2;
                })
                .map(c -> new double[] {c[0] + c[1] / 2.0, Math.sqrt(3) / 2 * c[1]})
                .sorted(Comparator.comparingDouble(WardenArt::clockwise).thenComparingDouble(c -> Math.hypot(c[0], c[1])))
                .toArray(double[][]::new);
    }

    private static double clockwise(double[] at) {
        double turn = Math.atan2(at[0], -at[1]);
        return turn < -1e-9 ? turn + 2 * Math.PI : turn;
    }

    /** The box round {@code comb}: two rings of cells round the middle one, and the line round each. */
    private static Rectangle2D reach(WardenCombDraw comb) {
        double out = comb.cell() * 2.75;
        return new Rectangle2D.Double(comb.x() - out, comb.y() - out, out * 2, out * 2);
    }

    private static void paintComb(Graphics2D g2, WardenCombDraw comb) {
        float filledCells = comb.filled() * WardenCombDraw.CELLS;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, comb.cell() * 0.08f)));
        for (int i = 0; i < CELLS.length; i++) {
            double cx = comb.x() + CELLS[i][0] * comb.cell();
            double cy = comb.y() + CELLS[i][1] * comb.cell();
            Shape hex = FlatShapes.polygon(FlatShapes.hexagon(cx, cy, comb.cell() / SQRT3 * 0.9, Math.PI / 6, 1));
            float red = Math.clamp(comb.fed() - (CELLS.length - 1 - i), 0f, 1f);
            boolean fed = red > 0f;
            float full = fed ? red : Math.clamp(filledCells - i, 0f, 1f);
            Color fill = fed ? FED : AMBER;
            if (full > 0f) {
                g2.setColor(EnemyEffects.faded(BeingPainter.mix(fill, HUSK, comb.husk()), comb.alpha() * (0.35f + 0.6f * full)));
                g2.fill(hex);
            } else if (comb.stopped() || comb.husk() > 0f) {
                g2.setColor(EnemyEffects.faded(LOOK.dark(), comb.alpha() * 0.75f));
                g2.fill(hex);
            }
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(AMBER_EDGE, HUSK, comb.husk()), comb.alpha() * 0.9f));
            g2.draw(hex);
        }
        g2.setStroke(stroke);
    }

    private static void paintThread(Graphics2D g2, WardenThreadDraw thread, int scale) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, THREAD_WIDTH * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(WAX, thread.alpha()));
        g2.draw(new Line2D.Float(thread.fromX(), thread.fromY(), thread.toX(), thread.toY()));
        g2.setStroke(stroke);
    }

    /**
     * A cord sagging from the feeder to the shell with its beads running down it to her; a cut one gone dark, its free end
     * whipping back towards the feeder.
     */
    private static void paintCord(Graphics2D g2, WardenCordDraw cord, int scale) {
        double dx = cord.toX() - cord.fromX();
        double dy = cord.toY() - cord.fromY();
        double length = Math.hypot(dx, dy);
        if (length < 1) {
            return;
        }
        double reach = 1 - Easing.out(cord.cut());
        double whip = Math.sin(Math.PI * cord.cut()) * length * 0.3;
        double out = whip + cord.bow() * reach;
        double midX = cord.fromX() + dx * 0.5 * reach - dy / length * out;
        double midY = cord.fromY() + dy * 0.5 * reach + dx / length * out;
        double endX = cord.fromX() + dx * reach;
        double endY = cord.fromY() + dy * reach;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, LINE_WIDTH * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        boolean held = cord.cut() <= 0f;
        g2.setColor(EnemyEffects.faded(held ? AMBER : SPENT, (held ? 0.85f : 0.9f * (1f - cord.cut())) * cord.alpha()));
        g2.draw(new QuadCurve2D.Double(cord.fromX(), cord.fromY(), midX, midY, endX, endY));
        g2.setStroke(stroke);
        if (!held) {
            return;
        }
        int beads = Math.clamp(Math.round(length / (0.3 * scale)), 3, WardenCordDraw.BEADS);
        double r = BEAD * scale;
        for (int i = 0; i < beads; i++) {
            double t = (i + cord.flow()) / beads;
            double u = 1 - t;
            double bx = u * u * cord.fromX() + 2 * u * t * midX + t * t * endX;
            double by = u * u * cord.fromY() + 2 * u * t * midY + t * t * endY;
            g2.setColor(EnemyEffects.faded(i == beads - 1 ? SHINE : AMBER, cord.alpha() * (0.5f + 0.5f * (float) t)));
            g2.fill(new Ellipse2D.Double(bx - r, by - r, 2 * r, 2 * r));
        }
    }

    /** A tall six-sided block of amber welling up from her foot, her curled shape dark inside, lit from behind. */
    private static void paintBlock(Graphics2D g2, WardenAmberDraw block) {
        double w = block.size();
        double risen = Easing.out(block.share());
        double h = w * 1.7 * risen;
        if (h <= 0) {
            return;
        }
        double x = block.x();
        double y = block.y() + w * 0.12;
        Path2D.Double front = FlatShapes.polygon(new double[] {x - w * 0.5, y - w * 0.1}, new double[] {x - w * 0.5, y - h},
                new double[] {x - w * 0.22, y - h - w * 0.16}, new double[] {x + w * 0.22, y - h - w * 0.16},
                new double[] {x + w * 0.5, y - h}, new double[] {x + w * 0.5, y - w * 0.1}, new double[] {x, y});
        g2.setColor(EnemyEffects.faded(AMBER_EDGE, 0.92 * block.alpha()));
        g2.fill(front);
        Shape clip = g2.getClip();
        g2.clip(front);
        Glows.paint(g2, x, y - h * 0.55, w * 0.9, AMBER, 0.95 * block.alpha());
        Glows.paint(g2, x - w * 0.1, y - h * 0.6, w * 0.45, LOOK.light(false), 0.5 * block.alpha() * risen);
        // Her shape shows once the amber has risen over her.
        float shape = (float) Math.clamp((risen - 0.5) * 2, 0, 1);
        g2.setColor(EnemyEffects.faded(LOOK.dark(), 0.8 * shape * block.alpha()));
        double mid = y - w * 0.55;
        g2.fill(new Ellipse2D.Double(x - w * 0.26, mid - w * 0.17, w * 0.44, w * 0.34));
        g2.fill(new Ellipse2D.Double(x + w * 0.08, mid - w * 0.3, w * 0.24, w * 0.24));
        g2.fill(new Ellipse2D.Double(x - w * 0.36, mid - w * 0.02, w * 0.22, w * 0.18));
        g2.setClip(clip);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, (float) w * 0.035f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(SHINE, 0.75 * block.alpha()));
        g2.draw(new Line2D.Double(x - w * 0.22, y - h - w * 0.16, x + w * 0.22, y - h - w * 0.16));
        g2.draw(new Line2D.Double(x - w * 0.36, y - h + w * 0.05, x - w * 0.36, y - h * 0.4));
        g2.setColor(EnemyEffects.faded(AMBER_EDGE, block.alpha()));
        g2.draw(front);
        g2.setStroke(stroke);
    }

    /**
     * A tapering streak of wax from the tail to the flying attendant, its brighter core shorter, and two wing blades over its
     * back, beating as it goes.
     */
    private static void paintFlight(Graphics2D g2, WardenFlightDraw flight) {
        double dx = flight.toX() - flight.fromX();
        double dy = flight.toY() - flight.fromY();
        double length = Math.hypot(dx, dy);
        double cell = flight.cell();
        if (length >= 1) {
            double sideX = -dy / length;
            double sideY = dx / length;
            double wide = 0.17 * cell;
            g2.setColor(EnemyEffects.faded(WAX, 0.4 * flight.alpha()));
            g2.fill(FlatShapes.polygon(new double[] {flight.fromX(), flight.fromY()},
                    new double[] {flight.toX() + sideX * wide, flight.toY() + sideY * wide},
                    new double[] {flight.toX() - sideX * wide, flight.toY() - sideY * wide}));
            double coreX = flight.toX() - dx * 0.55;
            double coreY = flight.toY() - dy * 0.55;
            g2.setColor(EnemyEffects.faded(SHINE, 0.55 * flight.alpha()));
            g2.fill(FlatShapes.polygon(new double[] {coreX, coreY},
                    new double[] {flight.toX() + sideX * wide * 0.4, flight.toY() + sideY * wide * 0.4},
                    new double[] {flight.toX() - sideX * wide * 0.4, flight.toY() - sideY * wide * 0.4}));
        }
        double flap = Math.sin(2 * Math.PI * flight.beat()) * 0.6;
        double rootX = flight.toX();
        double rootY = flight.toY() - 0.38 * cell;
        double span = 0.42 * cell;
        double root = 0.08 * cell;
        g2.setColor(EnemyEffects.faded(SHINE, 0.85 * flight.alpha()));
        for (int side = -1; side <= 1; side += 2) {
            double tipX = rootX + side * span * Math.cos(flap);
            double tipY = rootY - span * Math.sin(flap) * 0.7;
            g2.fill(FlatShapes.polygon(new double[] {rootX, rootY - root}, new double[] {tipX, tipY - root * 0.5},
                    new double[] {tipX - side * root, tipY + root}, new double[] {rootX, rootY + root}));
        }
    }

    private static void paintDrop(Graphics2D g2, WardenDropDraw drop) {
        double s = drop.size();
        g2.setColor(EnemyEffects.faded(AMBER, 0.85 * drop.alpha()));
        g2.fill(new Ellipse2D.Double(drop.x() - s * 0.5, drop.y() - s * 0.35, s, s * 0.7));
        g2.setColor(EnemyEffects.faded(SHINE, drop.alpha()));
        g2.fill(new Ellipse2D.Double(drop.x() - s * 0.25, drop.y() - s * 0.25, s * 0.3, s * 0.2));
    }
}
