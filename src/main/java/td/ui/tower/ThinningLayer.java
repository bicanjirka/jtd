package td.ui.tower;

import td.ui.paint.KeptPictures;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * One painter's empty picture for what thins out: pieces half gone, painted on the board itself, would show through one
 * another. As large as the largest so far.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class ThinningLayer {

    private static final KeptPictures.Part<ThinningLayer> KEPT = KeptPictures.Part.of(_ -> new ThinningLayer());

    private BufferedImage picture = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE);

    private ThinningLayer() {
    }

    /**
     * Lays {@code painting}, which stays in {@code reach} of {@code g2}'s own space, on {@code g2}: pieces each as far gone
     * as it paints them, each in place of what it covers.
     */
    static void paint(Graphics2D g2, Rectangle2D reach, Consumer<Graphics2D> painting) {
        KeptPictures.current().part(KEPT).lay(g2, reach, AlphaComposite.Src, 1, painting);
    }

    /** Lays all of {@code painting} on {@code g2} as one picture, {@code left} of it still there. */
    static void fade(Graphics2D g2, Rectangle2D reach, double left, Consumer<Graphics2D> painting) {
        KeptPictures.current().part(KEPT).lay(g2, reach, AlphaComposite.SrcOver, left, painting);
    }

    private void lay(Graphics2D g2, Rectangle2D reach, Composite within, double left, Consumer<Graphics2D> painting) {
        AffineTransform board = g2.getTransform();
        Rectangle held = board.createTransformedShape(reach).getBounds();
        if (held.width > this.picture.getWidth() || held.height > this.picture.getHeight()) {
            this.picture = new BufferedImage(Math.max(held.width, this.picture.getWidth()),
                    Math.max(held.height, this.picture.getHeight()), BufferedImage.TYPE_INT_ARGB_PRE);
        }
        Graphics2D layer = this.picture.createGraphics();
        layer.setComposite(AlphaComposite.Clear);
        layer.fillRect(0, 0, held.width, held.height);
        layer.setComposite(within);
        layer.setRenderingHints(g2.getRenderingHints());
        layer.translate(-held.x, -held.y);
        layer.transform(board);
        painting.accept(layer);
        layer.dispose();
        Composite under = g2.getComposite();
        if (left < 1) {
            g2.setComposite(AlphaComposite.SrcOver.derive((float) left));
        }
        g2.setTransform(new AffineTransform());
        g2.drawImage(this.picture, held.x, held.y, held.x + held.width, held.y + held.height, 0, 0, held.width, held.height, null);
        g2.setTransform(board);
        g2.setComposite(under);
    }
}
