package td.ui.board;

import td.ui.paint.Hud;
import td.ui.render.RenderFrame;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * The strip over the board's top edge, where what stands in the furthest rows shows its top. No ground of the board: nothing
 * is built or walks there and nothing that lies on the ground reaches it, so it is bare and dark, and a line parts the two.
 */
public final class Headroom {

    /** Room for a boss's body on the furthest row; its glow may reach further. */
    private static final int CELLS = 1;
    private static final double LINE = 0.045;
    private static final Color LINE_COLOR = new Color(0, 0, 0, 170);

    private Headroom() {
    }

    /** How tall it is, in the pixels of a board of {@code scale}. */
    public static int pixels(int scale) {
        return CELLS * scale;
    }

    /** The strip of {@code frame}'s board, which lies above the board's own pixels. */
    static Rectangle2D strip(RenderFrame frame) {
        int tall = pixels(frame.scale());
        return new Rectangle2D.Double(0, -tall, frame.maxX() + 1.0, tall);
    }

    static Rectangle2D board(RenderFrame frame) {
        return new Rectangle2D.Double(0, 0, frame.maxX() + 1.0, frame.maxY() + 1.0);
    }

    static void paint(Graphics2D g2, RenderFrame frame) {
        Rectangle2D strip = strip(frame);
        g2.setPaint(new GradientPaint(0, (float) strip.getY(), Hud.BACKGROUND, 0, 0, new Color(frame.ground().floorRgb()).darker()));
        g2.fill(strip);
        double line = LINE * frame.scale();
        g2.setColor(LINE_COLOR);
        g2.fill(new Rectangle2D.Double(0, -line, strip.getWidth(), line));
    }
}
