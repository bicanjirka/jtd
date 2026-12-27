package td.ui.board;

import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Paints what shows only in part whole into a picture of its own, and lays that down as strongly as it shows: the painters
 * of the scene set how opaque they paint themselves, so none of them can be asked to paint fainter.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class EdgeLayer {

    private BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE);

    /** Paints what {@code painting} does within {@code area}, {@code shown} opaque. */
    void paint(Graphics2D g2, Rectangle2D area, float shown, Consumer<Graphics2D> painting) {
        AffineTransform view = g2.getTransform();
        // Whole device pixels, on which kept pictures land.
        Rectangle2D on = view.createTransformedShape(area).getBounds2D();
        int left = (int) Math.floor(on.getX());
        int top = (int) Math.floor(on.getY());
        Graphics2D layer = this.cleared((int) Math.ceil(on.getMaxX()) - left, (int) Math.ceil(on.getMaxY()) - top);
        try {
            layer.setRenderingHints(g2.getRenderingHints());
            layer.translate(-left, -top);
            layer.transform(view);
            painting.accept(layer);
        } finally {
            layer.dispose();
        }
        Shape clip = g2.getClip();
        Composite composite = g2.getComposite();
        g2.clip(area);
        g2.setTransform(AffineTransform.getTranslateInstance(left, top));
        g2.setComposite(AlphaComposite.SrcOver.derive(shown));
        g2.drawImage(this.image, 0, 0, null);
        g2.setTransform(view);
        g2.setComposite(composite);
        g2.setClip(clip);
    }

    private Graphics2D cleared(int width, int height) {
        if (this.image.getWidth() != width || this.image.getHeight() != height) {
            this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
            return this.image.createGraphics();
        }
        Graphics2D layer = this.image.createGraphics();
        layer.setComposite(AlphaComposite.Clear);
        layer.fillRect(0, 0, width, height);
        layer.setComposite(AlphaComposite.SrcOver);
        return layer;
    }
}
