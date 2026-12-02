package td.ui.paint;

import td.ui.render.ZoneArcDraw;
import td.ui.render.ZoneDraw;
import td.ui.render.ZonePatchDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pictures of the ground patches that stay as they are from frame to frame, each drawn once into an image the size of
 * the patch on screen and placed whole while it stays the same. A patch is kept only while frames still draw it. What
 * its drawing reads of a disc's clock is drawn as it was when kept, so only what lies still may be drawn into it.
 * <p>
 * A patch that changes is drawn again into the picture of one that has gone, when one is large enough: a fresh image
 * the size of a patch every time one changes would cost more than drawing into it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class KeptPatches {

    private static final int PADDING = 3;
    private static final long TRANSLATE_STEPS = 16;
    /** A spare picture is taken for a patch only if it is at most this many times the patch's area. */
    private static final int SPARE_WASTE = 2;
    /** Spare pictures not taken within this many frames are let go, and never more than this many pixels are spare. */
    private static final int SPARE_FRAMES = 30;
    private static final long SPARE_PIXELS = 8_000_000L;

    private Map<Key, Kept> kept = new HashMap<>();
    private Map<Key, Kept> drawn = new HashMap<>();
    private final List<Spare> spares = new ArrayList<>();

    /** Draws a patch's still layer: what lies on it, {@code unit} pixels to a cell. */
    @FunctionalInterface
    public interface Drawing {
        void draw(Graphics2D g2, ZonePatchDraw patch, int unit);
    }

    /** A patch without its discs' clock: a kept picture holds only what lies still. */
    /** {@code steps} holds where in its pixel the board starts, across and down, in steps of a pixel. */
    private record Key(ZonePatchDraw still, int unit, double scale, long steps) {
    }

    /** A picture and the part of it the patch fills, placed at {@code deviceX, deviceY}. */
    private record Kept(BufferedImage image, Rectangle placed) {
    }

    private record Spare(BufferedImage image, int sinceFrames) {
    }

    /** Paints {@code patch} as {@code drawing} draws it, from its kept picture when it has one. */
    public void paint(Graphics2D g2, ZonePatchDraw patch, int unit, double reach, Drawing drawing) {
        AffineTransform board = g2.getTransform();
        boolean plain = board.getShearX() == 0 && board.getShearY() == 0 && board.getScaleX() > 0
                && Math.abs(board.getScaleX() - board.getScaleY()) < 1e-6;
        if (!plain || patch.discs().isEmpty()) {
            drawing.draw(g2, patch, unit);
            return;
        }
        double scale = board.getScaleX();
        long steps = Math.round(fraction(board.getTranslateX()) * TRANSLATE_STEPS) * (TRANSLATE_STEPS + 1)
                + Math.round(fraction(board.getTranslateY()) * TRANSLATE_STEPS);
        Key key = new Key(still(patch), unit, scale, steps);
        Kept picture = this.drawn.get(key);
        if (picture == null) {
            picture = this.kept.get(key);
            if (picture == null) {
                picture = this.draw(board, key.still(), unit, reach, drawing);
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
        Set<Kept> stillDrawn = Collections.newSetFromMap(new IdentityHashMap<>());
        stillDrawn.addAll(this.drawn.values());
        List<Spare> aged = new ArrayList<>(this.spares.size());
        for (Spare spare : this.spares) {
            if (spare.sinceFrames() < SPARE_FRAMES) {
                aged.add(new Spare(spare.image(), spare.sinceFrames() + 1));
            }
        }
        this.spares.clear();
        for (Kept gone : this.kept.values()) {
            if (!stillDrawn.contains(gone)) {
                this.spares.add(new Spare(gone.image(), 0));
            }
        }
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

    private static ZonePatchDraw still(ZonePatchDraw patch) {
        List<ZoneDraw> discs = new ArrayList<>(patch.discs().size());
        for (ZoneDraw zone : patch.discs()) {
            discs.add(zone.phase() == 0f ? zone : new ZoneDraw(zone.centerX(), zone.centerY(), zone.radius(), zone.fade(), 0f));
        }
        return new ZonePatchDraw(patch.look(), discs, patch.edge());
    }

    private Kept draw(AffineTransform board, ZonePatchDraw patch, int unit, double reach, Drawing drawing) {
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
        for (ZoneArcDraw arc : patch.edge()) {
            float r = arc.radius();
            minX = Math.min(minX, arc.centerX() - r);
            minY = Math.min(minY, arc.centerY() - r);
            maxX = Math.max(maxX, arc.centerX() + r);
            maxY = Math.max(maxY, arc.centerY() + r);
        }
        double scale = board.getScaleX();
        int deviceX = (int) Math.floor(board.getTranslateX() + scale * (minX - reach)) - PADDING;
        int deviceY = (int) Math.floor(board.getTranslateY() + scale * (minY - reach)) - PADDING;
        int width = Math.max(1, (int) Math.ceil(scale * (maxX - minX + reach * 2)) + PADDING * 2 + 1);
        int height = Math.max(1, (int) Math.ceil(scale * (maxY - minY + reach * 2)) + PADDING * 2 + 1);
        BufferedImage image = this.spareFor(width, height);
        Graphics2D g = image.createGraphics();
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, width, height);
        g.setComposite(AlphaComposite.SrcOver);
        g.clipRect(0, 0, width, height);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(board.getTranslateX() - deviceX, board.getTranslateY() - deviceY);
        g.scale(scale, scale);
        drawing.draw(g, patch, unit);
        g.dispose();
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
        return best < 0 ? new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE) : this.spares.remove(best).image();
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
