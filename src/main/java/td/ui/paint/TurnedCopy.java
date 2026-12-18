package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * A kept stamp turned to one heading, in a picture of its own that is placed unturned: turned once for everything that
 * shares the heading, it is placed by each as fast as a plain stamp. Turned again only when the heading or the stamp
 * changes.
 * <p>
 * A long stamp turned aslant fills little of the square round it, and placing clear pixels costs as much as any, so it
 * is placed in bands across, each only as wide as the turned stamp is there.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class TurnedCopy {

    /** How many device pixels tall a band is placed in, at least, and how many bands a turned stamp takes at most. */
    private static final int LEAST_BAND = 6;
    private static final int MOST_BANDS = 24;
    /** How far past the turned stamp's outline its smoothed pixels may reach. */
    private static final int BLEED = 2;

    /** Where each band starts and ends across {@link #image}. */
    private final int[] bandLeft = new int[MOST_BANDS];
    private final int[] bandRight = new int[MOST_BANDS];
    private BufferedImage image;
    /** The stamp the copy was turned from, and how far. */
    private Picture from;
    private double radians;
    /** The turned stamp's pixels in {@link #image}, the stamp's centre at the image's. */
    private Rectangle used = new Rectangle();
    /** How tall each band is, and how many there are. */
    private int band;
    private int bands;

    /** A copy of {@code stamp} turned by {@code radians}. */
    TurnedCopy(Picture stamp, double radians) {
        this.image = roomFor(stamp);
        this.from = stamp;
        this.radians = radians;
        this.draw(stamp, radians);
    }

    /** {@code stamp} turned by {@code radians} round its centre, turned again only when either changed. */
    void turn(Picture stamp, double radians) {
        if (stamp == this.from && radians == this.radians) {
            return;
        }
        if (this.image.getWidth() < 2 * reachOf(stamp) + 1) {
            this.image = roomFor(stamp);
            this.used = new Rectangle();
        }
        this.draw(stamp, radians);
        this.from = stamp;
        this.radians = radians;
    }

    private void draw(Picture stamp, double radians) {
        int centre = this.image.getWidth() / 2;
        Graphics2D g = this.image.createGraphics();
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(this.used.x, this.used.y, this.used.width, this.used.height);
        g.setComposite(AlphaComposite.SrcOver);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform turned = AffineTransform.getTranslateInstance(centre, centre);
        turned.rotate(radians);
        turned.translate(-stamp.centreX(), -stamp.centreY());
        g.drawImage(stamp.image(), turned, null);
        g.dispose();
        int width = stamp.image().getWidth();
        int height = stamp.image().getHeight();
        double[] corners = {0, 0, width, 0, width, height, 0, height};
        turned.transform(corners, 0, corners, 0, 4);
        this.measure(corners);
    }

    /** The square {@link #used} round the turned outline {@code corners}, and the bands it is placed in. */
    private void measure(double[] corners) {
        double top = Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        double left = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        for (int i = 0; i < corners.length; i += 2) {
            left = Math.min(left, corners[i]);
            right = Math.max(right, corners[i]);
            top = Math.min(top, corners[i + 1]);
            bottom = Math.max(bottom, corners[i + 1]);
        }
        Rectangle room = new Rectangle(0, 0, this.image.getWidth(), this.image.getHeight());
        this.used = new Rectangle((int) Math.floor(left) - BLEED, (int) Math.floor(top) - BLEED,
                (int) Math.ceil(right - left) + 2 * BLEED + 1, (int) Math.ceil(bottom - top) + 2 * BLEED + 1)
                .intersection(room);
        this.band = Math.max(LEAST_BAND, Math.ceilDiv(this.used.height, MOST_BANDS));
        this.bands = this.used.height <= 0 ? 0 : Math.ceilDiv(this.used.height, this.band);
        for (int i = 0; i < this.bands; i++) {
            int from = this.used.y + i * this.band;
            int to = Math.min(from + this.band, this.used.y + this.used.height);
            double[] across = acrossBetween(corners, from - BLEED, to + BLEED);
            this.bandLeft[i] = Math.max(this.used.x, (int) Math.floor(across[0]) - BLEED);
            this.bandRight[i] = Math.min(this.used.x + this.used.width, (int) Math.ceil(across[1]) + BLEED + 1);
        }
    }

    /**
     * How far across the convex outline {@code corners} reaches between {@code top} and {@code bottom}: its least and
     * its greatest x there.
     */
    private static double[] acrossBetween(double[] corners, double top, double bottom) {
        double least = Double.MAX_VALUE;
        double most = -Double.MAX_VALUE;
        int count = corners.length / 2;
        for (int i = 0; i < count; i++) {
            double x0 = corners[2 * i];
            double y0 = corners[2 * i + 1];
            double x1 = corners[2 * ((i + 1) % count)];
            double y1 = corners[2 * ((i + 1) % count) + 1];
            double low = Math.max(top, Math.min(y0, y1));
            double high = Math.min(bottom, Math.max(y0, y1));
            if (low > high) {
                continue;
            }
            double xLow = y1 == y0 ? x0 : x0 + (x1 - x0) * (low - y0) / (y1 - y0);
            double xHigh = y1 == y0 ? x1 : x0 + (x1 - x0) * (high - y0) / (y1 - y0);
            least = Math.min(least, Math.min(xLow, xHigh));
            most = Math.max(most, Math.max(xLow, xHigh));
        }
        return new double[] {least, most};
    }

    /** Places the turned stamp with its centre at device pixel {@code x, y} of {@code device}, which is unturned. */
    void place(Graphics2D device, int x, int y) {
        int shift = this.image.getWidth() / 2;
        int bottom = this.used.y + this.used.height;
        for (int i = 0; i < this.bands; i++) {
            int left = this.bandLeft[i];
            int right = this.bandRight[i];
            if (right <= left) {
                continue;
            }
            int top = this.used.y + i * this.band;
            int below = Math.min(top + this.band, bottom);
            device.drawImage(this.image, x - shift + left, y - shift + top, x - shift + right, y - shift + below, left,
                    top, right, below, null);
        }
    }

    /** A clear square any turn of {@code stamp} fits in, round its centre. */
    private static BufferedImage roomFor(Picture stamp) {
        int side = 2 * reachOf(stamp) + 1;
        return new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB_PRE);
    }

    /** How far from its centre any pixel of {@code stamp} lies, at most, rounded up. */
    private static int reachOf(Picture stamp) {
        double across = Math.max(stamp.centreX(), stamp.image().getWidth() - stamp.centreX());
        double down = Math.max(stamp.centreY(), stamp.image().getHeight() - stamp.centreY());
        return (int) Math.ceil(Math.hypot(across, down)) + 2;
    }
}
