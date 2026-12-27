package td.ui.board;

import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.image.BufferedImage;

/** The bare ground of a place's next stage, laid a strip in each paint while the ground before it is still shown. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ComingGround {

    private static final int STRIPS = 8;

    private final GroundPainter.Layout layout;
    private final BufferedImage image;
    private int laid;
    /** How far down, in pixels, it is laid. */
    private int bottom;

    ComingGround(GroundPainter.Layout layout, GraphicsConfiguration configuration) {
        this.layout = layout;
        this.image = configuration.createCompatibleImage(layout.imageWidth(), layout.imageHeight());
    }

    boolean isOf(GroundPainter.Layout other) {
        return this.layout.equals(other);
    }

    /** Lays one strip more; whether it is whole. The first is empty: that paint already cuts the shapes all of them are laid from. */
    boolean layOn() {
        int top = this.bottom;
        this.bottom = this.image.getHeight() * this.laid / STRIPS;
        this.laid++;
        Graphics2D g2 = this.image.createGraphics();
        try {
            g2.clipRect(0, top, this.image.getWidth(), this.bottom - top);
            GroundPainter.paintBare(g2, this.layout);
        } finally {
            g2.dispose();
        }
        return this.laid > STRIPS;
    }

    GroundPainter.Painted whole() {
        return new GroundPainter.Painted(this.layout, this.image);
    }
}
