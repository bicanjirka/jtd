package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.TalosBossDraw;
import td.ui.render.TalosDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Paints Talos fallen: its dark body lying full length, and the ichor's track from its ankle to the wall it brought down. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TalosArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.TALOS);
    private static final float ICHOR_WIDTH = 0.07f;
    private static final float GLOW_WIDTH = 0.3f;

    private TalosArt() {
    }

    static void paintOf(Graphics2D g2, TalosBossDraw draw, int scale) {
        switch (draw) {
            case TalosDraw talos -> {
                if (talos.piece() == TalosDraw.Piece.BODY) {
                    paintBody(g2, talos);
                } else {
                    paintIchor(g2, talos, scale);
                }
            }
        }
    }

    /** From its feet at the origin along {@code +x}: two legs, the trunk, the arms at its sides, the crested head. */
    private static void paintBody(Graphics2D g2, TalosDraw body) {
        double share = body.share() * body.share();
        double l = body.size() * (0.3 + 0.7 * share);
        double w = body.size() * 0.2;
        AffineTransform board = g2.getTransform();
        g2.translate(body.x(), body.y());
        g2.rotate(body.facing());
        Color dark = LOOK.material().dark();
        Color lit = BeingPainter.mix(dark, LOOK.material().lit(), 0.35);
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.35 * share));
        g2.fill(new RoundRectangle2D.Double(0, -w * 0.75 + w * 0.25, l, w * 1.5, w, w));
        g2.setColor(dark);
        for (int side = -1; side <= 1; side += 2) {
            g2.fill(new RoundRectangle2D.Double(0, side * w * 0.3 - w * 0.17, l * 0.48, w * 0.34, w * 0.3, w * 0.3));
            g2.fill(new RoundRectangle2D.Double(l * 0.42, side * w * 0.62 - w * 0.12, l * 0.36, w * 0.24, w * 0.24, w * 0.24));
        }
        g2.fill(new RoundRectangle2D.Double(l * 0.42, -w * 0.45, l * 0.42, w * 0.9, w * 0.5, w * 0.5));
        g2.fill(new Ellipse2D.Double(l * 0.84, -w * 0.3, w * 0.6, w * 0.6));
        g2.setColor(lit);
        g2.fill(new RoundRectangle2D.Double(l * 0.44, -w * 0.45, l * 0.38, w * 0.22, w * 0.2, w * 0.2));
        g2.setColor(BeingPainter.mix(dark, LOOK.light(true), 0.35));
        Path2D.Double crest = new Path2D.Double();
        crest.moveTo(l * 0.9, -w * 0.08);
        crest.quadTo(l * 0.9 + w * 0.9, 0, l * 0.9 + w * 0.2, w * 0.5);
        g2.setStroke(new BasicStroke((float) (w * 0.14), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(crest);
        // The vein lies empty: a groove from the neck to the ankle.
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.55));
        g2.setStroke(new BasicStroke((float) (w * 0.08), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(l * 0.82, w * 0.1, l * 0.05, w * 0.3));
        g2.setTransform(board);
    }

    /** Along the seams of the flags: across, then down to the wall, as much as has run, glowing while hot. */
    private static void paintIchor(Graphics2D g2, TalosDraw ichor, int scale) {
        double across = Math.abs(ichor.toX() - ichor.x());
        double down = Math.abs(ichor.toY() - ichor.y());
        double run = (across + down) * ichor.share();
        Path2D.Float path = new Path2D.Float();
        path.moveTo(ichor.x(), ichor.y());
        double first = Math.min(run, across);
        path.lineTo(ichor.x() + Math.signum(ichor.toX() - ichor.x()) * first, ichor.y());
        if (run > across) {
            path.lineTo(ichor.toX(), ichor.y() + Math.signum(ichor.toY() - ichor.y()) * (run - across));
        }
        Color hot = LOOK.light(true);
        Color color = BeingPainter.mix(LOOK.material().dark(), hot, ichor.heat());
        Stroke stroke = g2.getStroke();
        if (ichor.heat() > 0.3f) {
            g2.setStroke(new BasicStroke(GLOW_WIDTH * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(EnemyEffects.faded(hot, 0.3 * ichor.heat()));
            g2.draw(path);
        }
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, ICHOR_WIDTH * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(color);
        g2.draw(path);
        g2.setStroke(stroke);
        if (ichor.share() < 1f && ichor.heat() > 0.3f) {
            double headX = run > across ? ichor.toX() : ichor.x() + Math.signum(ichor.toX() - ichor.x()) * first;
            double headY = run > across ? ichor.y() + Math.signum(ichor.toY() - ichor.y()) * (run - across) : ichor.y();
            Glows.paint(g2, headX, headY, 0.4 * scale, hot, 0.7);
        }
    }
}
