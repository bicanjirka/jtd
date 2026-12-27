package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Glows;
import td.ui.paint.SeamLine;
import td.ui.render.EnemyLook;
import td.ui.render.MonolithSeamDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;

/** Paints the seam the Monolith tears along its way. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MonolithSeamArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MONOLITH);
    /** How wide the rim of light is either side of the lit tear, in cells. */
    private static final double RIM_CELLS = 0.05;
    private MonolithSeamArt() {
    }

    static void paintSeam(Graphics2D g2, MonolithSeamDraw seam) {
        Stroke stroke = g2.getStroke();
        SeamLine line = new SeamLine(seam.course(), seam.cell());
        double total = seam.course().totalLength();
        double cell = seam.cell();
        if (seam.hair() > 0f && seam.litTo() < total) {
            stroke(g2, line.between(seam.litTo(), total), SeamLine.HAIR_CELLS * cell,
                    EnemyEffects.faded(LOOK.dark(), 0.85 * seam.hair() * seam.alpha()));
        }
        if (seam.litTo() > seam.litFrom()) {
            Path2D.Double lit = line.between(seam.litFrom(), seam.litTo());
            Color light = BeingPainter.mix(LOOK.light(seam.last()), Color.WHITE, 0.5 * seam.flare());
            for (double along = seam.litFrom() + cell / 2; along < seam.litTo() && seam.flare() > 0f; along += cell) {
                double[] at = line.at(along);
                Glows.paint(g2, at[0], at[1], cell * 1.1, light, 0.45 * seam.flare() * seam.alpha());
            }
            stroke(g2, lit, seam.width() + 2 * RIM_CELLS * cell, EnemyEffects.faded(light, (0.75 + 0.25 * seam.flare()) * seam.alpha()));
            stroke(g2, lit, seam.width(), EnemyEffects.faded(LOOK.dark(), seam.alpha()));
            if (seam.head() > 0f && seam.litTo() - seam.litFrom() >= cell) {
                double[] at = line.at(seam.litTo() - cell / 2);
                Glows.paint(g2, at[0], at[1], cell * 0.9, light, 0.6 * seam.head() * seam.alpha());
            }
        }
        g2.setStroke(stroke);
    }

    private static void stroke(Graphics2D g2, Path2D path, double width, Color color) {
        g2.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(color);
        g2.draw(path);
    }
}
