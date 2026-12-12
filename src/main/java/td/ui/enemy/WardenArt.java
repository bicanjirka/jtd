package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.render.EnemyLook;
import td.ui.render.MarkerLook;
import td.ui.render.WardenAmberDraw;
import td.ui.render.WardenBossDraw;
import td.ui.render.WardenCombDraw;
import td.ui.render.WardenDropDraw;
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
import java.util.Comparator;
import java.util.stream.IntStream;

/**
 * Paints the Warden's comb, the threads her feeders spin, the cracks of her shell, the amber she sheds and the block that
 * closes over her. The comb is a signal: flat, in one fixed light, whatever the camera's angle.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WardenArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.WARDEN);
    private static final Color AMBER = LOOK.material().lit();
    private static final Color AMBER_EDGE = LOOK.material().dark();
    private static final Color FED = MarkerLooks.color(MarkerLook.BLEEDING);
    private static final Color HUSK = BeingPainter.mix(AMBER_EDGE, LOOK.dark(), 0.55);
    private static final Color SHINE = BeingPainter.mix(AMBER, Color.WHITE, 0.6);
    /** Where each cell of the ring stands beside the one she lies on, in cell widths, clockwise from the top. */
    private static final double[][] CELLS = ring();
    private static final double SQRT3 = Math.sqrt(3);
    /** The cracks run out from the middle at these turns, the first ones first. */
    private static final double[] CRACK_TURNS = {0.3, 2.4, 4.3, 1.3, 3.5, 5.4, 0.8, 2.9, 4.9};
    private static final float GLOW_WIDTH = 0.16f;
    private static final float LINE_WIDTH = 0.035f;

    private WardenArt() {
    }

    static void paintOf(Graphics2D g2, WardenBossDraw draw, int scale) {
        switch (draw) {
            case WardenCombDraw comb -> paintComb(g2, comb);
            case WardenThreadDraw thread -> paintThread(g2, thread, scale);
            case WardenAmberDraw amber -> {
                if (amber.piece() == WardenAmberDraw.Piece.CRACKS) {
                    paintCracks(g2, amber, scale);
                } else {
                    paintBlock(g2, amber);
                }
            }
            case WardenDropDraw drop -> paintDrop(g2, drop);
        }
    }

    /** The cells of the two rings round the middle one, ordered clockwise from straight up. */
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

    private static void paintComb(Graphics2D g2, WardenCombDraw comb) {
        float filledCells = comb.filled() * WardenCombDraw.CELLS;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, comb.cell() * 0.08f)));
        for (int i = 0; i < CELLS.length; i++) {
            double cx = comb.x() + CELLS[i][0] * comb.cell();
            double cy = comb.y() + CELLS[i][1] * comb.cell();
            Shape hex = hexagon(cx, cy, comb.cell() / SQRT3 * 0.9);
            boolean fed = i >= CELLS.length - comb.fed();
            float full = fed ? 1f : Math.clamp(filledCells - i, 0f, 1f);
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

    private static Path2D.Double hexagon(double x, double y, double r) {
        double[][] corners = new double[6][];
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + Math.PI / 6;
            corners[i] = new double[] {x + r * Math.cos(a), y + r * Math.sin(a)};
        }
        return FlatShapes.polygon(corners);
    }

    private static void paintThread(Graphics2D g2, WardenThreadDraw thread, int scale) {
        Line2D.Float line = new Line2D.Float(thread.fromX(), thread.fromY(), thread.toX(), thread.toY());
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(GLOW_WIDTH * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(AMBER, 0.3f * thread.strength()));
        g2.draw(line);
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, LINE_WIDTH * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(SHINE, thread.strength()));
        g2.draw(line);
        g2.setStroke(stroke);
    }

    /** Cracks running out from the middle, more and longer the more the shell has cracked. */
    private static void paintCracks(Graphics2D g2, WardenAmberDraw cracks, int scale) {
        int count = Math.max(3, Math.round(cracks.share() * CRACK_TURNS.length));
        double reach = cracks.size() * (0.55 + 0.45 * cracks.share());
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < count; i++) {
            double turn = CRACK_TURNS[i];
            double from = cracks.size() * 0.12;
            path.moveTo(cracks.x() + Math.cos(turn) * from, cracks.y() + Math.sin(turn) * from);
            for (int step = 1; step <= 3; step++) {
                double out = from + (reach - from) * step / 3;
                double kink = turn + (step % 2 == 0 ? 0.22 : -0.18);
                path.lineTo(cracks.x() + Math.cos(kink) * out, cracks.y() + Math.sin(kink) * out);
            }
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.06f * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(AMBER_EDGE, 0.7f * cracks.alpha()));
        g2.draw(path);
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.025f * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(SHINE, cracks.alpha()));
        g2.draw(path);
        g2.setStroke(stroke);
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

    private static void paintDrop(Graphics2D g2, WardenDropDraw drop) {
        double s = drop.size();
        g2.setColor(EnemyEffects.faded(AMBER, 0.85 * drop.alpha()));
        g2.fill(new Ellipse2D.Double(drop.x() - s * 0.5, drop.y() - s * 0.35, s, s * 0.7));
        g2.setColor(EnemyEffects.faded(SHINE, drop.alpha()));
        g2.fill(new Ellipse2D.Double(drop.x() - s * 0.25, drop.y() - s * 0.25, s * 0.3, s * 0.2));
    }
}
