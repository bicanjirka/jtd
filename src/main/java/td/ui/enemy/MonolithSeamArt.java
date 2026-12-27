package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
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
import java.awt.geom.Path2D;

/** Paints the seam the Monolith tears along its way, and what its stones become in the mouth at its end: dark, wedged in. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MonolithSeamArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MONOLITH);
    /** How wide the rim of light is either side of the lit tear, in cells. */
    private static final double RIM_CELLS = 0.05;
    private static final int MOUTH_TIPS = 9;
    /** The outlines of what its stones fall into, seen from above, in shares of a mass's length. */
    private static final double[][][] MASSES = {
        {{-0.52, 0.02}, {-0.3, -0.24}, {0.12, -0.27}, {0.36, -0.14}, {0.3, 0.17}, {-0.08, 0.27}},
        {{-0.4, -0.2}, {0.1, -0.3}, {0.44, -0.02}, {0.2, 0.3}, {-0.26, 0.28}},
        {{-0.56, 0.1}, {-0.12, -0.2}, {0.52, -0.1}, {0.34, 0.18}, {-0.2, 0.24}}};
    /** How high each stands out of the ground, in the same shares. */
    private static final double[] HEIGHTS = {0.21, 0.28, 0.17};
    /** Each is of a tone of its own, so that where they lie against each other they stay apart. */
    private static final Color[] TOPS = {lit(0.62), lit(0.74), lit(0.46)};
    private static final Color SIDE = lit(0.16);
    private static final Color UNDERSIDE = BeingPainter.mix(LOOK.material().dark(), LOOK.dark(), 0.45);

    private MonolithSeamArt() {
    }

    private static Color lit(double share) {
        return BeingPainter.mix(LOOK.material().dark(), LOOK.material().lit(), share);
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

    /** The mouth at its path's end closing on the masses its stones fell into: once they lie in it, its edge has gone out. */
    static void paintWedged(Graphics2D g2, MonolithDraw mouth) {
        double r = mouth.reach();
        Color gold = LOOK.light(true);
        double ember = 0.75 * (1 - mouth.share());
        Path2D.Double hole = BossShapes.jagged(mouth.x(), mouth.y(), r, MOUTH_TIPS, 0.55);
        if (ember > 0) {
            Glows.paint(g2, mouth.x(), mouth.y(), r * 1.8, gold, 0.3 * ember);
        }
        g2.setColor(LOOK.dark());
        g2.fill(hole);
        if (ember <= 0) {
            return;
        }
        Stroke stroke = g2.getStroke();
        stroke(g2, hole, r * 0.07, EnemyEffects.faded(gold, ember));
        g2.setStroke(stroke);
    }

    /**
     * A mass of its stone standing out of the ground, however it is turned lit from above and from the left: its top, its
     * sides toward the light and those away from it, which run on under it.
     */
    static void paintMass(Graphics2D g2, MonolithMassDraw mass) {
        double[][] outline = MASSES[mass.shape() % MASSES.length];
        double tall = mass.size() * HEIGHTS[mass.shape() % HEIGHTS.length];
        double cos = Math.cos(mass.turn()) * mass.size();
        double sin = Math.sin(mass.turn()) * mass.size();
        double[][] foot = new double[outline.length][];
        double[][] top = new double[outline.length][];
        for (int i = 0; i < outline.length; i++) {
            double x = mass.x() + outline[i][0] * cos - outline[i][1] * sin;
            double y = mass.y() + outline[i][0] * sin + outline[i][1] * cos;
            foot[i] = new double[] {x, y + tall / 2};
            // Its top slopes, so that it lies as it fell.
            top[i] = new double[] {x, y - tall * (0.5 + 0.35 * outline[i][0])};
        }
        Path2D.Double lit = new Path2D.Double();
        Path2D.Double away = new Path2D.Double();
        for (int i = 0; i < outline.length; i++) {
            int next = (i + 1) % outline.length;
            // The outlines run clockwise, so a side is seen where they run back to the left.
            if (foot[next][0] < foot[i][0]) {
                Path2D.Double side = foot[next][1] < foot[i][1] ? lit : away;
                side.append(FlatShapes.polygon(foot[i], foot[next], top[next], top[i]), false);
            }
        }
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(mass.alpha(), 0f, 1f)));
        g2.setColor(UNDERSIDE);
        g2.fill(away);
        g2.setColor(SIDE);
        g2.fill(lit);
        g2.setColor(TOPS[mass.shape() % TOPS.length]);
        g2.fill(FlatShapes.polygon(top));
        g2.setComposite(composite);
    }

    private static void stroke(Graphics2D g2, Path2D path, double width, Color color) {
        g2.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(color);
        g2.draw(path);
    }
}
