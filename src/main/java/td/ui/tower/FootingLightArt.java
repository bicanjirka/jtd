package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Stamps;
import td.ui.render.FootingLight;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Paints a Beacon's light on a tower: a warm edge along the front of its footing, closed all the way round where the light
 * shelters it. It lies on the ground under the footing, which covers the inner half of every stroke, and never touches
 * the tower over it; as the tower answers the Beacon's pulse the front of the edge flares once.
 */
final class FootingLightArt {

    private static final Color LIGHT = new Color(0xffd890);
    /** The crisp edge and the soft light beside it: how far each reaches out of the footing, in cells, and how strong. */
    private static final double EDGE = 0.04;
    private static final double SPILL = 0.13;
    private static final float SPILL_ALPHA = 0.45f;
    private static final int SPILL_BANDS = 8;
    /** The flare: how far it reaches, how far it burns toward white, and the steps its strength is kept in. */
    private static final double FLARE_EDGE = 0.055;
    private static final double FLARE_SPILL = 0.2;
    private static final float FLARE_SPILL_ALPHA = 0.8f;
    private static final double FLARE_WHITE = 0.6;
    private static final int FLARE_STEPS = 6;

    private FootingLightArt() {
    }

    /** How far past a footing its light reaches, in cells. */
    static double reach() {
        return SPILL;
    }

    /** {@code light} round the footing of {@code tier}, its centre at the pen's origin, {@code wide} of its settled width. */
    static void paint(Graphics2D g, int tier, FootingLight light, double wide, int scale) {
        switch (light) {
            case DARK -> {
            }
            case EDGED -> stroke(g, front(tier, wide, scale), scale);
            case CLOSED -> stroke(g, round(tier, wide, scale), scale);
        }
    }

    private static void stroke(Graphics2D g, Shape edge, int scale) {
        spill(g, edge, SPILL, SPILL_ALPHA, scale);
        g.setColor(LIGHT);
        g.setStroke(band(EDGE, scale));
        g.draw(edge);
    }

    /** A soft light beside {@code edge}, {@code alpha} strong at it and gone {@code out} cells from it. */
    private static void spill(Graphics2D g, Shape edge, double out, float alpha, int scale) {
        g.setColor(ColorAlpha.withAlpha(LIGHT, Math.round(255 * alpha / SPILL_BANDS)));
        for (int i = SPILL_BANDS; i > 0; i--) {
            g.setStroke(new BasicStroke((float) (2 * out * scale * i / SPILL_BANDS), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g.draw(edge);
        }
    }

    /** A stroke that reaches {@code out} cells past the line it follows. */
    private static BasicStroke band(double out, int scale) {
        return new BasicStroke((float) (2 * out * scale), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
    }

    private record FlareLook(int tier, int step, int scale) {
    }

    /** The front of the edge at {@code x, y} flaring, {@code strength} 0..1. */
    static void flare(Graphics2D g2, int tier, float x, float y, int scale, double strength) {
        int step = (int) Math.round(Math.clamp(strength, 0, 1) * FLARE_STEPS);
        if (step == 0) {
            return;
        }
        double out = (WorkFooting.reach(tier) + FLARE_SPILL) * scale;
        Stamps.paint(g2, new FlareLook(tier, step, scale), x, y, -out, 0, out, out, g -> {
            float share = step / (float) FLARE_STEPS;
            Path2D outside = new Path2D.Double(Path2D.WIND_EVEN_ODD);
            outside.append(new Rectangle2D.Double(-out, 0, 2 * out, out), false);
            outside.append(round(tier, 1, scale), false);
            g.clip(outside);
            Shape edge = front(tier, 1, scale);
            spill(g, edge, FLARE_SPILL, share * FLARE_SPILL_ALPHA, scale);
            g.setColor(ColorAlpha.withAlpha(BeingPainter.mix(LIGHT, Color.WHITE, FLARE_WHITE), Math.round(255 * share)));
            g.setStroke(band(FLARE_EDGE, scale));
            g.draw(edge);
        });
    }

    /** The three sides of the foot that face the viewer. */
    private static Shape front(int tier, double wide, int scale) {
        Path2D.Double path = new Path2D.Double();
        double r = WorkFooting.reach(tier) * scale;
        int sides = WorkCut.GREAT_SIDES;
        for (int i = 0; i < sides / 2; i++) {
            double a = 2 * Math.PI * (i + 0.5) / sides;
            if (i == 0) {
                path.moveTo(r * wide * Math.cos(a), r * Math.sin(a));
            } else {
                path.lineTo(r * wide * Math.cos(a), r * Math.sin(a));
            }
        }
        return path;
    }

    /** The whole outline of the footing as the viewer sees it, its steps raised behind one another. */
    private static Shape round(int tier, double wide, int scale) {
        List<double[]> hull = hull(WorkFooting.rims(tier));
        Path2D.Double path = new Path2D.Double();
        path.moveTo(hull.getFirst()[0], hull.getFirst()[1]);
        hull.stream().skip(1).forEach(p -> path.lineTo(p[0], p[1]));
        path.closePath();
        return AffineTransform.getScaleInstance(wide * scale, scale).createTransformedShape(path);
    }

    /** The convex outline of {@code points}. */
    private static List<double[]> hull(List<double[]> points) {
        List<double[]> sorted = points.stream()
                .sorted(Comparator.<double[]>comparingDouble(p -> p[0]).thenComparingDouble(p -> p[1])).toList();
        List<double[]> hull = new ArrayList<>(half(sorted));
        hull.addAll(half(sorted.reversed()));
        return hull;
    }

    private static List<double[]> half(List<double[]> sorted) {
        List<double[]> chain = new ArrayList<>();
        for (double[] p : sorted) {
            while (chain.size() > 1 && turn(chain.get(chain.size() - 2), chain.getLast(), p) <= 0) {
                chain.removeLast();
            }
            chain.add(p);
        }
        chain.removeLast();
        return chain;
    }

    private static double turn(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }
}
