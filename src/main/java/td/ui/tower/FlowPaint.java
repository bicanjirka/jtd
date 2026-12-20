package td.ui.tower;

import td.util.ThreadConfined;

import java.awt.Paint;
import java.awt.PaintContext;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Transparency;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Rectangle2D;
import java.awt.image.ColorModel;
import java.awt.image.DataBufferInt;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;

/**
 * A coarse grid of colours painted smooth over its area, the edge colours running on outside it, on a board that is
 * scaled and moved but never turned. A texture says the same, but Java smooths one several times slower.
 */
final class FlowPaint implements Paint {

    private final Rectangle2D.Double area;
    private final int across;
    private final int down;
    private final int opacity;
    private final int[] colours;

    /** {@code colours} holds every place's red, green and blue, eight bits each, row by row. */
    FlowPaint(Rectangle2D.Double area, int across, int down, int opacity, int[] colours) {
        this.area = area;
        this.across = across;
        this.down = down;
        this.opacity = opacity;
        this.colours = colours;
    }

    @Override
    public int getTransparency() {
        return this.opacity == 255 ? Transparency.OPAQUE : Transparency.TRANSLUCENT;
    }

    @Override
    public PaintContext createContext(ColorModel model, Rectangle device, Rectangle2D user, AffineTransform toDevice,
                                      RenderingHints hints) {
        AffineTransform toGrid = new AffineTransform();
        // A place's colour stands at its middle.
        toGrid.translate(-0.5, -0.5);
        toGrid.scale(this.across / this.area.width, this.down / this.area.height);
        toGrid.translate(-this.area.x, -this.area.y);
        try {
            toGrid.concatenate(toDevice.createInverse());
        } catch (NoninvertibleTransformException flat) {
            // Nothing painted through such a transform has an area.
            toGrid.setToIdentity();
        }
        return new Context(this, toGrid);
    }

    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Context implements PaintContext {

        private static final int SHIFT = 16;
        private static final int ONE = 1 << SHIFT;

        private final FlowPaint paint;
        private final AffineTransform toGrid;
        private WritableRaster raster = null;

        Context(FlowPaint paint, AffineTransform toGrid) {
            this.paint = paint;
            this.toGrid = toGrid;
        }

        @Override
        public ColorModel getColorModel() {
            return ColorModel.getRGBdefault();
        }

        @Override
        public Raster getRaster(int x, int y, int w, int h) {
            if (this.raster == null || this.raster.getWidth() < w || this.raster.getHeight() < h) {
                this.raster = this.getColorModel().createCompatibleWritableRaster(w, h);
            }
            int[] pixels = ((DataBufferInt) this.raster.getDataBuffer()).getData();
            int stride = this.raster.getWidth();
            for (int row = 0; row < h; row++) {
                this.row(pixels, row * stride, w, x + 0.5, y + row + 0.5);
            }
            return this.raster;
        }

        /**
         * One row of pixels in whole numbers, places in {@link #ONE}ths of a grid step: this runs for every pixel. The two
         * grid rows it lies between are mixed once for the places it crosses, then run along.
         */
        private void row(int[] pixels, int from, int w, double deviceX, double deviceY) {
            int across = this.paint.across;
            int down = this.paint.down;
            int gx = (int) (ONE * (this.toGrid.getScaleX() * deviceX + this.toGrid.getTranslateX()));
            int step = (int) Math.round(ONE * this.toGrid.getScaleX());
            int gy = (int) (ONE * (this.toGrid.getScaleY() * deviceY + this.toGrid.getTranslateY()));
            int py = Math.clamp(gy, 0, (down - 1) * ONE - 1);
            int top = (py >> SHIFT) * across;
            int fy = (py & ONE - 1) >> SHIFT - 8;
            int last = (across - 1) * ONE - 1;
            int alpha = this.paint.opacity << 24;
            int[] colours = this.paint.colours;
            int place = -1;
            int left = 0;
            int right = 0;
            for (int i = 0; i < w; i++) {
                int px = Math.max(0, Math.min(gx, last));
                if (px >> SHIFT != place) {
                    place = px >> SHIFT;
                    left = between(colours[top + place], colours[top + across + place], fy);
                    right = between(colours[top + place + 1], colours[top + across + place + 1], fy);
                }
                pixels[from + i] = alpha | between(left, right, (px & ONE - 1) >> SHIFT - 8);
                gx += step;
            }
        }

        /** {@code share} 256ths of the way from one colour to another, red and blue worked out at once. */
        private static int between(int one, int other, int share) {
            int redBlue = (one & 0xff00ff) * (256 - share) + (other & 0xff00ff) * share + 0x800080;
            int green = (one & 0xff00) * (256 - share) + (other & 0xff00) * share + 0x8000;
            return redBlue >>> 8 & 0xff00ff | green >>> 8 & 0xff00;
        }

        @Override
        public void dispose() {
            this.raster = null;
        }
    }
}
