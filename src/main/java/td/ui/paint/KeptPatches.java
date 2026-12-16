package td.ui.paint;

import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pictures of the ground patches that stay as they are from frame to frame, each drawn once into an image and placed
 * whole while it stays the same. A patch is kept only while frames still draw it. A picture is kept by its discs'
 * places and radii alone, so only what lies still, and is told by those, may be drawn into it.
 * <p>
 * A patch that gains or loses discs keeps the picture it had: beside its image a picture holds how deep in the patch
 * each pixel lies, so only where a disc came or went is filled again, and it has room round its patch for the patch to
 * grow into. A patch that outgrows the room takes what it had over into a larger picture. A patch new to the board is
 * drawn into the picture of one that has gone, when one is large enough: a fresh image the size of a patch costs more
 * than drawing into it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class KeptPatches {

    private static final int PADDING = 2;
    private static final long TRANSLATE_STEPS = 16;
    /** Pictures come in sizes of this many pixels a side, so a patch that grew a little still fits one let go. */
    private static final int SIZE_STEP = 64;
    /** A spare picture is taken for a patch only if it is at most this many times the patch's area. */
    private static final int SPARE_WASTE = 3;
    /** Spare pictures not taken within this many frames are let go, and never more than this many pixels are spare. */
    private static final int SPARE_FRAMES = 30;
    private static final long SPARE_PIXELS = 5_000_000L;
    /** A picture has this share of its patch's width and height as room on every side. */
    private static final int ROOM_SHARE = 8;

    private final DiscUnionRasterizer rasterizer = new DiscUnionRasterizer();
    private final List<Spare> spares = new ArrayList<>();

    private Map<Key, Kept> kept = new HashMap<>();
    private Map<Key, Kept> drawn = new HashMap<>();

    /** Draws what lies on a patch's field, {@code unit} pixels to a cell. It may read only where the discs lie. */
    @FunctionalInterface
    public interface Drawing {
        void draw(Graphics2D g2, ZonePatchDraw patch, int unit);
    }

    /** A patch's still layer: its field, and what lies on it if anything does. */
    public record Layer(FieldRule field, Optional<Drawing> lying) {

        public static Layer of(FieldRule field) {
            return new Layer(field, Optional.empty());
        }

        public static Layer of(FieldRule field, Drawing lying) {
            return new Layer(field, Optional.of(lying));
        }
    }

    /**
     * What a kept picture shows: a look's discs at a zoom. {@code discs} holds each disc's centre and radius, three
     * numbers a disc, in a buffer because a buffer is equal to another by its numbers.
     */
    private record Key(ZoneLook look, FloatBuffer discs, View view) {

        static Key of(ZonePatchDraw patch, View view) {
            List<ZoneDraw> discs = patch.discs();
            float[] numbers = new float[discs.size() * 3];
            for (int i = 0; i < discs.size(); i++) {
                ZoneDraw disc = discs.get(i);
                numbers[i * 3] = disc.centerX();
                numbers[i * 3 + 1] = disc.centerY();
                numbers[i * 3 + 2] = disc.radius();
            }
            return new Key(patch.look(), FloatBuffer.wrap(numbers), view);
        }

        int count() {
            return this.discs.limit() / 3;
        }

        /** Whether {@code other} is the same look seen the same way, so a picture of one can become the other's. */
        boolean isAkin(Key other) {
            return this.look == other.look && this.view.equals(other.view);
        }

        /** Whether this key's disc {@code index} is one of {@code other}'s too. */
        boolean sharesDisc(int index, Key other) {
            float x = this.discs.get(index * 3);
            float y = this.discs.get(index * 3 + 1);
            float radius = this.discs.get(index * 3 + 2);
            for (int at = 0; at < other.discs.limit(); at += 3) {
                if (other.discs.get(at) == x && other.discs.get(at + 1) == y && other.discs.get(at + 2) == radius) {
                    return true;
                }
            }
            return false;
        }

        int sharedWith(Key other) {
            int shared = 0;
            for (int i = 0; i < this.count(); i++) {
                if (this.sharesDisc(i, other)) {
                    shared++;
                }
            }
            return shared;
        }
    }

    /**
     * How the board is seen: a cell's pixels, the zoom, and where in its pixel the board starts, across and down, in
     * steps of a pixel.
     */
    private record View(int unit, double scale, long across, long down) {
    }

    /**
     * A picture, the part of the board it holds from its corner on, and the part of that its patch fills, both in
     * device pixels from the board's whole-pixel corner. All it holds is true to its depths, the room round the patch too.
     */
    private record Kept(Canvas canvas, Rectangle held, Rectangle placed) {
    }

    /** An image and, a row of the image to a row, how deep in its patch each pixel lies. */
    private record Canvas(BufferedImage image, short[] depths) {

        static Canvas holding(int width, int height) {
            BufferedImage image = new BufferedImage(sized(width), sized(height), BufferedImage.TYPE_INT_ARGB_PRE);
            return new Canvas(image, new short[image.getWidth() * image.getHeight()]);
        }

        int stride() {
            return this.image.getWidth();
        }
    }

    private record Spare(Canvas canvas, int sinceFrames) {
    }

    /** Paints {@code patch} as {@code layer} has it, from its kept picture when it has one. */
    public void paint(Graphics2D g2, ZonePatchDraw patch, int unit, Layer layer) {
        if (patch.discs().isEmpty()) {
            return;
        }
        AffineTransform board = g2.getTransform();
        if (!KeptPictures.plain(board)) {
            paintUnkept(g2, patch, unit, layer);
            return;
        }
        int left = (int) Math.floor(board.getTranslateX());
        int top = (int) Math.floor(board.getTranslateY());
        // A picture is drawn and placed from the board's whole-pixel corner, so it follows a board that moves.
        AffineTransform inBoard = new AffineTransform(board.getScaleX(), 0, 0, board.getScaleY(),
                board.getTranslateX() - left, board.getTranslateY() - top);
        long across = Math.round(inBoard.getTranslateX() * TRANSLATE_STEPS);
        long down = Math.round(inBoard.getTranslateY() * TRANSLATE_STEPS);
        Key key = Key.of(patch, new View(unit, board.getScaleX(), across, down));
        Kept picture = this.drawn.get(key);
        if (picture == null) {
            picture = this.kept.get(key);
            if (picture == null) {
                picture = this.draw(inBoard, key, patch, unit, layer);
            }
            this.drawn.put(key, picture);
        }
        g2.setTransform(new AffineTransform());
        Rectangle at = picture.placed();
        int fromX = at.x - picture.held().x;
        int fromY = at.y - picture.held().y;
        int x = left + at.x;
        int y = top + at.y;
        g2.drawImage(picture.canvas().image(), x, y, x + at.width, y + at.height, fromX, fromY,
                fromX + at.width, fromY + at.height, null);
        g2.setTransform(board);
    }

    /**
     * Keeps the picture of {@code patch} another frame without painting it: for a patch laid in a larger picture the size
     * of the board at {@code zoom}, so a disc that comes or goes there is all that is filled again.
     */
    public void keep(ZonePatchDraw patch, int unit, double zoom) {
        Key key = Key.of(patch, new View(unit, zoom, 0, 0));
        Kept picture = this.kept.get(key);
        if (picture != null) {
            this.drawn.put(key, picture);
        }
    }

    /** Forgets the pictures this frame didn't draw or keep, keeping their images to draw changed patches into. */
    public void endFrame() {
        List<Spare> aged = new ArrayList<>(this.spares.size());
        for (Spare spare : this.spares) {
            if (spare.sinceFrames() < SPARE_FRAMES) {
                aged.add(new Spare(spare.canvas(), spare.sinceFrames() + 1));
            }
        }
        this.spares.clear();
        this.kept.forEach((key, gone) -> {
            if (!this.drawn.containsKey(key)) {
                this.spares.add(new Spare(gone.canvas(), 0));
            }
        });
        this.spares.addAll(aged);
        long pixels = 0;
        for (Iterator<Spare> it = this.spares.iterator(); it.hasNext(); ) {
            BufferedImage image = it.next().canvas().image();
            pixels += (long) image.getWidth() * image.getHeight();
            if (pixels > SPARE_PIXELS) {
                it.remove();
            }
        }
        this.kept = this.drawn;
        this.drawn = new HashMap<>();
    }

    /**
     * The picture of a patch no picture is kept for: the picture of the kept patch it came of, filled again only where
     * a disc came or went, or one filled whole. What lies on a field is drawn over all of it, so a field with
     * something lying on it is always filled whole.
     */
    private Kept draw(AffineTransform board, Key key, ZonePatchDraw patch, int unit, Layer layer) {
        double scale = board.getScaleX();
        FieldRule.Ramp ramp = layer.field().ramp(unit, scale);
        Rectangle placed = placing(board, patch.discs());
        Optional<Key> before = layer.lying().isEmpty() ? this.keptBefore(key) : Optional.empty();
        Kept picture = before.map(old -> this.changed(board, old, key, placed, ramp))
                .orElseGet(() -> this.filled(board, key, placed, ramp));
        layer.lying().ifPresent(lying -> {
            Rectangle held = picture.held();
            Graphics2D g = picture.canvas().image().createGraphics();
            g.clipRect(0, 0, held.width, held.height);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(board.getTranslateX() - held.x, board.getTranslateY() - held.y);
            g.scale(scale, scale);
            lying.draw(g, patch, unit);
            g.dispose();
        });
        return picture;
    }

    /** The kept patch this frame hasn't drawn that shares the most discs with {@code key}'s, seen the same way. */
    private Optional<Key> keptBefore(Key key) {
        Key best = null;
        int most = 0;
        for (Key old : this.kept.keySet()) {
            if (old.isAkin(key) && !this.drawn.containsKey(old)) {
                int shared = key.sharedWith(old);
                if (shared > most) {
                    best = old;
                    most = shared;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * The picture kept under {@code before}, made {@code key}'s: where a disc went, the discs that reach there are
     * filled again; where one came, it alone is filled over what lies there. Discs that came or went close together
     * are seen to as one part of the picture, so a cluster that changed all over is filled once, not once a disc.
     */
    private Kept changed(AffineTransform board, Key before, Key key, Rectangle placed, FieldRule.Ramp ramp) {
        Kept old = this.kept.remove(before);
        boolean fits = old.held().contains(placed);
        Rectangle held = fits ? old.held() : roomRound(placed);
        Canvas canvas = fits ? old.canvas() : this.moved(old, held);
        Rectangle whole = new Rectangle(0, 0, held.width, held.height);
        float[] now = inPicture(board, held, key);
        float[] was = inPicture(board, held, before);
        List<Rectangle> left = new ArrayList<>();
        for (int gone = 0; gone < before.count(); gone++) {
            if (!before.sharesDisc(gone, key)) {
                join(left, boxOf(was, gone).intersection(whole));
            }
        }
        for (Rectangle part : left) {
            for (int y = part.y; y < part.y + part.height; y++) {
                Arrays.fill(canvas.depths(), y * canvas.stride() + part.x, y * canvas.stride() + part.x + part.width, (short) 0);
            }
            for (int i = 0; i < key.count(); i++) {
                if (DiscUnionRasterizer.reaches(part, now[i * 3], now[i * 3 + 1], now[i * 3 + 2])) {
                    this.rasterizer.deepen(canvas.depths(), canvas.stride(), part, now[i * 3], now[i * 3 + 1], now[i * 3 + 2], ramp);
                }
            }
        }
        List<Rectangle> parts = new ArrayList<>(left);
        for (int come = 0; come < key.count(); come++) {
            Rectangle part = boxOf(now, come).intersection(whole);
            if (!key.sharesDisc(come, before) && left.stream().noneMatch(filled -> filled.contains(part))) {
                this.rasterizer.deepen(canvas.depths(), canvas.stride(), part, now[come * 3], now[come * 3 + 1], now[come * 3 + 2], ramp);
                join(parts, part);
            }
        }
        parts.forEach(part -> this.color(canvas, part, ramp));
        return new Kept(canvas, held, placed);
    }

    /**
     * Adds {@code part} to {@code parts}, as one with every part it overlaps so far that the box round both is no more
     * to fill than the two.
     */
    private static void join(List<Rectangle> parts, Rectangle part) {
        if (part.isEmpty()) {
            return;
        }
        Rectangle joined = part;
        for (int i = 0; i < parts.size(); i++) {
            Rectangle both = joined.union(parts.get(i));
            if (area(both) <= area(joined) + area(parts.get(i))) {
                joined = both;
                parts.remove(i);
                i = -1;
            }
        }
        parts.add(joined);
    }

    private static long area(Rectangle part) {
        return (long) part.width * part.height;
    }

    /**
     * A picture for {@code held} with what the picture of {@code old} holds of it, and nothing in the rest; the
     * picture of {@code old} is let go.
     */
    private Canvas moved(Kept old, Rectangle held) {
        Canvas canvas = this.cleared(held);
        Canvas from = old.canvas();
        Rectangle shared = old.held().intersection(held);
        Rectangle to = shared.isEmpty() ? new Rectangle() : new Rectangle(shared.x - held.x, shared.y - held.y, shared.width, shared.height);
        int fromX = shared.x - old.held().x;
        int fromY = shared.y - old.held().y;
        for (int y = 0; y < to.height; y++) {
            System.arraycopy(from.depths(), (fromY + y) * from.stride() + fromX, canvas.depths(),
                    (to.y + y) * canvas.stride() + to.x, to.width);
        }
        if (!to.isEmpty()) {
            canvas.image().getRaster().setDataElements(to.x, to.y,
                    from.image().getRaster().createChild(fromX, fromY, to.width, to.height, 0, 0, null));
        }
        // The picture taken over still holds another patch's colours wherever nothing was copied.
        Graphics2D g = canvas.image().createGraphics();
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, held.width, to.y);
        g.fillRect(0, to.y + to.height, held.width, held.height - to.y - to.height);
        g.fillRect(0, to.y, to.x, to.height);
        g.fillRect(to.x + to.width, to.y, held.width - to.x - to.width, to.height);
        g.dispose();
        this.spares.add(new Spare(from, 0));
        return canvas;
    }

    private Kept filled(AffineTransform board, Key key, Rectangle placed, FieldRule.Ramp ramp) {
        Rectangle held = roomRound(placed);
        Canvas canvas = this.cleared(held);
        Rectangle whole = new Rectangle(0, 0, held.width, held.height);
        float[] now = inPicture(board, held, key);
        for (int i = 0; i < key.count(); i++) {
            this.rasterizer.deepen(canvas.depths(), canvas.stride(), whole, now[i * 3], now[i * 3 + 1], now[i * 3 + 2], ramp);
        }
        this.color(canvas, whole, ramp);
        return new Kept(canvas, held, placed);
    }

    /** What a picture round {@code placed} holds: the patch and room to grow. */
    private static Rectangle roomRound(Rectangle placed) {
        Rectangle held = new Rectangle(placed);
        held.grow(placed.width / ROOM_SHARE, placed.height / ROOM_SHARE);
        return held;
    }

    /** A picture for {@code held} with nothing deep in it yet, its colours still another's. */
    private Canvas cleared(Rectangle held) {
        Canvas canvas = this.spareFor(held.width, held.height);
        for (int y = 0; y < held.height; y++) {
            Arrays.fill(canvas.depths(), y * canvas.stride(), y * canvas.stride() + held.width, (short) 0);
        }
        return canvas;
    }

    private void color(Canvas canvas, Rectangle part, FieldRule.Ramp ramp) {
        if (!part.isEmpty()) {
            canvas.image().getRaster().setDataElements(part.x, part.y, part.width, part.height,
                    this.rasterizer.colors(canvas.depths(), canvas.stride(), part, ramp));
        }
    }

    /** The discs of {@code key} in the pixels of a picture that holds {@code held}: centre and radius, three numbers a disc. */
    private static float[] inPicture(AffineTransform board, Rectangle held, Key key) {
        double scale = board.getScaleX();
        float[] numbers = new float[key.count() * 3];
        for (int i = 0; i < key.count(); i++) {
            numbers[i * 3] = (float) (board.getTranslateX() - held.x + scale * key.discs().get(i * 3));
            numbers[i * 3 + 1] = (float) (board.getTranslateY() - held.y + scale * key.discs().get(i * 3 + 1));
            numbers[i * 3 + 2] = (float) (scale * key.discs().get(i * 3 + 2));
        }
        return numbers;
    }

    /** The pixels of a picture that disc {@code index} of {@code numbers} can reach. */
    private static Rectangle boxOf(float[] numbers, int index) {
        float radius = numbers[index * 3 + 2];
        int left = (int) Math.floor(numbers[index * 3] - radius - 1);
        int top = (int) Math.floor(numbers[index * 3 + 1] - radius - 1);
        return new Rectangle(left, top, (int) Math.ceil(numbers[index * 3] + radius + 1) - left,
                (int) Math.ceil(numbers[index * 3 + 1] + radius + 1) - top);
    }

    /** Where the picture of {@code discs} lies from the board's whole-pixel corner: their box with room for an edge's soft pixels. */
    private static Rectangle placing(AffineTransform board, List<ZoneDraw> discs) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (ZoneDraw zone : discs) {
            float r = zone.radius();
            minX = Math.min(minX, zone.centerX() - r);
            minY = Math.min(minY, zone.centerY() - r);
            maxX = Math.max(maxX, zone.centerX() + r);
            maxY = Math.max(maxY, zone.centerY() + r);
        }
        double scale = board.getScaleX();
        return new Rectangle((int) Math.floor(board.getTranslateX() + scale * minX) - PADDING,
                (int) Math.floor(board.getTranslateY() + scale * minY) - PADDING,
                Math.max(1, (int) Math.ceil(scale * (maxX - minX)) + PADDING * 2 + 1),
                Math.max(1, (int) Math.ceil(scale * (maxY - minY)) + PADDING * 2 + 1));
    }

    /** The smallest spare picture that holds {@code width} by {@code height} without much waste, or a new one. */
    private Canvas spareFor(int width, int height) {
        long area = (long) width * height;
        int best = -1;
        long bestArea = Long.MAX_VALUE;
        for (int i = 0; i < this.spares.size(); i++) {
            BufferedImage image = this.spares.get(i).canvas().image();
            long spareArea = (long) image.getWidth() * image.getHeight();
            if (image.getWidth() >= width && image.getHeight() >= height && spareArea <= area * SPARE_WASTE
                    && spareArea < bestArea) {
                best = i;
                bestArea = spareArea;
            }
        }
        return best < 0 ? Canvas.holding(width, height) : this.spares.remove(best).canvas();
    }

    private static int sized(int pixels) {
        return (pixels + SIZE_STEP - 1) / SIZE_STEP * SIZE_STEP;
    }

    /**
     * Under a transform no picture can be kept for, the patch is painted as shapes: the union of its discs filled
     * evenly with its rim round it, without the soft band.
     */
    private static void paintUnkept(Graphics2D g2, ZonePatchDraw patch, int unit, Layer layer) {
        Area union = new Area();
        for (ZoneDraw zone : patch.discs()) {
            float r = zone.radius();
            union.add(new Area(new Ellipse2D.Float(zone.centerX() - r, zone.centerY() - r, r * 2, r * 2)));
        }
        FieldRule field = layer.field();
        g2.setColor(field.centre());
        g2.fill(union);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(field.rimWidth(unit), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(field.rim(), field.rimAlpha()));
        g2.draw(union);
        g2.setStroke(stroke);
        layer.lying().ifPresent(lying -> lying.draw(g2, patch, unit));
    }
}
