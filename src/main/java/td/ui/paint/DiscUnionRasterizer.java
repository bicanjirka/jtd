package td.ui.paint;

import td.util.ThreadConfined;

import java.util.Arrays;

/**
 * Fills the union of discs into a picture's pixels, each pixel coloured by how deep it lies inside the union: where
 * discs overlap the deepest one decides, so the union has one even middle, one soft band and one rim round it all, and
 * no seam where two discs meet. It writes the pixels itself: a patch is drawn again whenever one of its discs changes,
 * and filling and stroking the same through shapes costs many times more.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DiscUnionRasterizer {

    private int[] pixels = new int[0];
    private short[] depths = new short[0];

    /**
     * The picture of {@code count} discs, {@code width} by {@code height} pixels row by row, valid until the next
     * call. {@code discs} holds each disc's centre and radius in the picture's pixels, three numbers a disc;
     * {@code ramp} is the look by depth as {@link FieldRule#ramp} gives it.
     */
    int[] fill(int width, int height, float[] discs, int count, int[] ramp) {
        int size = width * height;
        if (this.pixels.length < size) {
            this.pixels = new int[size];
            this.depths = new short[size];
        }
        Arrays.fill(this.pixels, 0, size, 0);
        Arrays.fill(this.depths, 0, size, (short) 0);
        for (int i = 0; i < count; i++) {
            this.fillDisc(width, height, discs[i * 3], discs[i * 3 + 1], discs[i * 3 + 2], ramp);
        }
        return this.pixels;
    }

    private void fillDisc(int width, int height, double centreX, double centreY, double radius, int[] ramp) {
        int deepest = ramp.length - 1;
        double outer = radius + 0.5;
        double core = outer - (double) deepest / FieldRule.STEPS_PER_PIXEL;
        int top = Math.max(0, (int) Math.ceil(centreY - outer - 0.5));
        int bottom = Math.min(height - 1, (int) Math.floor(centreY + outer - 0.5));
        for (int y = top; y <= bottom; y++) {
            double dy = y + 0.5 - centreY;
            double reachSquared = outer * outer - dy * dy;
            if (reachSquared <= 0) {
                continue;
            }
            double reach = Math.sqrt(reachSquared);
            int from = Math.max(0, (int) Math.ceil(centreX - reach - 0.5));
            int to = Math.min(width - 1, (int) Math.floor(centreX + reach - 0.5));
            int row = y * width;
            double coreSquared = core > 0 ? core * core - dy * dy : 0;
            if (coreSquared <= 0) {
                this.fillBand(row, from, to, centreX, dy, outer, ramp);
                continue;
            }
            double half = Math.sqrt(coreSquared);
            int coreFrom = Math.max(0, (int) Math.ceil(centreX - half - 0.5));
            int coreTo = Math.min(width - 1, (int) Math.floor(centreX + half - 0.5));
            if (coreFrom > coreTo) {
                this.fillBand(row, from, to, centreX, dy, outer, ramp);
                continue;
            }
            this.fillBand(row, from, coreFrom - 1, centreX, dy, outer, ramp);
            Arrays.fill(this.pixels, row + coreFrom, row + coreTo + 1, ramp[deepest]);
            Arrays.fill(this.depths, row + coreFrom, row + coreTo + 1, (short) deepest);
            this.fillBand(row, coreTo + 1, to, centreX, dy, outer, ramp);
        }
    }

    /** The pixels of one row between a disc's edge and its middle: each takes this disc's look where it lies deeper. */
    private void fillBand(int row, int from, int to, double centreX, double dy, double outer, int[] ramp) {
        int deepest = ramp.length - 1;
        for (int x = from; x <= to; x++) {
            double dx = x + 0.5 - centreX;
            int depth = Math.min(deepest, (int) ((outer - Math.sqrt(dx * dx + dy * dy)) * FieldRule.STEPS_PER_PIXEL) + 1);
            if (depth > this.depths[row + x]) {
                this.depths[row + x] = (short) depth;
                this.pixels[row + x] = ramp[depth];
            }
        }
    }
}
