package td.ui.paint;

import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.util.ThreadConfined;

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
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pictures of the ground patches that stay as they are from frame to frame, each drawn once into an image the size of
 * the patch on screen and placed whole while it stays the same. A patch is kept only while frames still draw it. A
 * picture is kept by its discs' places and radii alone, so only what lies still, and is told by those, may be drawn
 * into it.
 * <p>
 * A patch that changes is drawn again into the picture of one that has gone, when one is large enough: a fresh image
 * the size of a patch every time one changes would cost more than drawing into it.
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
    private static final long SPARE_PIXELS = 8_000_000L;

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
    }

    /**
     * How the board is seen: a cell's pixels, the zoom, and in {@code steps} where in its pixel the board starts,
     * across and down, in steps of a pixel.
     */
    private record View(int unit, double scale, long steps) {
    }

    /** A picture and the part of it the patch fills, placed at {@code deviceX, deviceY}. */
    private record Kept(BufferedImage image, Rectangle placed) {
    }

    private record Spare(BufferedImage image, int sinceFrames) {
    }

    /** Paints {@code patch} as {@code layer} has it, from its kept picture when it has one. */
    public void paint(Graphics2D g2, ZonePatchDraw patch, int unit, Layer layer) {
        if (patch.discs().isEmpty()) {
            return;
        }
        AffineTransform board = g2.getTransform();
        boolean plain = board.getShearX() == 0 && board.getShearY() == 0 && board.getScaleX() > 0
                && Math.abs(board.getScaleX() - board.getScaleY()) < 1e-6;
        if (!plain) {
            paintUnkept(g2, patch, unit, layer);
            return;
        }
        long steps = Math.round(fraction(board.getTranslateX()) * TRANSLATE_STEPS) * (TRANSLATE_STEPS + 1)
                + Math.round(fraction(board.getTranslateY()) * TRANSLATE_STEPS);
        Key key = Key.of(patch, new View(unit, board.getScaleX(), steps));
        Kept picture = this.drawn.get(key);
        if (picture == null) {
            picture = this.kept.get(key);
            if (picture == null) {
                picture = this.draw(board, patch, unit, layer);
            }
            this.drawn.put(key, picture);
        }
        g2.setTransform(new AffineTransform());
        Rectangle at = picture.placed();
        g2.drawImage(picture.image(), at.x, at.y, at.x + at.width, at.y + at.height, 0, 0, at.width, at.height, null);
        g2.setTransform(board);
    }

    /** Forgets the pictures this frame didn't draw, keeping their images to draw changed patches into. */
    public void endFrame() {
        List<Spare> aged = new ArrayList<>(this.spares.size());
        for (Spare spare : this.spares) {
            if (spare.sinceFrames() < SPARE_FRAMES) {
                aged.add(new Spare(spare.image(), spare.sinceFrames() + 1));
            }
        }
        this.spares.clear();
        this.kept.forEach((key, gone) -> {
            if (!this.drawn.containsKey(key)) {
                this.spares.add(new Spare(gone.image(), 0));
            }
        });
        this.spares.addAll(aged);
        long pixels = 0;
        for (Iterator<Spare> it = this.spares.iterator(); it.hasNext(); ) {
            BufferedImage image = it.next().image();
            pixels += (long) image.getWidth() * image.getHeight();
            if (pixels > SPARE_PIXELS) {
                it.remove();
            }
        }
        this.kept = this.drawn;
        this.drawn = new HashMap<>();
    }

    private Kept draw(AffineTransform board, ZonePatchDraw patch, int unit, Layer layer) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (ZoneDraw zone : patch.discs()) {
            float r = zone.radius();
            minX = Math.min(minX, zone.centerX() - r);
            minY = Math.min(minY, zone.centerY() - r);
            maxX = Math.max(maxX, zone.centerX() + r);
            maxY = Math.max(maxY, zone.centerY() + r);
        }
        double scale = board.getScaleX();
        int deviceX = (int) Math.floor(board.getTranslateX() + scale * minX) - PADDING;
        int deviceY = (int) Math.floor(board.getTranslateY() + scale * minY) - PADDING;
        int width = Math.max(1, (int) Math.ceil(scale * (maxX - minX)) + PADDING * 2 + 1);
        int height = Math.max(1, (int) Math.ceil(scale * (maxY - minY)) + PADDING * 2 + 1);
        double originX = board.getTranslateX() - deviceX;
        double originY = board.getTranslateY() - deviceY;
        List<ZoneDraw> discs = patch.discs();
        float[] placed = new float[discs.size() * 3];
        for (int i = 0; i < discs.size(); i++) {
            ZoneDraw disc = discs.get(i);
            placed[i * 3] = (float) (originX + scale * disc.centerX());
            placed[i * 3 + 1] = (float) (originY + scale * disc.centerY());
            placed[i * 3 + 2] = (float) (scale * disc.radius());
        }
        BufferedImage image = this.spareFor(width, height);
        image.getRaster().setDataElements(0, 0, width, height,
                this.rasterizer.fill(width, height, placed, discs.size(), layer.field().ramp(unit, scale)));
        layer.lying().ifPresent(lying -> {
            Graphics2D g = image.createGraphics();
            g.clipRect(0, 0, width, height);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(originX, originY);
            g.scale(scale, scale);
            lying.draw(g, patch, unit);
            g.dispose();
        });
        return new Kept(image, new Rectangle(deviceX, deviceY, width, height));
    }

    /** The smallest spare picture that holds {@code width} by {@code height} without much waste, or a new one. */
    private BufferedImage spareFor(int width, int height) {
        long area = (long) width * height;
        int best = -1;
        long bestArea = Long.MAX_VALUE;
        for (int i = 0; i < this.spares.size(); i++) {
            BufferedImage image = this.spares.get(i).image();
            long spareArea = (long) image.getWidth() * image.getHeight();
            if (image.getWidth() >= width && image.getHeight() >= height && spareArea <= area * SPARE_WASTE
                    && spareArea < bestArea) {
                best = i;
                bestArea = spareArea;
            }
        }
        return best < 0 ? new BufferedImage(sized(width), sized(height), BufferedImage.TYPE_INT_ARGB_PRE)
                : this.spares.remove(best).image();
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

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
