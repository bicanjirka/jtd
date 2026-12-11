package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * The picture of one large thing on the board that stands still for long at a time. It is painted live while it changes
 * from paint to paint; once it is asked for again as it was, it is kept, and placed whole for as long as it stays so.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class StillPicture {

    private static final int PADDING = 2;

    private Object shown = new Object();
    private Kept kept = Kept.NONE;

    /** A picture and the device pixel its corner lies on. */
    private record Kept(BufferedImage image, int left, int top) {

        private static final Kept NONE = new Kept(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE), 0, 0);
    }

    /** What is drawn, and where the board is on the screen as it is. */
    private record Seen(Object look, AffineTransform board) {
    }

    /** Paints {@code drawing} within {@code bounds} of the board. Two calls with equal looks must draw the same. */
    public void paint(Graphics2D g2, Object look, Rectangle2D bounds, Consumer<Graphics2D> drawing) {
        AffineTransform board = g2.getTransform();
        Seen seen = new Seen(look, board);
        if (!seen.equals(this.shown)) {
            this.shown = seen;
            this.kept = Kept.NONE;
            drawing.accept(g2);
            return;
        }
        if (this.kept == Kept.NONE) {
            this.kept = drawn(g2, board, bounds, drawing);
        }
        g2.setTransform(new AffineTransform());
        g2.drawImage(this.kept.image(), this.kept.left(), this.kept.top(), null);
        g2.setTransform(board);
    }

    private static Kept drawn(Graphics2D g2, AffineTransform board, Rectangle2D bounds, Consumer<Graphics2D> drawing) {
        Rectangle device = board.createTransformedShape(bounds).getBounds();
        device.grow(PADDING, PADDING);
        BufferedImage image = new BufferedImage(device.width, device.height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHints(g2.getRenderingHints());
        g.translate(-device.x, -device.y);
        g.transform(board);
        drawing.accept(g);
        g.dispose();
        return new Kept(image, device.x, device.y);
    }
}
