package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/** The river between the comb and the forest: the low cliff the comb ends in, the water at its foot and the bank a path runs along. */
final class HiveRiver {

    private static final Color ROCK = new Color(0x26211A);
    private static final Color ROCK_LIT = new Color(0x302A21);
    private static final Color ROCK_DARK = new Color(0x1B1713);
    private static final Color ROCK_DEEP = new Color(0x14110E);
    private static final Color EARTH = new Color(0x241D12);
    private static final Color GRAVEL = new Color(0x2C271D);
    private static final Color DEEP = new Color(0x0B1314);
    private static final Color WATER = new Color(0x121F21);
    private static final Color RUN = new Color(0x182A2D);
    private static final Color GLINT = new Color(0x22383B);
    private static final Color REED = new Color(0x262D17);
    private static final Color REED_LIT = new Color(0x323A1D);
    /** In cells: where a face's foot lies from its top, aside and down, below a corner that stands out and one that lies back. */
    private static final double[] FOOT_OUT = {0.32, 0.44};
    private static final double[] FOOT_BACK = {0.5, 0.2};
    /** In cells: how far under the comb the water is laid, and how finely its bank is cut. */
    private static final double UNDER = 1.2;
    private static final double TURN = 0.55;
    /** Down the river in cells: where gravel lies along the bank and how far, and where reeds stand. */
    private static final double[][] BEACHES = {{2.55, 0.5}, {6.15, 0.62}, {9.15, 0.34}};
    private static final double[] REEDS = {0.75, 4.35, 8.1};
    /** Down the river in cells: where the bank comes out into the water, how far up and down from there, and how far out. */
    private static final double[][] BAYS = {{3.1, 1.3, 0.12}, {8.3, 1.5, 0.15}, {11.1, 1.1, 0.1}};
    private static final List<Boulder> BOULDERS = List.of(new Boulder(new Vec2(0.56, 1.45), 0.1, 1.6, 4.4), new Boulder(new Vec2(0.7, 5.5), 0.075, 0, 3.4),
            new Boulder(new Vec2(0.52, 5.98), 0.18, 2.9, 1.5), new Boulder(new Vec2(0.45, 9.3), 0.13, 3.6, 1.9));

    private final HiveMap map;
    private final List<Vec2> comb;

    /** One in the water {@code at} so far past its west side and down the board, {@code wide} to its sides, and how many times as far the water it parts runs white {@code west} and {@code east} of it. */
    private record Boulder(Vec2 at, double wide, double west, double east) {
    }

    /** One at the foot of the outline {@code comb}. */
    HiveRiver(HiveMap map, List<Vec2> comb) {
        this.map = map;
        this.comb = comb;
    }

    /** Lays the water and the cliff over it: the comb goes on top. */
    void lay(LaidPieces relief) {
        this.map.all(LandmarkKind.RIVER).forEach(river -> {
            this.banks(relief, river);
            Shape water = this.water(river, 0);
            relief.lay(water, DEEP);
            relief.layWithin(water, this.water(river, -0.05), WATER);
            this.current(relief, river, water);
            this.shade(relief);
            this.cliff(relief);
            BOULDERS.forEach(boulder -> lay(relief, boulder, river.x() + boulder.at().x()));
            for (int i = 0; i < REEDS.length; i++) {
                reeds(relief, this.bank(river, REEDS[i]) - 0.02, REEDS[i], i);
            }
        });
    }

    /** The face of the cliff as it is seen, from a little under the comb to a little over the water. */
    Shape cliff() {
        Path2D.Double face = new Path2D.Double();
        this.comb.forEach(at -> FlatShapes.to(face, at.x() - 0.08, at.y() - 0.06));
        for (int i = this.comb.size() - 1; i >= 0; i--) {
            FlatShapes.to(face, this.foot(i)[0] - 0.1, this.foot(i)[1] - 0.06);
        }
        face.closePath();
        return face;
    }

    /** Lays what the roads cross the water on: over their beds. */
    void cross(LaidPieces relief) {
        this.map.all(LandmarkKind.RIVER).forEach(river -> new RiverCrossings(this.map, river).lay(relief));
    }

    /** What moves on the water, on every river of the map. */
    List<RiverRun> runs() {
        return this.map.all(LandmarkKind.RIVER).stream().map(river -> new RiverRun(river, this.open(river), (y, share) -> this.along(river, y, share))).toList();
    }

    /** The water nothing lies on or stands in: clear of the cliff's shade, the crossings, the boulders and the reeds. */
    private Area open(Landmark river) {
        Area open = new Area(this.water(river, -0.05));
        open.subtract(new Area(this.fromComb(0.13, 0.12)));
        open.subtract(new RiverCrossings(this.map, river).covers());
        for (Boulder boulder : BOULDERS) {
            double reach = boulder.wide() * 1.25;
            open.subtract(new Area(new Ellipse2D.Double(river.x() + boulder.at().x() - reach, boulder.at().y() - reach, 2 * reach, 2 * reach)));
        }
        for (double y : REEDS) {
            open.subtract(new Area(new Rectangle2D.Double(this.bank(river, y) - 0.26, y - 0.75, 1, 1.05)));
        }
        return open;
    }

    /** How far across the board the water runs at {@code y} that keeps to {@code share} of the way from the cliff to the bank. */
    private double along(Landmark river, double y, double share) {
        return foot(river) + share * (this.bank(river, y) - foot(river));
    }

    /** Bared earth along the water, broad in one place and none in the next, and gravel where it runs slower. */
    private void banks(LaidPieces relief, Landmark river) {
        relief.lay(this.down(river, y -> this.bank(river, y) + 0.02 + 0.13 * Noise.of((int) Math.round(y / TURN), 711)), EARTH);
        for (int i = 0; i < BEACHES.length; i++) {
            double y = BEACHES[i][0];
            relief.lay(SoftShapes.mass(this.bank(river, y) - 0.02, y, 0.15, BEACHES[i][1], 0.16, 712 + i), GRAVEL);
        }
    }

    private Shape water(Landmark river, double out) {
        return this.down(river, y -> this.bank(river, y) + out);
    }

    /** Everything from under the comb to {@code east}, as it winds down the board. */
    private Shape down(Landmark river, DoubleUnaryOperator east) {
        Path2D.Double shape = new Path2D.Double();
        double end = river.y() + river.tall() + TURN;
        shape.moveTo(river.x() - UNDER, river.y());
        double x = east.applyAsDouble(river.y());
        shape.lineTo(x, river.y());
        for (double y = river.y() + TURN; y <= end; y += TURN) {
            double next = east.applyAsDouble(y);
            shape.curveTo(x, y - TURN * 0.6, next, y - TURN * 0.4, next, y);
            x = next;
        }
        shape.lineTo(river.x() - UNDER, end);
        shape.closePath();
        return shape;
    }

    /** Where the water ends toward the open land at {@code y}: in broad bights, with a small turn here and there. */
    private double bank(Landmark river, double y) {
        double x = river.x() + 0.9 + 0.07 * Math.sin(y * 1.15 + 0.6) + 0.08 * (Noise.of((int) Math.round(y / TURN), 705) - 0.5);
        for (double[] bay : BAYS) {
            x -= bay[2] * Easing.inOut(1 - Math.abs(y - bay[0]) / bay[1]);
        }
        return x;
    }

    /** Where the cliff's foot lies at {@code y}, broadly. */
    private static double foot(Landmark river) {
        return river.x() + 0.2;
    }

    /** The run of the water: long bands that swing from side to side and thin out at both ends, a few of them with light on them. */
    private void current(LaidPieces relief, Landmark river, Shape water) {
        double[][] bands = {{0.2, 2.6, 0.62, 0.15}, {2.3, 2.5, 0.42, 0.12}, {4.4, 3.0, 0.6, 0.16}, {7.0, 2.7, 0.45, 0.14}, {9.3, 2.4, 0.62, 0.13}, {11.2, 2.4, 0.5, 0.15}};
        for (int i = 0; i < bands.length; i++) {
            double[] at = bands[i];
            relief.layWithin(water, this.run(river, at[0], at[1], at[2], at[3], i), RUN);
            relief.layWithin(water, this.run(river, at[0] + at[1] * 0.2, at[1] * 0.42, at[2] + 0.05, at[3] * 0.36, i), GLINT);
        }
    }

    private Shape run(Landmark river, double from, double tall, double share, double wide, int seed) {
        int turns = 6;
        double[][] rim = new double[2 * turns][];
        for (int i = 0; i <= turns; i++) {
            double along = (double) i / turns;
            double y = from + along * tall;
            double x = this.along(river, y, share) + 0.07 * Math.sin(y * 2.1 + seed);
            double half = wide / 2 * Math.sin(Math.PI * along) * (0.8 + 0.4 * Noise.of(seed, i + 720));
            rim[i] = new double[] {x + half, y};
            if (i > 0 && i < turns) {
                rim[2 * turns - i] = new double[] {x - half, y};
            }
        }
        return FlatShapes.smooth(rim);
    }

    /** The shade the cliff throws on the water. */
    private void shade(LaidPieces relief) {
        relief.lay(this.fromComb(0.13, 0.12), DEEP);
    }

    /** All that lies west of the cliff's foot, and {@code x, y} past it. */
    private Shape fromComb(double x, double y) {
        Path2D.Double shape = new Path2D.Double();
        shape.moveTo(this.comb.getFirst().x() - UNDER, this.comb.getFirst().y());
        for (int i = 0; i < this.comb.size(); i++) {
            double[] foot = this.foot(i);
            shape.lineTo(foot[0] + x, foot[1] + y);
        }
        shape.lineTo(this.comb.getLast().x() - UNDER, this.comb.getLast().y());
        shape.closePath();
        return shape;
    }

    /** The foot of the cliff under the corner {@code i} of the comb. */
    private double[] foot(int i) {
        double[] past = this.standsOut(i) ? FOOT_OUT : FOOT_BACK;
        Vec2 top = this.comb.get(i);
        return new double[] {top.x() + past[0] + 0.1 * (Noise.of(i, 703) - 0.5), top.y() + past[1] + 0.1 * (Noise.of(i, 704) - 0.5)};
    }

    private boolean standsOut(int i) {
        return this.comb.get(i).x() > this.comb.get(i == 0 ? 1 : i - 1).x();
    }

    /** A face below each side of the comb's outline, those toward the viewer broken into planes with a ledge between them. */
    private void cliff(LaidPieces relief) {
        for (int i = 0; i + 1 < this.comb.size(); i++) {
            double[] a = {this.comb.get(i).x(), this.comb.get(i).y()};
            double[] b = {this.comb.get(i + 1).x(), this.comb.get(i + 1).y()};
            double[] footA = this.foot(i);
            double[] footB = this.foot(i + 1);
            if (this.standsOut(i)) {
                face(relief, i, a, b, footA, footB);
            } else {
                relief.lay(ROCK_DEEP, a, b, footB, footA);
                relief.lay(ROCK_DARK, a, between(a, b, 0.55), between(footA, footB, 0.35), footA);
            }
        }
    }

    private static void face(LaidPieces relief, int seed, double[] a, double[] b, double[] footA, double[] footB) {
        relief.lay(ROCK_DARK, a, b, footB, footA);
        double s = 0.22 + 0.16 * Noise.of(seed, 701);
        double t = 0.62 + 0.16 * Noise.of(seed, 702);
        relief.lay(ROCK, between(a, b, s), between(a, b, t), between(footA, footB, t - 0.12), between(footA, footB, s + 0.1));
        relief.lay(ROCK_DEEP, between(a, b, t), between(a, b, t + 0.12), between(footA, footB, t + 0.04), between(footA, footB, t - 0.12));
        double[] west = between(between(a, b, t), between(footA, footB, t - 0.12), 0.46);
        double[] east = between(between(a, b, s), between(footA, footB, s + 0.1), 0.6);
        relief.lay(ROCK_LIT, west, east, new double[] {east[0] - 0.01, east[1] + 0.06}, new double[] {west[0] + 0.02, west[1] + 0.05});
    }

    private static double[] between(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
    }

    /** A boulder the water parts at: it breaks at the stone's shoulders, not above it. */
    private static void lay(LaidPieces relief, Boulder boulder, double x) {
        double y = boulder.at().y();
        wake(relief, x, y, -boulder.wide(), boulder.west());
        wake(relief, x, y, boulder.wide(), boulder.east());
        relief.lay(WoodThings.boulder(boulder.wide(), false, (int) (y * 7)), x, y);
    }

    /** The white water that runs off one shoulder of a stone at {@code x, y}, {@code aside} from its middle and {@code far} times as far down. */
    private static void wake(LaidPieces relief, double x, double y, double aside, double far) {
        if (far > 0) {
            double wide = Math.abs(aside);
            relief.lay(FlatShapes.smooth(new double[][] {{x + aside * 0.8, y - wide * 0.6}, {x + aside * 1.3, y - wide * 0.1}, {x + aside * 1.55, y + wide * far * 0.45},
                {x + aside * 1.75, y + wide * far}, {x + aside * 1.25, y + wide * far * 0.4}, {x + aside * 0.95, y + wide * 0.1}}), GLINT);
        }
    }

    /** A stand of reeds at the water's edge. */
    private static void reeds(LaidPieces relief, double x, double y, int seed) {
        for (int i = 0; i < 9; i++) {
            double foot = y + 0.055 * i - 0.2;
            double root = x + 0.15 * (Noise.of(seed, i + 730) - 0.6);
            double lean = 0.22 * (Noise.of(seed, i + 740) - 0.4);
            relief.lay(FlatShapes.sliver(root, foot, root + lean, foot - 0.34 - 0.2 * Noise.of(seed, i + 750), 0.065), i % 3 == 1 ? REED_LIT : REED);
        }
    }
}
