package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The picture of one large thing on the board that stands still for long at a time. It is painted live while it changes
 * from paint to paint; once it is asked for again as it was, it is kept, and placed for as long as it stays so, without
 * the empty parts of it: a few lines right across the board cost what they cover, not the box round them.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class StillPicture {

    private static final int PADDING = 2;
    /** A kept picture is placed in pieces this many pixels wide and high, the empty ones left out. */
    private static final int PIECE = 64;

    private Object shown = new Object();
    private Kept kept = Kept.NONE;

    /** A picture, the device pixel its corner lies on, and the parts of it that hold something. */
    private record Kept(BufferedImage image, int left, int top, List<Rectangle> filled) {

        private static final Kept NONE = new Kept(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE), 0, 0, List.of());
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
        for (Rectangle part : this.kept.filled()) {
            int left = this.kept.left() + part.x;
            int top = this.kept.top() + part.y;
            g2.drawImage(this.kept.image(), left, top, left + part.width, top + part.height, part.x, part.y, part.x + part.width,
                    part.y + part.height, null);
        }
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
        return new Kept(image, device.x, device.y, filled(image));
    }

    /** The pieces of {@code image} that hold anything, those side by side as one. */
    private static List<Rectangle> filled(BufferedImage image) {
        List<Rectangle> filled = new ArrayList<>();
        for (int y = 0; y < image.getHeight(); y += PIECE) {
            int high = Math.min(PIECE, image.getHeight() - y);
            int from = -1;
            for (int x = 0; x < image.getWidth(); x += PIECE) {
                boolean holds = holdsAnything(image.getRaster(), new Rectangle(x, y, Math.min(PIECE, image.getWidth() - x), high));
                if (holds && from < 0) {
                    from = x;
                } else if (!holds && from >= 0) {
                    filled.add(new Rectangle(from, y, x - from, high));
                    from = -1;
                }
            }
            if (from >= 0) {
                filled.add(new Rectangle(from, y, image.getWidth() - from, high));
            }
        }
        return List.copyOf(filled);
    }

    private static boolean holdsAnything(Raster raster, Rectangle piece) {
        int[] row = new int[piece.width];
        for (int y = piece.y; y < piece.y + piece.height; y++) {
            raster.getDataElements(piece.x, y, piece.width, 1, row);
            for (int pixel : row) {
                if (pixel != 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
