package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.TalosBossDraw;
import td.ui.render.TalosDraw;
import td.ui.render.TalosShellDraw;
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

/** Paints Talos fallen: kneeling as a statue that cools, the nail out of its ankle, and its shell thrown over the maze. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TalosArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.TALOS);
    /** How high the shell flies at the top of its arc, beside how wide it is. */
    private static final double ARC = 4.5;
    private static final double SPINS = 0.75;

    private TalosArt() {
    }

    static void paintOf(Graphics2D g2, TalosBossDraw draw, int scale) {
        switch (draw) {
            case TalosDraw statue -> paintStatue(g2, statue);
            case TalosShellDraw shell -> paintShell(g2, shell);
        }
    }

    /** Seen from above round its feet at the origin, facing {@code +x}: folded legs, the trunk, hanging arms, the bowed head. */
    private static void paintStatue(Graphics2D g2, TalosDraw statue) {
        double s = statue.size();
        double knelt = statue.knelt();
        AffineTransform board = g2.getTransform();
        g2.translate(statue.x(), statue.y());
        g2.rotate(statue.facing());
        Color dark = BeingPainter.mix(LOOK.material().dark(), LOOK.light(true), 0.35 * statue.heat());
        Color lit = BeingPainter.mix(dark, LOOK.material().lit(), 0.3 + 0.2 * statue.heat());
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.35));
        g2.fill(new Ellipse2D.Double(-s * 0.42, -s * 0.36, s * 0.84, s * 0.72));
        g2.setColor(dark);
        for (int side = -1; side <= 1; side += 2) {
            double back = s * (0.12 + 0.24 * knelt);
            g2.fill(new RoundRectangle2D.Double(-back, side * s * 0.13 - s * 0.08, back + s * 0.08, s * 0.16, s * 0.12, s * 0.12));
            g2.fill(new RoundRectangle2D.Double(s * 0.02, side * s * 0.3 - s * 0.06, s * 0.3, s * 0.12, s * 0.12, s * 0.12));
        }
        g2.fill(new RoundRectangle2D.Double(-s * 0.12, -s * 0.24, s * 0.3, s * 0.48, s * 0.22, s * 0.22));
        double head = s * (0.1 + 0.08 * knelt);
        g2.fill(new Ellipse2D.Double(head, -s * 0.11, s * 0.22, s * 0.22));
        g2.setColor(lit);
        g2.fill(new RoundRectangle2D.Double(-s * 0.1, -s * 0.24, s * 0.26, s * 0.1, s * 0.08, s * 0.08));
        Stroke stroke = g2.getStroke();
        g2.setColor(BeingPainter.mix(dark, LOOK.light(true), 0.3));
        Path2D.Double crest = new Path2D.Double();
        crest.moveTo(head + s * 0.16, -s * 0.02);
        crest.quadTo(head - s * 0.05, s * 0.02, head - s * 0.12, s * 0.12);
        g2.setStroke(new BasicStroke((float) (s * 0.06), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(crest);
        // The vein down its front: lit while it still holds ichor, a dark groove once drained.
        Line2D.Double vein = new Line2D.Double(s * 0.15, -s * 0.02, -s * 0.1, s * 0.12);
        g2.setStroke(new BasicStroke((float) (s * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(BeingPainter.mix(EnemyEffects.faded(Color.BLACK, 0.6), LOOK.light(true), statue.vein()));
        g2.draw(vein);
        g2.setStroke(stroke);
        if (statue.vein() > 0f) {
            Glows.paint(g2, s * 0.02, s * 0.05, s * 0.35, LOOK.light(true), 0.5 * statue.vein());
        }
        double flown = statue.nail();
        double hop = 4 * flown * (1 - flown) * s * 0.25;
        double nx = -s * 0.2 - s * 0.25 * flown;
        double ny = s * 0.2 + s * 0.2 * flown - hop;
        g2.setColor(LOOK.material().lit());
        g2.fill(new RoundRectangle2D.Double(nx - s * 0.06, ny - s * 0.015, s * 0.12, s * 0.03, s * 0.03, s * 0.03));
        g2.setTransform(board);
    }

    /** On a high arc while it flies, its shadow crossing the ground below; once landed, lying tilted where it fell. */
    private static void paintShell(Graphics2D g2, TalosShellDraw shell) {
        double t = shell.flown();
        double x = shell.fromX() + (shell.toX() - shell.fromX()) * t;
        double y = shell.fromY() + (shell.toY() - shell.fromY()) * t;
        double lift = 4 * t * (1 - t);
        double w = shell.size();
        double high = ARC * w * lift;
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.35 * (1 - 0.5 * lift)));
        double shadow = w * (1 - 0.4 * lift);
        g2.fill(new Ellipse2D.Double(x - shadow / 2, y - shadow * 0.3, shadow, shadow * 0.6));
        AffineTransform board = g2.getTransform();
        g2.translate(x, y - high - w * 0.15);
        g2.rotate(t < 1 ? t * SPINS * EnemyEffects.TAU : 0.4);
        Color rim = LOOK.light(false);
        g2.setColor(LOOK.material().dark());
        g2.fill(new Ellipse2D.Double(-w / 2, -w * 0.36, w, w * 0.72));
        g2.setColor(LOOK.material().lit());
        g2.fill(new Ellipse2D.Double(-w * 0.42, -w * 0.32, w * 0.7, w * 0.5));
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (w * 0.06)));
        g2.setColor(rim);
        g2.draw(new Ellipse2D.Double(-w / 2, -w * 0.36, w, w * 0.72));
        g2.setStroke(stroke);
        g2.setTransform(board);
    }
}
