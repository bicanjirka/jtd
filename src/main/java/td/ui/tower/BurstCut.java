package td.ui.tower;

import td.ui.being.BeingSketch;

import java.awt.Color;

/**
 * The flat mass the Burst's three works share: a ball cut in flat bands, the onager's stone, the coil's light and
 * the Hexer's glass.
 */
final class BurstCut {

    /** A ball's rings, from its foot to its crown: their heights and widths as shares of its radius. */
    private static final double[] RING_Z = {-0.95, -0.7, -0.25, 0.25, 0.7, 0.95};
    private static final double[] RING_R = {0.4, 0.78, 1, 1, 0.78, 0.4};

    private BurstCut() {
    }

    /** A ball cut in eight flat sides and five bands round ({@code x, y, z}), {@code r} wide, with a flat crown and foot. */
    static void bead(BeingSketch b, double x, double y, double z, double r, Color color) {
        bead(b, x, y, z, r, WorkCut.GREAT_SIDES, color);
    }

    /** A {@link #bead} of {@code sides} flat sides: more for blown glass, which a cut stone's eight would make a gem of. */
    static void bead(BeingSketch b, double x, double y, double z, double r, int sides, Color color) {
        int girdle = RING_Z.length / 2;
        for (int i = girdle - 1; i >= 0; i--) {
            WorkCut.post(b, x, y, z + r * RING_Z[i + 1], r * RING_R[i + 1], z + r * RING_Z[i], r * RING_R[i],
                    sides, color);
        }
        for (int i = girdle - 1; i < RING_Z.length - 1; i++) {
            WorkCut.post(b, x, y, z + r * RING_Z[i], r * RING_R[i], z + r * RING_Z[i + 1], r * RING_R[i + 1],
                    sides, color);
        }
    }
}
