package td.ui.being;

import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Picture;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;

/** Paints one picture of a being, in its coat, at the size and zoom its key names, cropped to what it painted. */
final class PicturePainter {

    private static final int PADDING = 2;
    /** A picture keeps this much clear edge when it is cropped, so a scaled one still blends into nothing at its rim. */
    private static final int CROP_MARGIN = 1;
    /** A halo's soft layers, widest first: each its share of the halo's reach and its opacity. */
    private static final float[][] HALO_LAYERS = {{1f, 0.2f}, {0.65f, 0.4f}, {0.38f, 0.82f}};
    /** The one tone every ghost is drawn in, whatever the being's own colours. */
    private static final Color GHOST_TONE = new Color(0xC4, 0xCC, 0xE0);
    private static final int GHOST_FILL_ALPHA = 90;
    private static final float GHOST_RIM_SHARE = 0.1f;
    /** How dark char lies over a body just touched by fire and over one as hot as fire gets. */
    private static final float CHAR_COOL = 0.5f;
    private static final float CHAR_HOT = 0.72f;
    /** A burning body's crisp rim, in body radii at its coolest, and how opaque each of its rims is out of 255. */
    private static final float HEAT_RIM = 0.1f;
    private static final int HEAT_RIM_ALPHA = 230;
    private static final int SOFT_RIM_ALPHA = 64;
    /**
     * A rim's stroke as a share of the body radius, and at least this many device pixels: half of it lies inside the
     * outline, which is all that shows.
     */
    private static final float RIM_SHARE = 0.4f;
    private static final float RIM_LEAST = 3f;
    /** Where along the outline's box a rim runs: from the lit top over the brow, gone before the flanks turn down. */
    private static final float RIM_FROM_ACROSS = 0.4f;
    private static final float RIM_TO_ACROSS = 0.5f;
    private static final float RIM_TO_DOWN = 0.62f;
    private static final float[] RIM_STOPS = {0f, 0.7f, 1f};
    /** How far a rim's hue, at full brightness, is lifted toward white: brighter than anything on the body. */
    private static final double RIM_LIFT = 0.35;
    /** A side lit by a blast: how deep its crescent reaches in, as a share of the body radius, and how opaque it is. */
    private static final float LIT_RIM_SHARE = 0.22f;
    private static final int LIT_RIM_ALPHA = 235;

    private PicturePainter() {
    }

    static Picture painted(Being being, PictureKey key, float device, long seed) {
        float scale = BeingPictures.keptScale(key.scaleSteps());
        double facing = BeingPictures.facingRadians(key.facing(), key.facings());
        Shape silhouette = BeingPainter.silhouette(being, facing, scale, seed);
        Rectangle2D reach = BeingPainter.bounds(being, silhouette, facing, scale);
        if (key.coat().reach() > 0f) {
            double out = key.coat().reach() * scale / 2 + 1;
            reach = new Rectangle2D.Double(reach.getX() - out, reach.getY() - out, reach.getWidth() + out * 2,
                    reach.getHeight() + out * 2);
        }
        int centreX = (int) Math.ceil(-reach.getMinX() * device) + PADDING;
        int centreY = (int) Math.ceil(-reach.getMinY() * device) + PADDING;
        int width = centreX + (int) Math.ceil(reach.getMaxX() * device) + PADDING;
        int height = centreY + (int) Math.ceil(reach.getMaxY() * device) + PADDING;
        BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(centreX, centreY);
        g.scale(device, device);
        switch (key.coat()) {
            case Skin.SOLID -> BeingPainter.paint(g, being, facing, scale, key.light(), seed);
            case Skin.GHOST -> ghost(g, BeingPainter.contour(being, facing, scale, seed),
                    Math.max(1f / device, scale * GHOST_RIM_SHARE));
            case Halo halo -> halo(g, BeingPainter.contour(being, facing, scale, seed), new Color(halo.rgb()),
                    halo.reach() * scale);
            case Heat heat -> heat(g, being, facing, scale, key.light(), seed, heat);
            case Rimmed rimmed -> {
                BeingPainter.paint(g, being, facing, scale, key.light(), seed);
                crest(g, BeingPainter.contour(being, facing, scale, seed), new Color(rimmed.rgb()),
                        Math.max(RIM_LEAST / device, scale * RIM_SHARE));
            }
            case Flat flat -> {
                g.setColor(new Color(flat.rgb()));
                g.fill(BeingPainter.contour(being, facing, scale, seed));
            }
            case Lit lit -> litSide(g, BeingPainter.contour(being, facing, scale, seed), lit.towardRadians(),
                    Math.max(RIM_LEAST / device, scale * LIT_RIM_SHARE));
        }
        g.dispose();
        return cropped(image, centreX, centreY);
    }

    /**
     * The lit side alone of a being whose kept {@code outline} is in board pixels round its ground centre, at a body
     * radius of {@code scale}: laid over the being's own picture, it needs none of the being's painting.
     */
    static Picture lit(Shape outline, Lit lit, float scale, float device) {
        Rectangle2D reach = outline.getBounds2D();
        int centreX = (int) Math.ceil(-reach.getMinX() * device) + PADDING;
        int centreY = (int) Math.ceil(-reach.getMinY() * device) + PADDING;
        int width = centreX + (int) Math.ceil(reach.getMaxX() * device) + PADDING;
        int height = centreY + (int) Math.ceil(reach.getMaxY() * device) + PADDING;
        BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(centreX, centreY);
        g.scale(device, device);
        litSide(g, new Area(outline), lit.towardRadians(), Math.max(RIM_LEAST / device, scale * LIT_RIM_SHARE));
        g.dispose();
        return new Picture(image, centreX, centreY);
    }

    /** A being whose kept {@code outline} is in board pixels round its ground centre, filled in {@code color}. */
    static Picture flat(Shape outline, Color color, float device) {
        Rectangle2D reach = outline.getBounds2D();
        int centreX = (int) Math.ceil(-reach.getMinX() * device) + PADDING;
        int centreY = (int) Math.ceil(-reach.getMinY() * device) + PADDING;
        int width = centreX + (int) Math.ceil(reach.getMaxX() * device) + PADDING;
        int height = centreY + (int) Math.ceil(reach.getMaxY() * device) + PADDING;
        BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(centreX, centreY);
        g.scale(device, device);
        g.setColor(color);
        g.fill(outline);
        g.dispose();
        return new Picture(image, centreX, centreY);
    }

    /** {@code image} without the clear rows and columns round what was painted in it. */
    private static Picture cropped(BufferedImage image, int centreX, int centreY) {
        Raster raster = image.getRaster();
        int width = image.getWidth();
        int height = image.getHeight();
        int[] row = new int[width];
        int left = width;
        int right = -1;
        int top = height;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            raster.getDataElements(0, y, width, 1, row);
            for (int x = 0; x < width; x++) {
                if (row[x] >>> 24 != 0) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = y;
                }
            }
        }
        if (right < 0) {
            return new Picture(image, centreX, centreY);
        }
        left = Math.max(0, left - CROP_MARGIN);
        top = Math.max(0, top - CROP_MARGIN);
        int keptWidth = Math.min(width - 1, right + CROP_MARGIN) - left + 1;
        int keptHeight = Math.min(height - 1, bottom + CROP_MARGIN) - top + 1;
        if (keptWidth == width && keptHeight == height) {
            return new Picture(image, centreX, centreY);
        }
        BufferedImage kept = new BufferedImage(keptWidth, keptHeight, BufferedImage.TYPE_INT_ARGB_PRE);
        kept.getRaster().setDataElements(0, 0, raster.createChild(left, top, keptWidth, keptHeight, 0, 0, null));
        return new Picture(kept, centreX - left, centreY - top);
    }

    /** Soft strokes of {@code whole}'s edge, widest faintest, {@code reach} pixels out, then its inside cut away. */
    private static void halo(Graphics2D g, Area whole, Color color, float reach) {
        for (float[] layer : HALO_LAYERS) {
            g.setStroke(new BasicStroke(reach * layer[0], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(layer[1] * 255)));
            g.draw(whole);
        }
        g.setComposite(AlphaComposite.DstOut);
        g.setColor(Color.BLACK);
        g.fill(whole);
    }

    /**
     * A burning being: the being darkened by char, the hotter the darker, and ringed by its heat's rim, a soft wide
     * stroke under a crisp one that thickens as it heats.
     */
    private static void heat(Graphics2D g, Being being, double facing, float scale, SceneLight light, long seed, Heat heat) {
        BeingPainter.paint(g, being, facing, scale, light, seed);
        Area whole = BeingPainter.contour(being, facing, scale, seed);
        float share = heat.share();
        g.setColor(ColorAlpha.withAlpha(EffectLooks.color(EffectLook.CHAR),
                Math.round((CHAR_COOL + (CHAR_HOT - CHAR_COOL) * share) * 255)));
        g.fill(whole);
        Color rim = heat.rim();
        g.setStroke(new BasicStroke(Heat.SOFT_RIM * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(rim, SOFT_RIM_ALPHA));
        g.draw(whole);
        g.setStroke(new BasicStroke(Math.max(1f, HEAT_RIM * scale * (1 + share)), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(rim, HEAT_RIM_ALPHA));
        g.draw(whole);
    }

    /**
     * A crisp line of {@code color} on the lit top of {@code whole}, on the inner edge of its outline so a glow round the
     * outline never covers it: strongest at its top, gone before the flanks turn down, so it reads as a lit edge, never
     * a ring.
     */
    private static void crest(Graphics2D g, Area whole, Color color, float width) {
        Rectangle2D box = whole.getBounds2D();
        double up = 255.0 / Math.max(1, Math.max(color.getRed(), Math.max(color.getGreen(), color.getBlue())));
        Color full = new Color((int) Math.min(255, color.getRed() * up), (int) Math.min(255, color.getGreen() * up),
                (int) Math.min(255, color.getBlue() * up));
        Color lit = BeingPainter.mix(full, Color.WHITE, RIM_LIFT);
        Shape clip = g.getClip();
        g.clip(whole);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new LinearGradientPaint((float) (box.getMinX() + box.getWidth() * RIM_FROM_ACROSS), (float) box.getMinY(),
                (float) (box.getMinX() + box.getWidth() * RIM_TO_ACROSS),
                (float) (box.getMinY() + box.getHeight() * RIM_TO_DOWN), RIM_STOPS,
                new Color[] {lit, lit, new Color(lit.getRed(), lit.getGreen(), lit.getBlue(), 0)}));
        g.draw(whole);
        g.setClip(clip);
    }

    /**
     * The side of {@code whole} that faces a light toward {@code towardRadians}: the crescent its outline leaves when
     * moved {@code depth} pixels away from the light, filled in the light's colour.
     */
    private static void litSide(Graphics2D g, Area whole, double towardRadians, float depth) {
        Area crescent = new Area(whole);
        crescent.subtract(whole.createTransformedArea(AffineTransform.getTranslateInstance(-Math.cos(towardRadians) * depth,
                -Math.sin(towardRadians) * depth)));
        g.setColor(ColorAlpha.withAlpha(EffectLooks.color(EffectLook.NUKE_LIGHT), LIT_RIM_ALPHA));
        g.fill(crescent);
    }

    /** A hidden being: its silhouette in one pale tone, no light or shadow, its edge drawn whole. */
    private static void ghost(Graphics2D g, Area whole, float rim) {
        g.setColor(new Color(GHOST_TONE.getRed(), GHOST_TONE.getGreen(), GHOST_TONE.getBlue(), GHOST_FILL_ALPHA));
        g.fill(whole);
        g.setColor(GHOST_TONE);
        g.setStroke(new BasicStroke(rim, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(whole);
    }
}
