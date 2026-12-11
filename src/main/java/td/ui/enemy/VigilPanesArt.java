package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.VigilPanesDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;

/** Paints the Vigil's Divine Shield: six tall pointed panes of light round it, cracking, then bursting outward. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class VigilPanesArt {

    private static final double SHOULDER = 0.72;
    private static final int CRACKS = 4;
    private static final int BENDS = 3;
    private static final Color COLD = new Color(0x9FB4E8);

    private VigilPanesArt() {
    }

    static void paint(Graphics2D g2, VigilPanesDraw panes) {
        Stroke stroke = g2.getStroke();
        PaneRing ring = new PaneRing(new PaneRing.Ground(panes.x(), panes.y(), panes.ring(), VigilArt.TILT), panes.turn(), VigilArt.SIX);
        // The ones nearest the eye last.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < VigilArt.SIX; i++) {
                double depth = Math.sin(ring.bearing(i));
                if (ring.isBehind(i) == panes.behind() && Math.abs(depth) < 0.7 == (pass == 0 != panes.behind())) {
                    pane(g2, panes, Pane.of(panes, ring, i), i);
                }
            }
        }
        g2.setStroke(stroke);
    }

    private static void pane(Graphics2D g2, VigilPanesDraw panes, Pane pane, int i) {
        double alpha = panes.alpha() * (1 - panes.fallen() * panes.fallen());
        double facing = pane.on().ring().lit(i);
        Color glass = BeingPainter.mix(BeingPainter.mix(VigilArt.light(panes.last()), COLD, facing), Color.WHITE, 0.6 * panes.flash());
        Path2D.Double outline = FlatShapes.polygon(pane.at(0, 0), pane.at(0, SHOULDER), pane.at(0.5, 1), pane.at(1, SHOULDER), pane.at(1, 0));
        double solid = (panes.behind() ? 0.42 : 0.2) + 0.12 * facing + 0.35 * panes.flash();
        g2.setColor(EnemyEffects.faded(glass, solid * alpha));
        g2.fill(outline);
        // The light it stands in: a brighter lancet inside.
        g2.setColor(EnemyEffects.faded(Color.WHITE, (0.14 + 0.25 * panes.flash()) * alpha));
        g2.fill(FlatShapes.polygon(pane.at(0.22, 0), pane.at(0.22, SHOULDER * 0.92), pane.at(0.5, 0.86), pane.at(0.5, 0)));
        float line = panes.ring() * 0.045f;
        g2.setStroke(new BasicStroke(line * 2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(VigilArt.light(panes.last()), 0.25 * alpha));
        g2.draw(outline);
        g2.setStroke(new BasicStroke(line, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(Color.WHITE, 0.95 * alpha));
        g2.draw(outline);
        int cracks = (int) Math.ceil((1 - panes.left()) * CRACKS - 0.05);
        g2.setStroke(new BasicStroke(line * 0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER));
        g2.setColor(EnemyEffects.faded(Color.WHITE, 0.9 * alpha));
        for (int c = 0; c < cracks; c++) {
            g2.draw(crack(pane, i * 7 + c * 3));
        }
    }

    /** A crack across a pane from one side of it to another. */
    private static Path2D.Double crack(Pane pane, int seed) {
        Path2D.Double line = new Path2D.Double();
        double from = 0.1 + 0.6 * Noise.of(seed);
        double to = 0.1 + 0.6 * Noise.of(seed + 50);
        for (int k = 0; k <= BENDS; k++) {
            double u = k / (double) BENDS;
            double v = from + (to - from) * u + (k % BENDS == 0 ? 0 : (Noise.of(seed + k * 13) - 0.5) * 0.25);
            double[] p = pane.at(u, v);
            if (k == 0) {
                line.moveTo(p[0], p[1]);
            } else {
                line.lineTo(p[0], p[1]);
            }
        }
        return line;
    }

    /** One pane, and how tall it stands. */
    private record Pane(PaneRing.Pane on, double tall) {

        static Pane of(VigilPanesDraw panes, PaneRing ring, int i) {
            double late = Math.sin(ring.bearing(i)) * 0.5 + 0.5;
            double tall = panes.height() * Easing.out(Math.clamp(panes.risen() * 1.5 - late * 0.5, 0, 1));
            double away = Easing.out(panes.fallen()) * panes.ring() * (1.6 + 0.8 * Noise.of(i));
            double up = Math.sin(Math.PI * panes.fallen()) * panes.height() * 0.35;
            PaneRing.Flight flight = new PaneRing.Flight(away, up, panes.fallen() * (Noise.of(i + 9) - 0.5) * 3, 1);
            return new Pane(ring.pane(i, flight, tall / 2), tall);
        }

        /** The point {@code u} of the way along it and {@code v} of the way up. */
        double[] at(double u, double v) {
            return this.on.at(1, u, v * this.tall);
        }
    }
}
