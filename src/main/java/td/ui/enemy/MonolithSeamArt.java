package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.SeamLine;
import td.ui.render.EnemyLook;
import td.ui.render.MonolithDraw;
import td.ui.render.MonolithMassDraw;
import td.ui.render.MonolithSeamDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/** Paints the seam the Monolith tears along its way, and what its stones become in the mouth at its end: dark, wedged in. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MonolithSeamArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MONOLITH);
    /** How wide the rim of light is either side of the lit tear, in cells. */
    private static final double RIM_CELLS = 0.05;
    private static final int MOUTH_TIPS = 9;
    /** A mass of stone lying on its side: its outline in shares of its length, and of its face lit from above. */
    private static final double[][] MASS = {{-0.5, -0.05}, {-0.3, -0.3}, {0.15, -0.34}, {0.5, -0.12}, {0.42, 0.2}, {0.05, 0.3},
        {-0.38, 0.22}};
    private static final double[][] MASS_LIT = {{-0.5, -0.05}, {-0.3, -0.3}, {0.15, -0.34}, {0.5, -0.12}, {0.12, -0.08},
        {-0.2, -0.02}};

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

    /** The mouth at its path's end closing on the masses its stones fell into, its edge going out. */
    static void paintWedged(Graphics2D g2, MonolithDraw mouth) {
        double r = mouth.reach();
        Color gold = LOOK.light(true);
        double ember = 0.2 + 0.55 * (1 - mouth.share());
        Glows.paint(g2, mouth.x(), mouth.y(), r * 1.8, gold, 0.3 * ember);
        Path2D.Double hole = BossShapes.jagged(mouth.x(), mouth.y(), r, MOUTH_TIPS, 0.55);
        g2.setColor(LOOK.dark());
        g2.fill(hole);
        Stroke stroke = g2.getStroke();
        stroke(g2, hole, r * 0.07, EnemyEffects.faded(gold, ember));
        g2.setStroke(stroke);
    }

    /** A mass of its stone, dark, its lit face to the sky. */
    static void paintMass(Graphics2D g2, MonolithMassDraw mass) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(mass.alpha(), 0f, 1f)));
        AffineTransform board = g2.getTransform();
        g2.translate(mass.x(), mass.y());
        g2.rotate(mass.turn());
        double s = mass.size();
        double squat = 0.85 + 0.2 * Noise.of(mass.shape() + 3);
        Path2D.Double body = FlatShapes.polygonAt(MASS, 0, 0, s, squat);
        g2.setColor(LOOK.material().dark());
        g2.fill(body);
        g2.setColor(BeingPainter.mix(LOOK.material().dark(), LOOK.material().lit(), 0.6));
        g2.fill(FlatShapes.polygonAt(MASS_LIT, 0, 0, s, squat));
        Stroke stroke = g2.getStroke();
        stroke(g2, body, s * 0.04, LOOK.dark());
        g2.setStroke(stroke);
        g2.setTransform(board);
        g2.setComposite(composite);
    }

    private static void stroke(Graphics2D g2, Path2D path, double width, Color color) {
        g2.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(color);
        g2.draw(path);
    }
}
