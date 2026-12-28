package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Shape;
import java.util.Comparator;
import java.util.List;

/**
 * The village's fields, off the roads where the open land has most room: small, each under another crop, and soft enough at their edges
 * and in their tones that they read as ground. Left alone they go grey, and whoever fled went straight across them.
 */
final class Fields {

    private static final Crop PLOUGHED = new Crop(new Color(0x2C1E11), new Color(0x24190D), 0.42);
    private static final Crop PLOUGHED_GREY = new Crop(new Color(0x261E16), new Color(0x1E1711), 0.42);
    private static final Crop GREEN = new Crop(new Color(0x26240E), new Color(0x2C3512), 0.66);
    private static final Crop GREEN_GREY = new Crop(new Color(0x24211A), new Color(0x2B281C), 0.5);
    private static final Crop STUBBLE = new Crop(new Color(0x322B12), new Color(0x2B260F), 0.5);
    private static final Crop STUBBLE_GREY = new Crop(new Color(0x2A251B), new Color(0x252118), 0.45);
    private static final Crop RIPE = new Crop(new Color(0x40340C), new Color(0x4A3C10), 0.55);
    private static final Crop RIPE_GREY = new Crop(new Color(0x2E2A1F), new Color(0x343024), 0.45);

    private final HiveMap map;
    private final boolean lives;

    /** What a field bears: the tone of its ground, that of the broad rows on it, and how much of the ground they take. */
    private record Crop(Color ground, Color rows, double broad) {
    }

    Fields(HiveMap map, boolean lives) {
        this.map = map;
        this.lives = lives;
    }

    void lay(LaidPieces relief) {
        double west = this.map.woodEast() + 1.15;
        double north = this.map.tall() / 2;
        List<Vec2> room = Clearings.of(this.map, west, north, this.map.wide() - west - 2, this.map.tall() - north - 0.5, 2);
        if (!room.isEmpty()) {
            this.furrowAndCrop(relief, room.get(0));
            this.mown(relief, room.get(1));
        }
        this.map.all(LandmarkKind.HOUSE).stream().min(Comparator.comparingInt(Landmark::x)).ifPresent(house -> this.strips(relief, HiveMap.foot(house)));
        this.map.all(LandmarkKind.CART).forEach(cart -> this.ripe(relief, cart));
    }

    /** A field just ploughed, and a green one beside it. */
    private void furrowAndCrop(LaidPieces relief, Vec2 at) {
        this.field(relief, new Plot(new Vec2(at.x() - 0.5, at.y() + 0.05), 1.3, 0.95, 71), 5, this.lives ? PLOUGHED : PLOUGHED_GREY);
        this.field(relief, new Plot(new Vec2(at.x() + 0.66, at.y() + 0.09), 1.05, 0.87, 74), 4, this.lives ? GREEN : GREEN_GREY);
    }

    /** A mown field, its hay set up to dry. */
    private void mown(LaidPieces relief, Vec2 at) {
        this.field(relief, new Plot(new Vec2(at.x() - 0.1, at.y() - 0.02), 2, 0.85, 77), 4, this.lives ? STUBBLE : STUBBLE_GREY);
        relief.lay(FieldThings.haycock(0.24, this.lives, 1), at.x() - 0.35, at.y() + 0.02);
        relief.lay(FieldThings.haycock(0.19, this.lives, 2), at.x() + 0.35, at.y() + 0.22);
    }

    /** Two narrow strips toward the forest, those of the house whose {@code door} is nearest to it. */
    private void strips(LaidPieces relief, Vec2 door) {
        Vec2 at = new Vec2(door.x() - 1.38, door.y() - 0.16);
        this.field(relief, new Plot(new Vec2(at.x(), at.y() - 0.42), 1, 0.72, 80), 3, this.lives ? GREEN : GREEN_GREY);
        this.field(relief, new Plot(new Vec2(at.x() + 0.06, at.y() + 0.42), 1.05, 0.75, 83), 4, this.lives ? STUBBLE : STUBBLE_GREY);
    }

    /** A piece of ground round {@code middle}, {@code wide} by {@code tall}, cut as its {@code seed} has it. */
    private record Plot(Vec2 middle, double wide, double tall, int seed) {

        private Shape shape() {
            return SoftShapes.plot(this.middle.x(), this.middle.y(), this.wide, this.tall, this.seed);
        }
    }

    private void field(LaidPieces relief, Plot plot, int rows, Crop crop) {
        relief.lay(plot.shape(), crop.ground());
        this.rows(relief, plot, rows, crop);
    }

    /** Broad rows across {@code plot}, all bowed one way, none as long as the next, here and there one that breaks off. */
    private void rows(LaidPieces relief, Plot plot, int rows, Crop crop) {
        Shape within = plot.shape();
        int seed = plot.seed();
        double apart = plot.tall() / rows;
        double bow = 0.12 * (Noise.of(seed, 20) - 0.5) + (seed % 2 == 0 ? 0.05 : -0.05);
        for (int i = 0; i < rows; i++) {
            double from = plot.middle().x() - plot.wide() * (0.6 + 0.12 * Noise.of(seed, i + 21));
            double to = plot.middle().x() + plot.wide() * (0.6 + 0.12 * Noise.of(seed, i + 31));
            boolean breaksOff = Noise.of(seed, i + 41) < (this.lives ? 0.2 : 0.6);
            double end = breaksOff ? from + (to - from) * (0.45 + 0.3 * Noise.of(seed, i + 51)) : to;
            double thick = apart * crop.broad() * (0.85 + 0.3 * Noise.of(seed, i + 61));
            relief.layWithin(within, SoftShapes.band(from, end, plot.middle().y() - plot.tall() / 2 + (i + 0.5) * apart, thick, bow), crop.rows());
        }
    }

    /** The field the farm road leads to, behind {@code cart}: ripe grain, one corner of it mown; trodden down once nobody is left to bring it in. */
    private void ripe(LaidPieces relief, Landmark cart) {
        Plot plot = new Plot(new Vec2(cart.x() + 0.12, cart.y() - 1.02), 1.95, 1.2, 91);
        double x = plot.middle().x();
        double y = plot.middle().y();
        Crop mown = this.lives ? STUBBLE : STUBBLE_GREY;
        Shape within = plot.shape();
        this.field(relief, plot, 4, this.lives ? RIPE : RIPE_GREY);
        relief.layWithin(within, SoftShapes.mass(x - 0.82, y + 0.5, 0.72, 0.42, 0.1, 93), mown.ground());
        if (!this.lives) {
            relief.layWithin(within, SoftShapes.mass(x + 0.1, y - 0.2, 0.62, 0.17, 0.3, 95), mown.rows());
            relief.layWithin(within, SoftShapes.mass(x + 0.62, y + 0.2, 0.3, 0.13, 0.3, 96), mown.rows());
        }
        relief.lay(FieldThings.sheaves(this.lives), x - 0.66, y + 0.42);
    }
}
