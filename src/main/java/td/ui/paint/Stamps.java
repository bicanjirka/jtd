package td.ui.paint;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Small pictures that many things on the board draw alike every frame (a shadow, a mark), drawn once per look and
 * zoom into a kept image and placed whole: placing a picture costs far less than filling its shapes again. The stamps
 * are kept in the {@link KeptPictures} of the paint that places them.
 */
public final class Stamps {

    private static final float DEVICE_STEPS_PER_UNIT = 16f;
    private static final int PADDING = 2;
    private static final int MOST_KEPT = 4096;
    /** In device pixels: how high the bands are that a ring is placed in. */
    private static final int BAND = 16;
    /**
     * Room for every stamp the most crowded board shows over a whole game at two zooms at once, rings on the ground and
     * licks of flame the largest shares, with a third again to spare. Past it a stamp is painted again when next shown,
     * and a board that needs more than the shelf holds paints its stamps again all game long.
     */
    private static final long PIXEL_BUDGET = 24_000_000L;

    private static final KeptPictures.Part<PictureShelf<Key>> KEPT = KeptPictures.Part.of(
            _ -> PictureShelf.of(MOST_KEPT, PIXEL_BUDGET));
    /** Each stamp's copy turned to the heading it was last placed at; asked for by its key, never walked. */
    private static final KeptPictures.Part<Map<Key, TurnedCopy>> TURNED = KeptPictures.Part.of(_ -> new HashMap<>());

    private record Key(Object look, int deviceSteps) {
    }

    private Stamps() {
    }

    /**
     * Paints {@code drawing} centred at {@code x, y}. {@code look} names the picture: two calls with equal looks must
     * draw the same. The drawing draws in board pixels round its own centre, within {@code reach} pixels of it.
     */
    public static void paint(Graphics2D g2, Object look, float x, float y, double reach, Consumer<Graphics2D> drawing) {
        paint(g2, look, x, y, -reach, -reach, reach, reach, drawing);
    }

    /**
     * Paints {@code drawing} at {@code x, y}, which it draws round, within the box from ({@code left}, {@code top}) to
     * ({@code right}, {@code bottom}) of it in board pixels: for a stamp longer one way than the other, whose picture a
     * square round it would mostly leave clear.
     */
    public static void paint(Graphics2D g2, Object look, float x, float y, double left, double top, double right,
            double bottom, Consumer<Graphics2D> drawing) {
        paint(g2, look, x, y, () -> new Rectangle2D.Double(left, top, right - left, bottom - top), drawing);
    }

    /**
     * Paints {@code drawing} at {@code x, y} within a {@code box} round that point which is asked for only when the
     * picture is first drawn: for a box that costs something to find, as one round an outline does.
     */
    public static void paint(Graphics2D g2, Object look, float x, float y, Supplier<Rectangle2D> box,
            Consumer<Graphics2D> drawing) {
        AffineTransform board = g2.getTransform();
        if (!KeptPictures.plain(board)) {
            g2.translate(x, y);
            drawing.accept(g2);
            g2.setTransform(board);
            return;
        }
        Key key = new Key(look, deviceStepsOf(board));
        KeptPictures kept = KeptPictures.current();
        Picture stamp = kept.part(KEPT).shown(key).orElseGet(() -> {
            Rectangle2D within = box.get();
            return firstSight(kept, key, within.getMinX(), within.getMinY(), within.getMaxX(), within.getMaxY(),
                    drawing);
        });
        long deviceX = Math.round(board.getTranslateX() + board.getScaleX() * x);
        long deviceY = Math.round(board.getTranslateY() + board.getScaleY() * y);
        g2.setTransform(new AffineTransform());
        g2.drawImage(stamp.image(), (int) deviceX - stamp.centreX(), (int) deviceY - stamp.centreY(), null);
        g2.setTransform(board);
    }

    /**
     * Paints {@code drawing} as {@link #paint} does, a ring which leaves everything nearer than {@code inner} pixels to its
     * centre clear, and draws nothing farther than {@code outer}. Its picture is placed in bands that leave out the clear
     * middle: a large ring is nearly all middle, and placing that takes most of what placing the ring does.
     */
    public static void paintRing(Graphics2D g2, Object look, float x, float y, double inner, double outer,
            Consumer<Graphics2D> drawing) {
        AffineTransform board = g2.getTransform();
        if (!KeptPictures.plain(board)) {
            paint(g2, look, x, y, outer, drawing);
            return;
        }
        Key key = new Key(look, deviceStepsOf(board));
        KeptPictures kept = KeptPictures.current();
        Picture stamp = kept.part(KEPT).shown(key).orElseGet(() -> firstSight(kept, key, -outer, -outer, outer, outer, drawing));
        double device = key.deviceSteps() / DEVICE_STEPS_PER_UNIT;
        int left = (int) Math.round(board.getTranslateX() + board.getScaleX() * x) - stamp.centreX();
        int top = (int) Math.round(board.getTranslateY() + board.getScaleY() * y) - stamp.centreY();
        g2.setTransform(new AffineTransform());
        for (int from = 0; from < stamp.image().getHeight(); from += BAND) {
            int to = Math.min(from + BAND, stamp.image().getHeight());
            int above = stamp.centreY() - from;
            int below = to - stamp.centreY();
            int half = (int) Math.ceil(halfAcross(outer * device + PADDING, Math.max(0, Math.max(-above, -below))));
            int hole = (int) halfAcross(inner * device - PADDING, Math.max(above, below));
            placeBand(g2, stamp, left, top, stamp.centreX() - half, stamp.centreX() - hole, from, to);
            placeBand(g2, stamp, left, top, stamp.centreX() + hole, stamp.centreX() + half, from, to);
        }
        g2.setTransform(board);
    }

    /** Half the width of a circle {@code off} its middle: 0 where it doesn't reach. */
    private static double halfAcross(double radius, int off) {
        return radius <= off ? 0 : Math.sqrt(radius * radius - (double) off * off);
    }

    private static void placeBand(Graphics2D g2, Picture stamp, int left, int top, int from, int to, int above, int below) {
        int start = Math.max(0, from);
        int end = Math.min(stamp.image().getWidth(), to);
        if (start < end) {
            g2.drawImage(stamp.image(), left + start, top + above, left + end, top + below, start, above, end, below, null);
        }
    }

    /**
     * Paints {@code drawing} at {@code x, y} turned by {@code radians} round that point: one kept picture of it, drawn
     * unturned within the box, placed turned. For what turns too smoothly to keep a picture of every heading, and is
     * soft enough to be turned as a picture.
     */
    public static void paintTurned(Graphics2D g2, Object look, float x, float y, double radians, double left,
            double top, double right, double bottom, Consumer<Graphics2D> drawing) {
        paintTurned(g2, look, x, y, radians, 1.0, left, top, right, bottom, drawing);
    }

    /**
     * Paints {@code drawing} turned as {@link #paintTurned} does and stretched by {@code stretch} along the way it is
     * turned to: for what is kept in a few lengths and must end on a point.
     */
    public static void paintTurned(Graphics2D g2, Object look, float x, float y, double radians, double stretch,
            double left, double top, double right, double bottom, Consumer<Graphics2D> drawing) {
        AffineTransform board = g2.getTransform();
        if (!KeptPictures.plain(board)) {
            g2.translate(x, y);
            g2.rotate(radians);
            g2.scale(stretch, 1.0);
            drawing.accept(g2);
            g2.setTransform(board);
            return;
        }
        Key key = new Key(look, deviceStepsOf(board));
        KeptPictures kept = KeptPictures.current();
        Picture stamp = kept.part(KEPT).shown(key)
                .orElseGet(() -> firstSight(kept, key, left, top, right, bottom, drawing));
        AffineTransform turned = AffineTransform.getTranslateInstance(board.getTranslateX() + board.getScaleX() * x,
                board.getTranslateY() + board.getScaleY() * y);
        turned.rotate(radians);
        turned.scale(stretch, 1.0);
        turned.translate(-stamp.centreX(), -stamp.centreY());
        Object interpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setTransform(new AffineTransform());
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(stamp.image(), turned, null);
        if (interpolation != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
        }
        g2.setTransform(board);
    }

    /**
     * Paints {@code drawing} turned as {@link #paintTurned} does, for what many things draw at one heading in one paint:
     * the stamp is turned once for all of them and placed by each unturned, to the nearest device pixel. {@code look}
     * names the stamp and {@code heading} its turned copy, so that things that draw one stamp at two headings in a paint
     * keep one stamp: those that pass an equal {@code heading} are turned alike.
     */
    public static void paintTurnedAlike(Graphics2D g2, Object look, Object heading, float x, float y, double radians,
            double left, double top, double right, double bottom, Consumer<Graphics2D> drawing) {
        AffineTransform board = g2.getTransform();
        if (!KeptPictures.plain(board)) {
            paintTurned(g2, look, x, y, radians, left, top, right, bottom, drawing);
            return;
        }
        Key key = new Key(look, deviceStepsOf(board));
        KeptPictures kept = KeptPictures.current();
        Picture stamp = kept.part(KEPT).shown(key)
                .orElseGet(() -> firstSight(kept, key, left, top, right, bottom, drawing));
        Map<Key, TurnedCopy> copies = kept.part(TURNED);
        Key turned = heading.equals(look) ? key : new Key(heading, key.deviceSteps());
        TurnedCopy copy = copies.get(turned);
        if (copy == null) {
            copy = new TurnedCopy(stamp, radians);
            copies.put(turned, copy);
        } else {
            copy.turn(stamp, radians);
        }
        long deviceX = Math.round(board.getTranslateX() + board.getScaleX() * x);
        long deviceY = Math.round(board.getTranslateY() + board.getScaleY() * y);
        g2.setTransform(new AffineTransform());
        copy.place(g2, (int) deviceX, (int) deviceY);
        g2.setTransform(board);
    }

    /** Whether pictures can be kept for {@code board}: it only moves the board and scales it evenly. */
    private static int deviceStepsOf(AffineTransform board) {
        return Math.max(1, Math.round((float) board.getScaleX() * DEVICE_STEPS_PER_UNIT));
    }

    /**
     * Draws a stamp not kept and keeps it. Nothing can stand in for a stamp, so it is drawn even past the paint's
     * allowance, but counted against it, so the pictures after it wait instead.
     */
    private static Picture firstSight(KeptPictures kept, Key key, double left, double top, double right,
            double bottom, Consumer<Graphics2D> drawing) {
        long start = System.nanoTime();
        Picture stamp = draw(key.deviceSteps() / DEVICE_STEPS_PER_UNIT, left, top, right, bottom, drawing);
        kept.allowance().spend(System.nanoTime() - start);
        kept.part(KEPT).keep(key, stamp);
        return stamp;
    }

    private static Picture draw(float device, double left, double top, double right, double bottom,
            Consumer<Graphics2D> drawing) {
        int centreX = (int) Math.ceil(-left * device) + PADDING;
        int centreY = (int) Math.ceil(-top * device) + PADDING;
        int width = Math.max(1, centreX + (int) Math.ceil(right * device) + PADDING);
        int height = Math.max(1, centreY + (int) Math.ceil(bottom * device) + PADDING);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(centreX, centreY);
        g.scale(device, device);
        drawing.accept(g);
        g.dispose();
        return new Picture(image, centreX, centreY);
    }
}
