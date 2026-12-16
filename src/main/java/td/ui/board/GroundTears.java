package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A ground's lines torn open: each a long sliver of void, widest toward the middle of the board and pointed where it
 * ends, its rim lit from below, brightest in the middle too. They are worked out once for a layout, a step at a time.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundTears {

    private static final Color LIGHT = new Color(0xB57BFF);
    private static final Color FAR_LIGHT = new Color(0x4A2A86);
    private static final Color VOID = new Color(0x04010A);
    /** In cells: how wide the widest tear gapes, and how wide the light on its rim is. */
    private static final double WIDEST = 0.36;
    private static final float RIM = 0.055f;
    /** The light a tear throws on the ground, laid wide and faint first: each lay's width in cells and strength. */
    private static final double GLOW_DETAIL = 0.5;
    private static final float[] GLOW_WIDTHS = {1.6f, 1.36f, 1.14f, 0.94f, 0.76f, 0.6f, 0.46f, 0.34f, 0.24f};
    private static final float[] GLOW_ALPHAS = {0.012f, 0.016f, 0.02f, 0.025f, 0.03f, 0.035f, 0.045f, 0.06f, 0.08f};
    /** How many of them one step lays. */
    private static final int LAYS_A_STEP = 3;
    /** How far out of the middle the light reaches, as a share of the board's diagonal. */
    private static final float LIGHT_REACH = 0.42f;

    private final GroundPainter.Layout layout;
    private final Shape lines;
    private final double mouth;
    private final float share;
    /** The light the tears throw on the ground, laid small. */
    private final BufferedImage glow;
    /** The tears' outline, once it is worked out. */
    private Optional<Shape> outline = Optional.empty();
    private int glowsLaid;

    /**
     * {@code lines} on {@code layout} torn {@code share} of the way open, meeting in a hole of radius {@code mouth}
     * cells, if any, in the middle of the board.
     */
    GroundTears(GroundPainter.Layout layout, Shape lines, double mouth, float share) {
        this.layout = layout;
        this.lines = lines;
        this.mouth = mouth;
        this.share = share;
        this.glow = new BufferedImage(Math.max(1, (int) (layout.width() * GLOW_DETAIL)),
                Math.max(1, (int) (layout.height() * GLOW_DETAIL)), BufferedImage.TYPE_INT_ARGB_PRE);
    }

    private record Spot(double x, double y) {
    }

    /** Works the tears out one step further, if one is left: their outline, then a few lays of their light; whether none is left. */
    boolean tearOn() {
        if (this.outline.isEmpty()) {
            this.outline = Optional.of(torn(this.layout, this.lines, this.mouth, this.share));
        } else if (this.glowsLaid < GLOW_WIDTHS.length) {
            this.layGlow(this.outline.get());
        }
        return this.glowsLaid == GLOW_WIDTHS.length;
    }

    /** The tears on the ground, worked out to the end if they were not; {@code g2} draws in the board pixels of their layout. */
    void paint(Graphics2D g2) {
        boolean done = this.tearOn();
        while (!done) {
            done = this.tearOn();
        }
        this.outline.ifPresent(tears -> this.paint(g2, tears));
    }

    private void paint(Graphics2D g2, Shape tears) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(this.glow, 0, 0, this.layout.width(), this.layout.height(), null);
        rim(g2, this.layout, tears, RIM * 2 * this.layout.scale(), this.share);
        g2.setColor(ColorAlpha.withAlpha(VOID, Math.round(255 * this.share)));
        g2.fill(tears);
    }

    /** Soft, so it is laid small and drawn large: at full size it is most of what laying the dark costs. */
    private void layGlow(Shape tears) {
        Graphics2D laid = this.glow.createGraphics();
        laid.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        laid.scale((double) this.glow.getWidth() / this.layout.width(), (double) this.glow.getHeight() / this.layout.height());
        int until = Math.min(this.glowsLaid + LAYS_A_STEP, GLOW_WIDTHS.length);
        for (; this.glowsLaid < until; this.glowsLaid++) {
            rim(laid, this.layout, tears, GLOW_WIDTHS[this.glowsLaid] * this.layout.scale() * this.share,
                    GLOW_ALPHAS[this.glowsLaid] * this.share);
        }
        laid.dispose();
    }

    private static void rim(Graphics2D g2, GroundPainter.Layout layout, Shape tears, float width, float alpha) {
        float reach = (float) Math.hypot(layout.width(), layout.height()) * LIGHT_REACH;
        int strength = Math.round(255 * alpha);
        g2.setPaint(new RadialGradientPaint(layout.width() / 2f, layout.height() / 2f, reach, new float[] {0f, 1f},
                new Color[] {ColorAlpha.withAlpha(LIGHT, strength), ColorAlpha.withAlpha(FAR_LIGHT, strength)}));
        g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(tears);
    }

    private static Shape torn(GroundPainter.Layout layout, Shape lines, double mouthCells, float share) {
        Area tears = new Area();
        double middleX = layout.width() / 2.0;
        double middleY = layout.height() / 2.0;
        double reach = Math.hypot(middleX, middleY);
        for (List<Spot> run : runs(lines)) {
            double[] halves = new double[run.size()];
            for (int i = 0; i < halves.length; i++) {
                double out = Math.hypot(run.get(i).x() - middleX, run.get(i).y() - middleY) / reach;
                double near = Math.max(0.12, 1 - 1.5 * out);
                halves[i] = WIDEST / 2 * layout.scale() * share * near * near * pointed(i, halves.length, out);
            }
            tears.add(new Area(sliver(run, halves)));
        }
        double mouth = mouthCells * layout.scale() * share;
        if (mouth > 0) {
            tears.add(new Area(new Ellipse2D.Double(middleX - mouth, middleY - mouth, mouth * 2, mouth * 2)));
        }
        return tears;
    }

    /** Full along a run, nothing at its ends, save the end that opens on the middle of the board. */
    private static double pointed(int i, int length, double out) {
        int toEnd = length - 1 - i;
        int toStart = out < 0.12 ? Integer.MAX_VALUE : i;
        return Math.min(1, Math.min(toEnd, toStart) * 0.5);
    }

    /** The outline of {@code run}, {@code halves} wide to each side of it, spot by spot. */
    private static Shape sliver(List<Spot> run, double[] halves) {
        Path2D.Double sliver = new Path2D.Double();
        int last = run.size() - 1;
        for (int k = 0; k <= 2 * last + 1; k++) {
            int i = k <= last ? k : 2 * last + 1 - k;
            double side = k <= last ? 1 : -1;
            Spot before = run.get(Math.max(0, i - 1));
            Spot after = run.get(Math.min(last, i + 1));
            double along = Math.atan2(after.y() - before.y(), after.x() - before.x());
            double x = run.get(i).x() - Math.sin(along) * halves[i] * side;
            double y = run.get(i).y() + Math.cos(along) * halves[i] * side;
            if (k == 0) {
                sliver.moveTo(x, y);
            } else {
                sliver.lineTo(x, y);
            }
        }
        sliver.closePath();
        return sliver;
    }

    /** The unbroken pieces of {@code lines}, each at least a line long. */
    private static List<List<Spot>> runs(Shape lines) {
        List<List<Spot>> runs = new ArrayList<>();
        double[] at = new double[6];
        for (PathIterator it = lines.getPathIterator(null); !it.isDone(); it.next()) {
            if (it.currentSegment(at) == PathIterator.SEG_MOVETO) {
                runs.add(new ArrayList<>());
            }
            runs.getLast().add(new Spot(at[0], at[1]));
        }
        return runs.stream().filter(run -> run.size() > 1).toList();
    }
}
