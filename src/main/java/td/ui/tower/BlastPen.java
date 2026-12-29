package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.StillPictures;
import td.ui.render.BlastDraw;
import td.ui.render.EffectLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Consumer;

/**
 * What a blast is drawn with: flat shapes round its ground point. Shapes lie between pixels and are filled anew
 * each frame, so what moves moves by less than a pixel and never steps.
 */
public record BlastPen(Graphics2D g) {

    /** Less of a colour than this is not seen, and not painted. */
    private static final double LEAST_SEEN = 0.01;

    /** Paints a shell's blast round its ground point, in cells. */
    static void inCells(Graphics2D g2, BlastDraw b, Consumer<ShellBlast> painting) {
        round(g2, b.x(), b.y(), b.unit(), pen -> painting.accept(ShellBlast.of(pen, b)));
    }

    /**
     * Paints what {@code look} names, as a picture while it stands still. All of it lies within {@code out} pixels of
     * {@code x, y}, or {@code higher} more than that up the board.
     */
    public static void still(Graphics2D g2, Object look, double x, double y, double out, double higher, Consumer<Graphics2D> painting) {
        StillPictures.paint(g2, look, () -> new Rectangle2D.Double(x - out, y - out - higher, out * 2, out * 2 + higher), painting);
    }

    /** Paints round the blast's ground point, in the board's pixels. */
    static void inPixels(Graphics2D g2, BlastDraw b, Consumer<BlastPen> painting) {
        round(g2, b.x(), b.y(), 1, painting);
    }

    /** Paints round {@code x, y}, {@code unit} pixels to one of the pen's. */
    public static void round(Graphics2D g2, double x, double y, double unit, Consumer<BlastPen> painting) {
        AffineTransform board = g2.getTransform();
        Stroke stroke = g2.getStroke();
        Object control = g2.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.scale(unit, unit);
        painting.accept(new BlastPen(g2));
        g2.setTransform(board);
        g2.setStroke(stroke);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, control == null ? RenderingHints.VALUE_STROKE_DEFAULT : control);
    }

    public void fill(Shape shape, Color color, double alpha) {
        if (alpha > LEAST_SEEN) {
            this.g.setColor(ColorAlpha.faded(color, Math.min(1, alpha)));
            this.g.fill(shape);
        }
    }

    public void fill(Shape shape, EffectLook look, double alpha) {
        this.fill(shape, color(look), alpha);
    }

    void disc(double radius, EffectLook look, double alpha) {
        if (radius > 0) {
            this.fill(circle(0, 0, radius), look, alpha);
        }
    }

    /** A ring whose outer side lies {@code radius} out, {@code wide} cells, at least a device pixel. */
    void ring(double radius, double wide, Color color, double alpha) {
        double stroke = Math.max(1 / this.g.getTransform().getScaleX(), wide);
        if (alpha > LEAST_SEEN && radius > stroke) {
            this.g.setStroke(new BasicStroke((float) stroke));
            this.g.setColor(ColorAlpha.faded(color, Math.min(1, alpha)));
            this.g.draw(circle(0, 0, radius - stroke / 2));
        }
    }

    /** One tone of a burst {@code r} large, {@code x} across and {@code high} over the ground, its edge bulging in {@code lobes}. */
    void burst(double x, double high, double r, int lobes, double boiled, int kind, EffectLook look) {
        if (r > 0) {
            this.g.translate(x, -high);
            this.fill(BlastShapes.heap(r * 0.76, r * 0.3, 0.92, lobes, boiled, kind), look, 1);
            this.g.translate(-x, high);
        }
    }

    public void glow(double x, double y, double radius, EffectLook look, double alpha) {
        if (alpha > LEAST_SEEN) {
            Glows.paint(this.g, x, y, radius, color(look), alpha);
        }
    }

    public static Ellipse2D.Double circle(double x, double y, double radius) {
        return new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
    }

    static Color color(EffectLook look) {
        return EffectLooks.color(look);
    }

    /** The colour {@code share} of the way through {@code stops}, evenly apart. */
    static Color through(double share, List<EffectLook> stops) {
        double at = Math.clamp(share, 0, 1) * (stops.size() - 1);
        int from = Math.min((int) at, stops.size() - 2);
        return BeingPainter.mix(color(stops.get(from)), color(stops.get(from + 1)), at - from);
    }
}
