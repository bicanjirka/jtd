package td.ui.enemy;

import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.List;

/**
 * The opening of a helm cut in eight sides, as {@link BeingSketch#crag} lays them: a dark band round its front
 * and both its cheeks, a slit of light in it to each side.
 *
 * @param x    the helm's middle, ahead
 * @param y    the helm's middle, to its side
 * @param foot where the band begins
 * @param brow where it ends
 */
record HelmVisor(double x, double y, Edge foot, Edge brow) {

    /** One edge of the band: how high it runs, and how far from the helm's middle its corners are. */
    record Edge(double z, double out) {
    }

    private static final int FRONT_SIDES = 5;
    private static final double SIDE_RADIANS = Math.PI / 4;
    /** From where to where round its front each slit runs, in radians. */
    private static final double SLIT_FROM = 0.27;
    private static final double SLIT_TO = 1.0;
    /** How tall a slit is beside the band. */
    private static final double SLIT_SHARE = 0.36;
    /** How far up the band they lie. */
    private static final double SLIT_HEIGHT = 0.6;

    void cut(BeingSketch b, Color dark, Color eyes) {
        double low = this.foot.z;
        double high = this.brow.z;
        for (int i = 0; i < FRONT_SIDES; i++) {
            double from = (i - FRONT_SIDES / 2.0) * SIDE_RADIANS;
            double to = from + SIDE_RADIANS;
            b.facet(dark, true, this.x, this.y, (low + high) / 2, List.of(this.at(from, low), this.at(to, low),
                    this.at(to, high), this.at(from, high)));
        }
        double middle = low + (high - low) * SLIT_HEIGHT;
        for (int side = -1; side <= 1; side += 2) {
            double[] from = this.at(side * SLIT_FROM, middle);
            double[] corner = this.at(side * SIDE_RADIANS / 2, middle);
            double[] to = this.at(side * SLIT_TO, middle);
            b.mark(eyes, (high - low) * SLIT_SHARE, new double[] {1, side * 0.5, 0.15}, from[0], from[1], from[2],
                    corner[0], corner[1], corner[2], to[0], to[1], to[2]);
        }
    }

    private double[] at(double angle, double z) {
        double out = this.foot.out + (this.brow.out - this.foot.out) * (z - this.foot.z) / (this.brow.z - this.foot.z);
        return new double[] {this.x + Math.cos(angle) * out, this.y + Math.sin(angle) * out, z};
    }
}
