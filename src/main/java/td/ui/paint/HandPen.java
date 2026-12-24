package td.ui.paint;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;

/**
 * The strokes of the player's hand, which every line of one paint shares: a hairline and its halo, whole where what it
 * points at would work and broken where it would not.
 */
public record HandPen(BasicStroke halo, BasicStroke hair, BasicStroke brokenHalo, BasicStroke brokenHair) {

    /** In shares of a cell: a hairline, the halo under it, and the least of each in device pixels. */
    public static final float HALO = 0.075f;
    private static final float HAIRLINE = 0.022f;
    private static final float HAIRLINE_LEAST = 1.1f;
    private static final float HALO_LEAST = 2.6f;
    public static final float LINE_ALPHA = 0.9f;
    private static final float HALO_ALPHA = 0.16f;
    /** A broken line's dash and gap, in cells. */
    private static final float DASH = 0.2f;
    private static final float GAP = 0.13f;

    public static HandPen of(Graphics2D g2, int scale) {
        double device = device(g2);
        float halo = (float) Math.max(HALO_LEAST / device, scale * HALO);
        float hair = (float) Math.max(HAIRLINE_LEAST / device, scale * HAIRLINE);
        float[] dash = {scale * DASH, scale * GAP};
        return new HandPen(new BasicStroke(halo, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND),
                new BasicStroke(hair, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND),
                new BasicStroke(halo, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, dash, 0f),
                new BasicStroke(hair, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, dash, 0f));
    }

    /** Device pixels a board pixel, however {@code g2} is turned. */
    public static double device(Graphics2D g2) {
        AffineTransform at = g2.getTransform();
        return Math.max(1e-6, Math.hypot(at.getScaleX(), at.getShearY()));
    }

    /** {@code shape}'s outline as a hairline over a faint halo, broken where {@code whole} is false. */
    public void line(Graphics2D g2, Shape shape, Color ink, boolean whole, float alpha) {
        g2.setStroke(whole ? this.halo : this.brokenHalo);
        g2.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * alpha * HALO_ALPHA)));
        g2.draw(shape);
        g2.setStroke(whole ? this.hair : this.brokenHair);
        g2.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * alpha * LINE_ALPHA)));
        g2.draw(shape);
    }
}
