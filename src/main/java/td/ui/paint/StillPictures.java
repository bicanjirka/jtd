package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Pictures of what moves in play but stands still for long at a time: while a boss's turn holds the game, while it is
 * paused, or because it has come to rest. Such a thing is painted live while it changes from paint to paint; once it is
 * asked for again as it was in the paint before, it is kept, and placed for as long as it stays so, without the empty parts
 * of it: a few lines right across the board cost what they cover, not the box round them. One that a paint does not show is
 * forgotten. The pictures are kept in the {@link KeptPictures} of the paint that places them.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class StillPictures {

    private static final int PADDING = 2;
    /** A kept picture is placed in pieces this many pixels wide and high, the empty ones left out. */
    private static final int PIECE = 64;
    /** Things seen in still paints, which never turn to the next paint, are forgotten past this many. */
    private static final int MOST_SEEN = 256;

    private static final KeptPictures.Part<StillPictures> KEPT = KeptPictures.Part.of(_ -> new StillPictures());

    private Map<Seen, Still> shown = new HashMap<>();
    private Map<Seen, Still> shownBefore = new HashMap<>();
    private long shownInPaint = -1;

    private StillPictures() {
    }

    /** What is drawn, and where the board is on the screen as it is. */
    private record Seen(Object look, AffineTransform board) {
    }

    /** Something seen: what drawing it live took, and its picture once it has been seen again. */
    private record Still(long liveNanos, Optional<Kept> picture) {
    }

    /** A picture, the device pixel its corner lies on, and the parts of it that hold something. */
    private record Kept(BufferedImage image, int left, int top, List<Rectangle> filled) {

        void place(Graphics2D device) {
            for (Rectangle part : this.filled) {
                int x = this.left + part.x;
                int y = this.top + part.y;
                device.drawImage(this.image, x, y, x + part.width, y + part.height, part.x, part.y, part.x + part.width,
                        part.y + part.height, null);
            }
        }
    }

    /**
     * Paints {@code drawing}, which stays within {@code bounds} of the board; they are asked for only when its picture is
     * made, and cut off without a sign what lies outside them, a glow's faint rim first. {@code look} names it: two calls
     * with equal looks must draw the same.
     */
    public static void paint(Graphics2D g2, Object look, Supplier<Rectangle2D> bounds, Consumer<Graphics2D> drawing) {
        KeptPictures kept = KeptPictures.current();
        kept.part(KEPT).show(g2, kept, new Seen(look, g2.getTransform()), bounds, drawing);
    }

    private void show(Graphics2D g2, KeptPictures kept, Seen seen, Supplier<Rectangle2D> bounds, Consumer<Graphics2D> drawing) {
        this.turnTo(kept.boardPaints());
        Still before = this.shown.getOrDefault(seen, this.shownBefore.get(seen));
        long start = System.nanoTime();
        if (before == null || before.picture().isEmpty() && !kept.allowance().affords(before.liveNanos())) {
            drawing.accept(g2);
            this.shown.put(seen, new Still(System.nanoTime() - start, Optional.empty()));
            return;
        }
        Kept picture = before.picture().orElseGet(() -> {
            Kept made = drawn(g2, seen.board(), bounds.get(), drawing);
            kept.allowance().spend(System.nanoTime() - start);
            return made;
        });
        this.shown.put(seen, before.picture().isPresent() ? before : new Still(before.liveNanos(), Optional.of(picture)));
        g2.setTransform(new AffineTransform());
        picture.place(g2);
        g2.setTransform(seen.board());
    }

    /** Makes what was shown until now what was shown before, if {@code paint} is another than the last. */
    private void turnTo(long paint) {
        if (this.shownInPaint != paint) {
            this.shownInPaint = paint;
            Map<Seen, Still> before = this.shownBefore;
            this.shownBefore = this.shown;
            this.shown = before;
            this.shown.clear();
        } else if (this.shown.size() >= MOST_SEEN) {
            this.shown.clear();
        }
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
