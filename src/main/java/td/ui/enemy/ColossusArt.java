package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Glows;
import td.ui.render.ColossusBossDraw;
import td.ui.render.ColossusDraw;
import td.ui.render.ColossusHeatDraw;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Paints the Iron Colossus's fight: the rim on the plate of the crossing ahead, flat and of one weight; the heat run
 * toward the exit its squad will run for; the wedge of its core's light down the crossing lane; the lower shell it leaves
 * standing, cold iron whose seams cool from orange to dark; and the slag its core drops behind it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ColossusArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.COLOSSUS);
    private static final BossLook CORE = BossLooks.of(EnemyLook.MOLTEN_CORE);
    private static final float RING_WIDTH = 0.055f;
    private static final float HEAT_WIDTH = 0.14f;
    /** How wide the wedge spreads at its far end, beside its length. */
    private static final double WEDGE_SPREAD = 0.24;

    private ColossusArt() {
    }

    static void paintOf(Graphics2D g2, ColossusBossDraw draw, int scale) {
        switch (draw) {
            case ColossusDraw colossus -> {
                switch (colossus.piece()) {
                    case RING -> paintRing(g2, colossus, scale);
                    case WEDGE -> paintWedge(g2, colossus);
                    case SHELL -> paintShell(g2, colossus, scale);
                    case SLAG -> paintSlag(g2, colossus);
                }
            }
            case ColossusHeatDraw heat -> paintHeat(g2, heat, scale);
        }
    }

    /**
     * Heat run along the lane from the crossing, as far as it has reached, brighter the nearer the stop: a wide furnace
     * line with a white-hot thread in it, and once it reaches the exit, the exit glowing.
     */
    private static void paintHeat(Graphics2D g2, ColossusHeatDraw heat, int scale) {
        List<Vec2> points = heat.line();
        double reach = heat.reach() * (points.size() - 1);
        int whole = (int) reach;
        Path2D.Float line = new Path2D.Float();
        line.moveTo(points.getFirst().x(), points.getFirst().y());
        for (int i = 1; i <= whole && i < points.size(); i++) {
            line.lineTo(points.get(i).x(), points.get(i).y());
        }
        double part = reach - whole;
        if (whole + 1 < points.size() && part > 0) {
            Vec2 from = points.get(whole);
            Vec2 to = points.get(whole + 1);
            line.lineTo(from.x() + (to.x() - from.x()) * part, from.y() + (to.y() - from.y()) * part);
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, HEAT_WIDTH * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(LOOK.light(false), 0.45 * heat.heat()));
        g2.draw(line);
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, HEAT_WIDTH * 0.3f * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(LOOK.light(true), 0.6 * heat.heat()));
        g2.draw(line);
        g2.setStroke(stroke);
        if (heat.reach() >= 1f) {
            Vec2 exit = points.getLast();
            Glows.paint(g2, exit.x(), exit.y(), heat.glow() / 2, LOOK.light(false), 0.7 * heat.heat());
        }
    }

    /** A drop of slag on the ground, glowing core colour while fresh and cooling to dark crust. */
    private static void paintSlag(Graphics2D g2, ColossusDraw drop) {
        float r = drop.size() / 2;
        g2.setColor(BeingPainter.mix(CORE.material().dark(), CORE.light(false), drop.heat()));
        g2.fill(new Ellipse2D.Float(drop.x() - r, drop.y() - r * 0.7f, 2 * r, 1.4f * r));
        if (drop.heat() > 0.5f) {
            float hot = r * 0.45f;
            g2.setColor(EnemyEffects.faded(CORE.light(true), drop.heat()));
            g2.fill(new Ellipse2D.Float(drop.x() - hot, drop.y() - hot * 0.7f, 2 * hot, 1.4f * hot));
        }
    }

    /** Where it would give way now: orange, white once it is emptied. */
    private static void paintRing(Graphics2D g2, ColossusDraw ring, int scale) {
        Color color = BeingPainter.mix(LOOK.light(false), LOOK.light(true), ring.share());
        Stroke stroke = g2.getStroke();
        float r = ring.size();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, RING_WIDTH * scale)));
        g2.setColor(EnemyEffects.faded(color, ring.heat()));
        g2.draw(new Ellipse2D.Float(ring.x() - r, ring.y() - r, r * 2, r * 2));
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, RING_WIDTH * 0.6f * scale)));
        g2.setColor(EnemyEffects.faded(color, ring.heat() * 0.35));
        float inner = r * 0.55f;
        g2.draw(new Ellipse2D.Float(ring.x() - inner, ring.y() - inner, inner * 2, inner * 2));
        g2.setStroke(stroke);
    }

    /** One flat wedge from its point at the crossing up the lane, and a narrower, brighter one inside it. */
    private static void paintWedge(Graphics2D g2, ColossusDraw wedge) {
        AffineTransform board = g2.getTransform();
        g2.translate(wedge.x(), wedge.y());
        g2.rotate(wedge.facing());
        double length = wedge.size() * (0.55 + 0.45 * wedge.share());
        g2.setColor(EnemyEffects.faded(CORE.light(false), 0.3 * wedge.share()));
        g2.fill(wedgeOf(length, length * WEDGE_SPREAD));
        g2.setColor(EnemyEffects.faded(CORE.light(true), 0.3 * wedge.share()));
        g2.fill(wedgeOf(length * 0.75, length * WEDGE_SPREAD * 0.35));
        g2.setTransform(board);
    }

    private static Path2D.Double wedgeOf(double length, double spread) {
        Path2D.Double wedge = new Path2D.Double();
        wedge.moveTo(0, 0);
        wedge.lineTo(length, -spread);
        wedge.lineTo(length, spread);
        wedge.closePath();
        return wedge;
    }

    /**
     * Facing {@code +x} along the lane it walked: two legs set wide astride the crossing, the hip plate between them, its
     * seams glowing while it is hot; it stands taller the first moment and settles as it bursts.
     */
    private static void paintShell(Graphics2D g2, ColossusDraw shell, int scale) {
        AffineTransform board = g2.getTransform();
        g2.translate(shell.x(), shell.y());
        g2.rotate(shell.facing());
        double w = shell.size();
        double leg = w * 0.24;
        double settle = 1 - 0.12 * shell.share();
        Color dark = LOOK.material().dark();
        Color lit = BeingPainter.mix(dark, LOOK.material().lit(), 0.4);
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.35));
        g2.fill(new Ellipse2D.Double(-w * 0.4, -w * 0.55, w * 0.8, w * 1.1));
        for (int side = -1; side <= 1; side += 2) {
            double y = side * w * 0.36 - leg / 2;
            g2.setColor(dark);
            g2.fill(new Rectangle2D.Double(-leg * 0.6, y, leg * 1.2 * settle, leg));
            g2.setColor(lit);
            g2.fill(new Rectangle2D.Double(-leg * 0.6, y, leg * 1.2 * settle, leg * 0.25));
        }
        g2.setColor(dark);
        Path2D.Double hip = new Path2D.Double();
        hip.moveTo(-leg * 0.5, -w * 0.3);
        hip.lineTo(leg * 0.5, -w * 0.24);
        hip.lineTo(leg * 0.5, w * 0.24);
        hip.lineTo(-leg * 0.5, w * 0.3);
        hip.closePath();
        g2.fill(hip);
        if (shell.heat() > 0f) {
            Color hot = BeingPainter.mix(dark, LOOK.light(false), shell.heat());
            Stroke stroke = g2.getStroke();
            g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.04f * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(hot);
            g2.draw(new Line2D.Double(0, -w * 0.26, 0, w * 0.26));
            for (int side = -1; side <= 1; side += 2) {
                g2.draw(new Line2D.Double(-leg * 0.4, side * w * 0.36, leg * 0.5 * settle, side * w * 0.33));
            }
            g2.setStroke(stroke);
            Glows.paint(g2, 0, 0, w * 0.55, LOOK.light(false), 0.45 * shell.heat());
        }
        g2.setTransform(board);
    }
}
