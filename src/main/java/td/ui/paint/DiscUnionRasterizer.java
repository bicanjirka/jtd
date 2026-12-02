package td.ui.paint;

import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Fills the union of discs into a picture's pixels, each pixel coloured by how deep it lies inside the union: where
 * discs overlap the deepest one decides, so the union has one even middle, one soft band and one rim round it all, and
 * no seam where two discs meet. It writes the pixels itself: a patch is drawn again whenever one of its discs changes,
 * and filling and stroking the same through shapes costs many times more.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DiscUnionRasterizer {

    /** Discs of a patch mostly share a few radii; past this many tables the oldest habits are forgotten at once. */
    private static final int MOST_TABLES = 16;

    private final Map<Table, short[]> tables = new HashMap<>();
    private int[] pixels = new int[0];
    private short[] depths = new short[0];

    /**
     * The picture of {@code count} discs, {@code width} by {@code height} pixels row by row, valid until the next
     * call. {@code discs} holds each disc's centre and radius in the picture's pixels, three numbers a disc.
     */
    int[] fill(int width, int height, float[] discs, int count, FieldRule.Ramp ramp) {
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

    private void fillDisc(int width, int height, double centreX, double centreY, float radius, FieldRule.Ramp ramp) {
        short[] byDistance = this.tableFor(radius, ramp);
        int[] colors = ramp.colors();
        int middle = ramp.middle();
        double outer = radius + 0.5;
        // A pool's entries lie above the middle, so only a field without one may fill its middle unasked.
        double core = ramp.poolSteps() > 0 ? 0 : outer - (double) middle / FieldRule.STEPS_PER_PIXEL;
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
            int coreFrom = 0;
            int coreTo = -1;
            if (coreSquared > 0) {
                double half = Math.sqrt(coreSquared);
                coreFrom = Math.max(0, (int) Math.ceil(centreX - half - 0.5));
                coreTo = Math.min(width - 1, (int) Math.floor(centreX + half - 0.5));
            }
            if (coreFrom > coreTo) {
                this.fillSpan(row, from, to, centreX, dy * dy, byDistance, colors);
                continue;
            }
            this.fillSpan(row, from, coreFrom - 1, centreX, dy * dy, byDistance, colors);
            Arrays.fill(this.pixels, row + coreFrom, row + coreTo + 1, colors[middle]);
            Arrays.fill(this.depths, row + coreFrom, row + coreTo + 1, (short) middle);
            this.fillSpan(row, coreTo + 1, to, centreX, dy * dy, byDistance, colors);
        }
    }

    /** The pixels of one row a disc reaches: each takes this disc's look where it lies deeper in it. */
    private void fillSpan(int row, int from, int to, double centreX, double dySquared, short[] byDistance, int[] colors) {
        for (int x = from; x <= to; x++) {
            double dx = x + 0.5 - centreX;
            short depth = byDistance[(int) (dx * dx + dySquared)];
            if (depth > this.depths[row + x]) {
                this.depths[row + x] = depth;
                this.pixels[row + x] = colors[depth];
            }
        }
    }

    /**
     * A disc's entry of the ramp by a pixel's squared distance from its centre, so that no pixel takes a root. A disc
     * a pixel wide keeps its edge to the ramp's own fineness; nearer the centre the table is coarser, where the look
     * changes slowly or not at all.
     */
    private short[] tableFor(float radius, FieldRule.Ramp ramp) {
        Table key = new Table(radius, ramp.middle(), ramp.poolSteps(), ramp.poolReach());
        short[] kept = this.tables.get(key);
        if (kept != null) {
            return kept;
        }
        if (this.tables.size() >= MOST_TABLES) {
            this.tables.clear();
        }
        double outer = radius + 0.5;
        // A pool keeps inside the even middle, so a small disc's pool has no step where its band begins.
        double poolRadius = Math.min(ramp.poolReach() * radius, outer - (double) ramp.middle() / FieldRule.STEPS_PER_PIXEL);
        short[] table = new short[(int) (outer * outer) + 2];
        for (int i = 0; i < table.length; i++) {
            double distance = Math.sqrt(i + 0.5);
            if (distance >= outer) {
                break;
            }
            int depth = Math.min(ramp.middle(), (int) ((outer - distance) * FieldRule.STEPS_PER_PIXEL) + 1);
            if (depth == ramp.middle() && distance < poolRadius) {
                depth += (int) ((1 - distance / poolRadius) * ramp.poolSteps());
            }
            table[i] = (short) depth;
        }
        this.tables.put(key, table);
        return table;
    }

    /** What a distance table is made for: a disc's radius in pixels and the shape of the ramp it indexes. */
    private record Table(float radius, int middle, int poolSteps, double poolReach) {
    }
}
