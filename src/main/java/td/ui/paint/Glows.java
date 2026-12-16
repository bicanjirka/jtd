package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A soft round light: its colour at full strength in the middle, fading to nothing at its edge. One picture per colour
 * is kept and placed at any size and strength, since filling a gradient again for every light every frame costs far
 * more than placing a picture. A glow sets its own strength, so it is never painted under a fading composite. The
 * pictures are kept in the {@link KeptPictures} of the paint that places them.
 * <p>
 * Scaling that picture up costs several times what placing one already its size does, so a glow whose size comes
 * again, in the same paint of the board or the next, is also kept at that size and placed on a whole device pixel. A
 * glow that grows or shrinks frame by frame never comes again, and is scaled every time. A large one is then scaled from a
 * picture so large that a step from one of its pixels to the next can't be seen, which needs no smoothing, and smoothing
 * is most of what scaling costs.
 */
public final class Glows {

    /** The kept picture's radius in pixels: enough that a large glow, scaled up, still looks smooth. */
    private static final int KEPT_RADIUS = 48;
    private static final int MOST_KEPT = 256;
    /** In device pixels: a glow larger than this is scaled unsmoothed, from a picture of {@link #LARGE_RADIUS}. */
    private static final float LARGE_FROM = 96;
    /** A radius at which a glow at full strength loses no more than one step of 255 from a pixel to the next. */
    private static final int LARGE_RADIUS = 256;
    private static final int MOST_LARGE = 12;
    private static final int MOST_SIZED = 512;
    private static final long SIZED_PIXEL_BUDGET = 8_000_000L;
    /** Sizes seen in still paints, which never turn to the next paint, are forgotten past this many. */
    private static final int MOST_SEEN = 1024;
    /** What scaling a glow costs per device pixel of its picture, roughly: what sizing one spends of a paint's allowance. */
    private static final long NANOS_PER_PIXEL = 8;

    private static final KeptPictures.Part<Kept> KEPT = KeptPictures.Part.of(_ -> new Kept());

    private Glows() {
    }

    /** A glow's colour and its radius in device pixels: one sized picture. */
    private record Sized(int rgb, float deviceRadius) {
    }

    /** What one painter keeps of glows: a picture per colour, those sized, and the sizes seen lately. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Kept {

        private final Map<Integer, BufferedImage> pictures = new HashMap<>();
        private final PictureShelf<Integer> large = PictureShelf.of(MOST_LARGE, Long.MAX_VALUE);
        private final PictureShelf<Sized> sized = PictureShelf.of(MOST_SIZED, SIZED_PIXEL_BUDGET);
        private Set<Sized> seen = new HashSet<>();
        private Set<Sized> seenBefore = new HashSet<>();
        private long seenInPaint = -1;

        BufferedImage picture(int rgb) {
            BufferedImage picture = this.pictures.get(rgb);
            if (picture == null) {
                if (this.pictures.size() >= MOST_KEPT) {
                    this.pictures.clear();
                }
                picture = draw(rgb, KEPT_RADIUS);
                this.pictures.put(rgb, picture);
            }
            return picture;
        }

        /** The large picture of {@code rgb}, if it is kept or may be painted now. */
        Optional<Picture> large(KeptPictures kept, int rgb) {
            Optional<Picture> shown = this.large.shown(rgb);
            if (shown.isPresent() || !kept.allowance().affords(4L * LARGE_RADIUS * LARGE_RADIUS * NANOS_PER_PIXEL)) {
                return shown;
            }
            long start = System.nanoTime();
            Picture made = new Picture(draw(rgb, LARGE_RADIUS), LARGE_RADIUS, LARGE_RADIUS);
            kept.allowance().spend(System.nanoTime() - start);
            this.large.keep(rgb, made);
            return Optional.of(made);
        }

        /**
         * Paints the picture of {@code glow} at its size round {@code x, y} on {@code g2}, which draws in {@code board}'s
         * pixels, if it is kept or its size came before and it may be kept now; answers whether it did.
         */
        boolean paintedSized(Graphics2D g2, KeptPictures kept, Sized glow, BufferedImage picture, double x, double y,
                             AffineTransform board) {
            Optional<Picture> sized = this.sized(kept, glow, picture);
            if (sized.isEmpty()) {
                return false;
            }
            Picture shown = sized.get();
            long deviceX = Math.round(board.getTranslateX() + board.getScaleX() * x);
            long deviceY = Math.round(board.getTranslateY() + board.getScaleY() * y);
            g2.setTransform(new AffineTransform());
            g2.drawImage(shown.image(), (int) deviceX - shown.centreX(), (int) deviceY - shown.centreY(), null);
            return true;
        }

        /** The picture of {@code glow} at its size, if it is kept or its size came before and it may be kept now. */
        private Optional<Picture> sized(KeptPictures kept, Sized glow, BufferedImage picture) {
            if (this.seenInPaint != kept.boardPaints()) {
                this.seenInPaint = kept.boardPaints();
                Set<Sized> before = this.seenBefore;
                this.seenBefore = this.seen;
                this.seen = before;
                this.seen.clear();
            } else if (this.seen.size() >= MOST_SEEN) {
                this.seen.clear();
            }
            Optional<Picture> shown = this.sized.shown(glow);
            if (shown.isPresent()) {
                return shown;
            }
            boolean again = !this.seen.add(glow) || this.seenBefore.contains(glow);
            int half = (int) Math.ceil(glow.deviceRadius()) + 1;
            long pixels = 4L * half * half;
            if (!again || !kept.allowance().affords(pixels * NANOS_PER_PIXEL)) {
                return Optional.empty();
            }
            long start = System.nanoTime();
            Picture made = drawSized(picture, glow.deviceRadius(), half);
            kept.allowance().spend(System.nanoTime() - start);
            this.sized.keep(glow, made);
            return Optional.of(made);
        }
    }

    /** A glow of {@code color} {@code radius} board pixels round {@code x, y}, at {@code alpha} of its strength. */
    public static void paint(Graphics2D g2, double x, double y, double radius, Color color, double alpha) {
        if (radius <= 0 || alpha <= 0) {
            return;
        }
        int rgb = color.getRGB() & 0xffffff;
        KeptPictures pictures = KeptPictures.current();
        Kept kept = pictures.part(KEPT);
        BufferedImage picture = kept.picture(rgb);
        Composite composite = g2.getComposite();
        float strength = (float) Math.min(1, alpha * color.getAlpha() / 255.0);
        AffineTransform board = g2.getTransform();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, strength));
        // A sized picture is the scaled one already scaled, so only where it is scaled smoothly can it stand in.
        boolean smooth = KeptPictures.plain(board)
                && g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION) == RenderingHints.VALUE_INTERPOLATION_BILINEAR;
        float deviceRadius = (float) (radius * board.getScaleX());
        if (!smooth || !kept.paintedSized(g2, pictures, new Sized(rgb, deviceRadius), picture, x, y, board)) {
            Optional<Picture> large = smooth && deviceRadius > LARGE_FROM ? kept.large(pictures, rgb) : Optional.empty();
            large.ifPresentOrElse(unsmoothed -> {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                drawScaled(g2, unsmoothed.image(), x, y, radius);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            }, () -> drawScaled(g2, picture, x, y, radius));
        }
        g2.setTransform(board);
        g2.setComposite(composite);
    }

    /** {@code picture}, a whole glow, scaled to {@code radius} round {@code x, y}; leaves {@code g2} scaled. */
    private static void drawScaled(Graphics2D g2, BufferedImage picture, double x, double y, double radius) {
        g2.translate(x - radius, y - radius);
        g2.scale(radius * 2 / picture.getWidth(), radius * 2 / picture.getHeight());
        g2.drawImage(picture, 0, 0, null);
    }

    private static BufferedImage draw(int rgb, int radius) {
        BufferedImage image = new BufferedImage(radius * 2, radius * 2, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color color = new Color(rgb);
        g.setPaint(new RadialGradientPaint(radius, radius, radius, new float[] {0f, 1f},
                new Color[] {color, new Color(rgb & 0xffffff, true)}));
        g.fill(new Ellipse2D.Double(0, 0, radius * 2, radius * 2));
        g.dispose();
        return image;
    }

    /** {@code picture} scaled to {@code deviceRadius}, centred in a square {@code half} device pixels from its middle. */
    private static Picture drawSized(BufferedImage picture, float deviceRadius, int half) {
        BufferedImage image = new BufferedImage(half * 2, half * 2, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.translate(half - deviceRadius, half - deviceRadius);
        g.scale(deviceRadius / KEPT_RADIUS, deviceRadius / KEPT_RADIUS);
        g.drawImage(picture, 0, 0, null);
        g.dispose();
        return new Picture(image, half, half);
    }
}
