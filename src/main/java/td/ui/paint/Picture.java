package td.ui.paint;

import java.awt.image.BufferedImage;

/** A kept picture and the point it is placed by (its centre, or a being's ground centre) in it, in device pixels. */
public record Picture(BufferedImage image, int centreX, int centreY) {

    /** How many pixels it holds: what a shelf counts against its budget. */
    public long pixels() {
        return (long) this.image.getWidth() * this.image.getHeight();
    }
}
