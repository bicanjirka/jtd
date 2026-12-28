package td.ui.place;

import td.path.Vec2;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.util.function.Predicate;

/** The ground of a road that is trodden, not built: its earth, what grows into it from the side, and how broad it is before it widens and narrows as it goes. */
record Soil(Earth earth, Growth growth, Reach reach) {

    /** In cells: how far apart what grows into it stands on one side. */
    private static final double GROWS = 0.95;
    /** How much it bends where nothing grows into it: there everybody cuts the corner. */
    private static final double SHARP = 0.55;

    /** Its tones: how much of the land beside it feet have bared, seen through, its bed and its middle. */
    record Earth(Color shoulder, Color bed, Color middle) {
    }

    /** What grows into it, low over the ground and in blades. */
    record Growth(Color low, Color blades) {
    }

    /** In cells, how far to a side the land beside it is bared, how far its bed goes and how far its middle. */
    record Reach(double beside, double bed, double middle) {
    }

    Soil grownWith(Growth other) {
        return new Soil(this.earth, other, this.reach);
    }

    /**
     * Lays the stretch of {@code road} from {@code from} to {@code to}, growing out of what lies there over {@code in} and {@code out} cells.
     * Something grows into it from the side only where {@code isVerge} is true of the spot.
     */
    void lay(RoadLayers layers, Ribbon road, double from, double to, double in, double out, Predicate<Vec2> isVerge, int seed) {
        layers.shoulders().lay(road.band(from, to, in, out, (along, side) -> this.reach.beside() * (0.56 + 0.5 * Ribbon.wander(along, 0.75, seed + side) + 0.22 * Ribbon.wander(along, 0.33, seed + 3 + side)) + 0.04 * road.bend(along)), this.earth.shoulder());
        layers.beds().lay(road.band(from, to, in, out, (along, side) -> this.reach.bed() * (0.68 + 0.36 * Ribbon.wander(along, 1.2, seed + 10 + side)
                + 0.24 * Ribbon.wander(along, 0.34, seed + 20 + side)) + 0.07 * road.bend(along)), this.earth.bed());
        layers.middles().lay(road.band(from, to, in, out, (along, side) -> this.reach.middle() * (0.66 + 0.44 * Ribbon.wander(along, 1.4, seed + 30 + side)
                + 0.2 * Ribbon.wander(along, 0.5, seed + 40 + side)) + 0.07 * road.bend(along)), this.earth.middle());
        for (int side = -1; side <= 1; side += 2) {
            int i = 0;
            for (double along = from + in * 0.5; along < to - out * 0.5; along += GROWS * (0.5 + Noise.of(i, seed + 50 + side))) {
                i++;
                double deep = Noise.of(i, seed + 52 + side);
                if (road.bend(along) < SHARP && isVerge.test(road.at(along, side * this.reach.bed()))) {
                    this.grow(layers.wear(), road, along, side * (this.reach.bed() + 0.05 - 0.13 * deep), seed * 31 + i * 2 + side);
                }
            }
        }
    }

    /** One low cushion, longer than it is broad, that has come in over the side of {@code road}, and on some of them a tuft. */
    private void grow(LaidPieces wear, Ribbon road, double along, double aside, int seed) {
        double wide = 0.2 + 0.22 * Noise.of(seed, 54);
        Vec2 at = road.at(along, aside);
        Vec2 way = road.heading(along);
        AffineTransform turned = AffineTransform.getTranslateInstance(at.x(), at.y());
        turned.rotate(way.x(), way.y());
        wear.lay(turned.createTransformedShape(SoftShapes.mass(0, 0, wide, 0.09 + 0.03 * Noise.of(seed, 55), 0.22, seed)), this.growth.low());
        if (Noise.of(seed, 56) < 0.4) {
            SoftShapes.tuft(at.x(), at.y() + 0.05, 0.17 + 0.08 * Noise.of(seed, 57)).forEach(blade -> wear.lay(blade, this.growth.blades()));
        }
    }
}
