package td.ui.being;

import java.awt.image.BufferedImage;

/** A kept picture and where its ground centre sits in it, in device pixels. */
record Picture(BufferedImage image, int centreX, int centreY) {

    long pixels() {
        return (long) this.image.getWidth() * this.image.getHeight();
    }
}
