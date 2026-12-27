package td.ui.being;

import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Picture;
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
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;

/**
 * Paints the pictures of a being: its plain body, and each coat from that body's kept picture and the being's kept
 * outline, so a coat costs none of the being's own painting. An outline is in board pixels round the ground centre, at a
 * body radius of {@code scale}; a picture is at a zoom of {@code device}.
 */
final class PicturePainter {

    private static final int PADDING = 2;
    /** A picture keeps this much clear edge when it is cropped, so a scaled one still blends into nothing at its rim. */
    private static final int CROP_MARGIN = 1;
    /** A halo's soft layers, widest first: each its share of the halo's reach and its opacity. */
    private static final float[][] HALO_LAYERS = {{1f, 0.2f}, {0.65f, 0.4f}, {0.38f, 0.82f}};
    /** The one tone every ghost is drawn in, whatever the being's own colours. */
    private static final Color GHOST_TONE = new Color(0xB8, 0xC0, 0xD4);
    private static final int GHOST_FILL_ALPHA = 82;
    private static final float GHOST_RIM_SHARE = 0.1f;
    /** How many of its rim a gap in a hidden being is wide at least to be drawn. */
    private static final double GHOST_RIMS_WIDE = 3;
    private static final double PINHOLE_FLATNESS = 0.05;
    /** How dark char lies over a body just touched by fire and over one as hot as fire gets. */
    private static final float CHAR_COOL = 0.5f;
    private static final float CHAR_HOT = 0.72f;
    /** How opaque each of a burning body's rims is, out of 255, and the white line in the hottest as a share of it. */
    private static final int HEAT_RIM_ALPHA = 230;
    private static final int SOFT_RIM_ALPHA = 64;
    private static final int KEYLINE_ALPHA = 110;
    private static final float WHITE_LINE = 0.4f;
    /**
     * A boon's rim's stroke in board pixels, as wide on every body: half of it lies inside the outline, which is all that
     * shows.
     */
    private static final float BOON_RIM = 5f;
    /** The least a lit side reaches in, in device pixels. */
    private static final float LIT_LEAST = 3f;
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

    /**
     * An empty picture at a zoom of {@code device}, its ground centre at {@code centreX, centreY} of it: what is drawn in
     * it is drawn in board pixels round that centre.
     */
    private record Canvas(BufferedImage image, Graphics2D g, int centreX, int centreY) {

        /** One with room for what lies within {@code reach}, in board pixels round the ground centre. */
        static Canvas over(Rectangle2D reach, float device) {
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
            return new Canvas(image, g, centreX, centreY);
        }

        /** One that holds {@code body}, pixel for pixel, and room for {@code outline}, both {@code out} board pixels further. */
        static Canvas holding(Picture body, Shape outline, double out, float device) {
            Rectangle2D reach = outline.getBounds2D();
            reach.add(new Rectangle2D.Double(-body.centreX() / (double) device, -body.centreY() / (double) device,
                    body.image().getWidth() / (double) device, body.image().getHeight() / (double) device));
            Canvas canvas = over(grown(reach, out), device);
            AffineTransform board = canvas.g.getTransform();
            canvas.g.setTransform(new AffineTransform());
            canvas.g.drawImage(body.image(), canvas.centreX - body.centreX(), canvas.centreY - body.centreY(), null);
            canvas.g.setTransform(board);
            return canvas;
        }

        Picture done() {
            this.g.dispose();
            return new Picture(this.image, this.centreX, this.centreY);
        }
    }

    private static Rectangle2D grown(Rectangle2D reach, double out) {
        return new Rectangle2D.Double(reach.getX() - out, reach.getY() - out, reach.getWidth() + out * 2,
                reach.getHeight() + out * 2);
    }

    /** The plain {@code being} itself, as {@code key} says. */
    static Picture body(Being being, PictureKey key, float device, long seed) {
        float scale = BeingPictures.keptScale(key.scaleSteps());
        double facing = BeingPictures.facingRadians(key.facing(), key.facings());
        Shape silhouette = BeingPainter.silhouette(being, facing, scale, seed);
        Canvas canvas = Canvas.over(BeingPainter.bounds(being, silhouette, facing, scale), device);
        BeingPainter.paint(canvas.g(), being, facing, scale, key.light(), seed);
        return cropped(canvas.done());
    }

    /**
     * The lit side alone of a being whose kept {@code outline} is in board pixels round its ground centre, at a body
     * radius of {@code scale}: laid over the being's own picture, it needs none of the being's painting.
     */
    static Picture lit(Shape outline, Lit lit, float scale, float device) {
        Canvas canvas = Canvas.over(outline.getBounds2D(), device);
        litSide(canvas.g(), new Area(outline), lit.towardRadians(), Math.max(LIT_LEAST / device, scale * LIT_RIM_SHARE));
        return canvas.done();
    }

    /** A being whose kept {@code outline} is in board pixels round its ground centre, filled in {@code color}. */
    static Picture flat(Shape outline, Color color, float device) {
        Canvas canvas = Canvas.over(outline.getBounds2D(), device);
        canvas.g().setColor(color);
        canvas.g().fill(outline);
        return canvas.done();
    }

    /** {@code picture} without the clear rows and columns round what was painted in it. */
    private static Picture cropped(Picture picture) {
        Raster raster = picture.image().getRaster();
        int width = raster.getWidth();
        int height = raster.getHeight();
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
            return picture;
        }
        left = Math.max(0, left - CROP_MARGIN);
        top = Math.max(0, top - CROP_MARGIN);
        int keptWidth = Math.min(width - 1, right + CROP_MARGIN) - left + 1;
        int keptHeight = Math.min(height - 1, bottom + CROP_MARGIN) - top + 1;
        if (keptWidth == width && keptHeight == height) {
            return picture;
        }
        BufferedImage kept = new BufferedImage(keptWidth, keptHeight, BufferedImage.TYPE_INT_ARGB_PRE);
        kept.getRaster().setDataElements(0, 0, raster.createChild(left, top, keptWidth, keptHeight, 0, 0, null));
        return new Picture(kept, picture.centreX() - left, picture.centreY() - top);
    }

    /**
     * A glow alone round {@code outline}: soft strokes of its edge, widest faintest, {@code halo}'s reach out, then its
     * inside cut away.
     */
    static Picture halo(Shape outline, Halo halo, float scale, float device) {
        float reach = halo.reach() * scale;
        Color color = new Color(halo.rgb());
        Canvas canvas = Canvas.over(grown(outline.getBounds2D(), reach / 2 + 1), device);
        Graphics2D g = canvas.g();
        for (float[] layer : HALO_LAYERS) {
            g.setStroke(new BasicStroke(reach * layer[0], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(layer[1] * 255)));
            g.draw(outline);
        }
        g.setComposite(AlphaComposite.DstOut);
        g.setColor(Color.BLACK);
        g.fill(outline);
        return canvas.done();
    }

    /** A flat band alone round {@code outline}, as wide as {@code edged} reaches: its shaded side, then the lit one inside it. */
    static Picture edged(Shape outline, Edged edged, float scale, float device) {
        float reach = edged.reach() * scale;
        Canvas canvas = Canvas.over(grown(outline.getBounds2D(), reach + 1), device);
        Graphics2D g = canvas.g();
        g.setStroke(new BasicStroke(reach * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(edged.shadeRgb()));
        g.draw(outline);
        g.setStroke(new BasicStroke(edged.lit() * scale * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(edged.rgb()));
        g.draw(outline);
        g.setComposite(AlphaComposite.DstOut);
        g.setColor(Color.BLACK);
        g.fill(outline);
        return canvas.done();
    }

    /**
     * A burning being: its plain picture {@code body} darkened by char, the hotter the darker, and ringed by its heat's
     * rim, a soft wide stroke under a crisp one, as wide on every body.
     */
    static Picture heat(Picture body, Shape outline, Heat heat, float device) {
        Canvas canvas = Canvas.holding(body, outline, Heat.SOFT_RIM / 2 + 1, device);
        Graphics2D g = canvas.g();
        float share = heat.share();
        g.setColor(ColorAlpha.withAlpha(EffectLooks.color(EffectLook.CHAR),
                Math.round((CHAR_COOL + (CHAR_HOT - CHAR_COOL) * share) * 255)));
        g.fill(outline);
        Color rim = heat.rim();
        g.setStroke(new BasicStroke(Heat.SOFT_RIM, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(rim, SOFT_RIM_ALPHA));
        g.draw(outline);
        g.setStroke(new BasicStroke(Heat.KEYLINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(EffectLooks.color(EffectLook.CHAR), KEYLINE_ALPHA));
        g.draw(outline);
        g.setStroke(new BasicStroke(Heat.CRISP_RIM, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(rim, HEAT_RIM_ALPHA));
        g.draw(outline);
        if (heat.overwhelms()) {
            g.setStroke(new BasicStroke(Heat.CRISP_RIM * WHITE_LINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Color.WHITE);
            g.draw(outline);
        }
        return canvas.done();
    }

    /**
     * A crisp line of colour alone, on the lit top of {@code outline}, on the inner edge so a glow round the outline never
     * covers it: strongest at its top, gone before the flanks turn down, so it reads as a lit edge, never a ring.
     */
    static Picture rimmed(Shape outline, Rimmed rimmed, float device) {
        Canvas canvas = Canvas.over(outline.getBounds2D(), device);
        Graphics2D g = canvas.g();
        Color color = new Color(rimmed.rgb());
        Rectangle2D box = outline.getBounds2D();
        double up = 255.0 / Math.max(1, Math.max(color.getRed(), Math.max(color.getGreen(), color.getBlue())));
        Color full = new Color((int) Math.min(255, color.getRed() * up), (int) Math.min(255, color.getGreen() * up),
                (int) Math.min(255, color.getBlue() * up));
        Color lit = BeingPainter.mix(full, Color.WHITE, RIM_LIFT);
        g.clip(outline);
        g.setStroke(new BasicStroke(BOON_RIM, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.setPaint(new LinearGradientPaint((float) (box.getMinX() + box.getWidth() * RIM_FROM_ACROSS), (float) box.getMinY(),
                (float) (box.getMinX() + box.getWidth() * RIM_TO_ACROSS),
                (float) (box.getMinY() + box.getHeight() * RIM_TO_DOWN), RIM_STOPS,
                new Color[] {lit, lit, new Color(lit.getRed(), lit.getGreen(), lit.getBlue(), 0)}));
        g.draw(outline);
        return cropped(canvas.done());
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

    /** A hidden being: its outline {@code whole} filled in one pale tone, no light or shadow, its edge drawn whole. */
    static Picture ghost(Shape whole, float scale, float device) {
        float rim = Math.max(1f / device, scale * GHOST_RIM_SHARE);
        Shape outline = withoutPinholes(whole, GHOST_RIMS_WIDE * rim);
        Canvas canvas = Canvas.over(grown(outline.getBounds2D(), rim / 2), device);
        Graphics2D g = canvas.g();
        g.setColor(new Color(GHOST_TONE.getRed(), GHOST_TONE.getGreen(), GHOST_TONE.getBlue(), GHOST_FILL_ALPHA));
        g.fill(outline);
        g.setColor(GHOST_TONE);
        g.setStroke(new BasicStroke(rim, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(outline);
        return canvas.done();
    }

    /** {@code outline} without its paths less than about {@code wide} across: a gap between two parts, lined all round, reads as an eye. */
    private static Path2D withoutPinholes(Shape outline, double wide) {
        Path2D kept = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D path = new Path2D.Double();
        double[] at = new double[6];
        double[] from = new double[2];
        double[] last = new double[2];
        double area = 0;
        double round = 0;
        for (PathIterator i = outline.getPathIterator(null, PINHOLE_FLATNESS); !i.isDone(); i.next()) {
            int segment = i.currentSegment(at);
            if (segment == PathIterator.SEG_MOVETO) {
                path = new Path2D.Double();
                path.moveTo(at[0], at[1]);
                System.arraycopy(at, 0, from, 0, 2);
                area = 0;
                round = 0;
            } else {
                double[] to = segment == PathIterator.SEG_CLOSE ? from : at;
                area += (last[0] * to[1] - to[0] * last[1]) / 2;
                round += Math.hypot(to[0] - last[0], to[1] - last[1]);
                if (segment == PathIterator.SEG_CLOSE) {
                    path.closePath();
                    if (4 * Math.abs(area) >= wide * round) {
                        kept.append(path, false);
                    }
                    continue;
                }
                path.lineTo(at[0], at[1]);
            }
            System.arraycopy(at, 0, last, 0, 2);
        }
        return kept;
    }
}
