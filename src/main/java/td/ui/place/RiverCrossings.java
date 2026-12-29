package td.ui.place;

import td.board.Landmark;
import td.path.Vec2;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** How the roads get over the river: the main one by a wooden footbridge, any other by a ford of flat stones, sunk and mossy while nobody comes by. */
final class RiverCrossings {

    private static final Color UNDER = new Color(0x080D0D);
    private static final Color GAP = new Color(0x1C130B);
    private static final List<Color> PLANKS = List.of(new Color(0x36281A), new Color(0x3B2C1C), new Color(0x32251A), new Color(0x3A2A1A));
    private static final Color LOG = new Color(0x2C2015);
    private static final Color LOG_LIT = new Color(0x443323);
    private static final Color LOG_SHADE = new Color(0x150E08);
    private static final Color SHALLOW = new Color(0x1C2A26);
    private static final Color SHALLOW_LIT = new Color(0x263630);
    private static final Color STONE = new Color(0x36322A);
    private static final Color STONE_LIT = new Color(0x3E3A31);
    private static final Color STONE_SIDE = new Color(0x15140F);
    private static final Color RAMP = new Color(0x1C140C);
    /** The steps down the cliff from the comb to the water: wax trodden over the first of them, wet rock the last; the wax as dull as the comb's. */
    private static final List<Color> TREADS = List.of(new Color(0x3A270F), new Color(0x382817), new Color(0x33291C), new Color(0x2D271D));
    private static final List<Color> DULL_TREADS = List.of(new Color(0x2E2519), new Color(0x2F271B), new Color(0x2E271C), new Color(0x2D271D));
    private static final Color SUNK = new Color(0x1A2829);
    private static final Color MOSS = new Color(0x202C1C);
    /** In cells: from where to where past the middle of the river the bridge goes, half its breadth and how broad a plank is. */
    private static final double WEST = -0.98;
    private static final double EAST = 0.55;
    private static final double HALF = 0.4;
    private static final double PLANK = 0.17;
    /** The ford's stones along the road from the middle of the river, aside of it, and how far they reach. */
    private static final double[][] STONES = {{-0.44, -0.04, 0.17, 0.2}, {-0.13, 0.1, 0.16, 0.18}, {-0.07, -0.2, 0.11, 0.1}, {0.18, -0.05, 0.17, 0.19}, {0.24, 0.24, 0.1, 0.09},
        {0.49, 0.06, 0.15, 0.18}};

    private final HiveMap map;
    private final Landmark river;

    RiverCrossings(HiveMap map, Landmark river) {
        this.map = map;
        this.river = river;
    }

    void lay(LaidPieces relief) {
        for (HiveRoads.Road road : this.roads()) {
            LaidPieces crossing = this.isBridged(road) ? bridge() : ford(road.open(), this.map.swarms() ? TREADS : DULL_TREADS);
            relief.lay(crossing, this.over(road.line()));
        }
    }

    /** The water they hide: under the bridge and its shade, and under the stones of a ford in use. */
    Area covers() {
        Area covers = new Area();
        for (HiveRoads.Road road : this.roads()) {
            AffineTransform at = this.over(road.line());
            if (this.isBridged(road)) {
                covers.add(new Area(at.createTransformedShape(new Rectangle2D.Double(WEST, -HALF - 0.2, EAST - WEST, 2 * HALF + 0.4))));
            } else if (road.open()) {
                for (int i = 0; i < STONES.length; i++) {
                    covers.add(new Area(at.createTransformedShape(slab(STONES[i], 0, 0, 1.1, i))));
                }
            }
        }
        return covers;
    }

    /** Those that cross it, the main one last. */
    private List<HiveRoads.Road> roads() {
        return this.map.roads().all().reversed().stream().filter(road -> road.runsOver(this.river)).toList();
    }

    private boolean isBridged(HiveRoads.Road road) {
        return road == this.map.roads().main();
    }

    /** The middle of the river on {@code line}, turned so that the way across it runs to the right. */
    private AffineTransform over(List<Vec2> line) {
        double middle = this.river.x() + this.river.wide() / 2.0;
        int nearest = 1;
        for (int i = 1; i < line.size() - 1; i++) {
            if (Math.abs(line.get(i).x() - middle) < Math.abs(line.get(nearest).x() - middle) && line.get(i).y() > this.river.y() + 3) {
                nearest = i;
            }
        }
        Vec2 a = line.get(nearest - 1);
        Vec2 b = line.get(nearest + 1);
        double side = Math.signum(b.x() - a.x());
        AffineTransform at = AffineTransform.getTranslateInstance(line.get(nearest).x(), line.get(nearest).y());
        at.rotate((b.x() - a.x()) * side, (b.y() - a.y()) * side);
        return at;
    }

    private static LaidPieces bridge() {
        LaidPieces bridge = new LaidPieces();
        // Its shade runs out toward the bank, short of the ford's stones.
        bridge.cut(UNDER, WEST + 0.3, HALF - 0.05, EAST - 0.1, HALF - 0.05, EAST - 0.2, HALF + 0.07, EAST - 0.45, HALF + 0.2, WEST + 0.42, HALF + 0.2);
        bridge.cut(GAP, WEST + 0.04, -HALF + 0.03, EAST - 0.04, -HALF + 0.03, EAST - 0.04, HALF - 0.02, WEST + 0.04, HALF - 0.02);
        int planks = (int) Math.round((EAST - WEST) / PLANK);
        for (int i = 0; i < planks; i++) {
            double x = WEST + i * PLANK;
            double far = -HALF - 0.05 * Noise.of(i, 761);
            double near = HALF + 0.06 * Noise.of(i, 762);
            double skew = 0.02 * (Noise.of(i, 763) - 0.5);
            bridge.cut(PLANKS.get((int) (PLANKS.size() * Noise.of(i, 764))), x + 0.012 + skew, far, x + PLANK - 0.012 + skew, far, x + PLANK - 0.012 - skew, near, x + 0.012 - skew, near);
        }
        // The rail on the ford's side ends earlier: that way comes up beside it.
        for (int side = -1; side <= 1; side += 2) {
            double y = side * (HALF - 0.02);
            double east = side < 0 ? EAST : EAST - PLANK;
            StandingPieces.beam(bridge, LOG_SHADE, 0.07, WEST + 0.02, y + 0.045, east - 0.02, y + 0.045);
            StandingPieces.beam(bridge, LOG, 0.085, WEST, y, east, y - 0.01 * side);
            StandingPieces.beam(bridge, LOG_LIT, 0.03, WEST, y - 0.025, east, y - 0.025 - 0.01 * side);
            for (double x : new double[] {WEST + 0.07, east - 0.09}) {
                StandingPieces.beam(bridge, LOG_SHADE, 0.11, x + 0.03, y + 0.07, x + 0.03, y - 0.12);
                StandingPieces.beam(bridge, LOG, 0.11, x, y + 0.05, x, y - 0.17);
                StandingPieces.beam(bridge, LOG_LIT, 0.11, x, y - 0.12, x, y - 0.19);
            }
        }
        return bridge;
    }

    private static LaidPieces ford(boolean open, List<Color> treads) {
        LaidPieces ford = new LaidPieces();
        if (open) {
            ramp(ford, treads);
            ford.lay(SoftShapes.mass(0.02, 0, 0.6, 0.42, 0.1, 771), SHALLOW);
            ford.lay(SoftShapes.mass(-0.1, 0.05, 0.4, 0.22, 0.2, 772), SHALLOW_LIT);
        }
        for (int i = 0; i < STONES.length; i++) {
            double[] at = STONES[i];
            if (open) {
                ford.lay(slab(at, 0.02, 0.05, 1.03, i), STONE_SIDE);
                ford.lay(slab(at, 0, 0, 1, i), STONE);
                ford.lay(slab(at, -0.02, -0.015, 0.68, i), STONE_LIT);
            } else if (i > 0) {
                ford.lay(slab(at, 0, 0, 0.92, i), SUNK);
            }
        }
        if (!open) {
            for (int i = 0; i < 7; i++) {
                double x = -0.3 + 0.13 * i + 0.1 * Noise.of(i, 767);
                double y = 0.3 * (Noise.of(i, 768) - 0.4);
                // Down the river, which the way over it crosses aslant.
                ford.lay(FlatShapes.sliver(x, y, x - 0.2 - 0.1 * Noise.of(i, 769), y + 0.22 + 0.1 * Noise.of(i, 770), 0.06), MOSS);
            }
        }
        return ford;
    }

    /** Steps in {@code tones} worn into the cliff by those who go to the ford. */
    private static void ramp(LaidPieces ford, List<Color> tones) {
        double[][] treads = {{-1.2, -1.0, 0.25}, {-1.02, -0.79, 0.3}, {-0.81, -0.6, 0.33}, {-0.62, -0.42, 0.36}};
        for (int i = 0; i < treads.length; i++) {
            double from = treads[i][0];
            double to = treads[i][1];
            double far = -treads[i][2] - 0.07 * Noise.of(i, 765);
            double near = treads[i][2] + 0.07 * Noise.of(i, 766);
            ford.cut(RAMP, from, far, to + 0.05, far - 0.01, to + 0.09, far * 0.3, to + 0.05, near * 0.4, to + 0.07, near + 0.02, from, near);
            ford.cut(tones.get(i), from, far + 0.02, to, far + 0.05, to + 0.03, far * 0.3, to - 0.01, near * 0.4, to + 0.01, near - 0.03, from, near - 0.02);
        }
    }

    /** A flat stone with broken sides that reaches as {@code at} says, moved by {@code x, y} and {@code size} times as large. */
    private static Path2D.Double slab(double[] at, double x, double y, double size, int seed) {
        double[][] corners = new double[7][];
        for (int i = 0; i < corners.length; i++) {
            double angle = 2 * Math.PI * (i + 0.6 * (Noise.of(seed, i + 775) - 0.5)) / corners.length + seed;
            double out = size * (0.88 + 0.24 * Noise.of(seed, i + 785));
            corners[i] = new double[] {at[0] + x + Math.cos(angle) * at[2] * out, at[1] + y + Math.sin(angle) * at[3] * out};
        }
        return FlatShapes.polygon(corners);
    }
}
