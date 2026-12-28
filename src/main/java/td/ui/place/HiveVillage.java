package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.DoubleBinaryOperator;

/** What feet and water have made of the open land where people live: yards before the doors, narrow lanes from door to door, and the pond. */
final class HiveVillage {

    private static final Color EARTH = new Color(0x302010);
    private static final Color EARTH_DESERTED = new Color(0x281C14);
    private static final Color YARD = new Color(0x382616);
    private static final Color YARD_DESERTED = new Color(0x2C2018);
    private static final Color LANE = new Color(0x382A1D);
    private static final Color LANE_DESERTED = new Color(0x312419);
    private static final Color SHORE = new Color(0x3B2B19);
    private static final Color SHORE_DESERTED = new Color(0x30251C);
    private static final Color BANK = new Color(0x0B1112);
    private static final Color WATER = new Color(0x111B1C);
    private static final Color SHINE = new Color(0x1A2A2C);
    private static final Color SHINE_DESERTED = new Color(0x141E1F);
    private static final Color REED = new Color(0x2C2F18);
    private static final Color PLANK = new Color(0x3A2C1F);
    private static final Color PLANK_GAP = new Color(0x231810);
    private static final Color COURT = new Color(0x1E1712);
    private static final Color COURT_FOOT = new Color(0x160F0A);
    /** The pond's water as corners round its middle, 1 to the edge of its cells. */
    private static final double[][] WATERLINE = {{-0.89, -0.1}, {-0.77, -0.52}, {-0.43, -0.76}, {0.07, -0.67}, {0.52, -0.85}, {0.8, -0.63},
        {0.88, -0.2}, {0.75, 0.32}, {0.43, 0.67}, {-0.03, 0.77}, {-0.5, 0.75}, {-0.81, 0.47}};
    /** Its bank round the water: broad here and thin there, or the pond would have a ring round it. */
    private static final double[][] SHORELINE = {{-1, -0.11}, {-0.89, -0.6}, {-0.47, -0.83}, {0.07, -0.71}, {0.57, -0.94}, {0.94, -0.74},
        {0.99, -0.23}, {0.81, 0.35}, {0.48, 0.75}, {-0.03, 0.85}, {-0.58, 0.87}, {-0.96, 0.55}};
    /** In cells: how far a yard reaches to its sides and before its door, and how near a road it may come. */
    private static final double YARD_WIDE = 0.78;
    private static final double YARD_TALL = 0.31;
    private static final double YARD_CLEAR = 0.4;

    private final HiveMap map;
    private final boolean swarms;

    HiveVillage(HiveMap map, boolean swarms) {
        this.map = map;
        this.swarms = swarms;
    }

    void lay(LaidPieces relief) {
        double west = this.map.woodEast() - 1;
        Color earth = this.swarms ? EARTH_DESERTED : EARTH;
        DoubleBinaryOperator uneven = Rises.uneven(1.6, 1.2, 681);
        new Rises(west, 0, this.map.wide() + 1 - west, this.map.tall())
                .lay(relief, (x, y) -> 0.35 + 0.9 * uneven.applyAsDouble(x, y),
                        (x, y) -> Math.min(this.map.gap(x, y) - 0.15, 1.35 - this.map.fromDwellings(x, y)), earth, List.of(earth));
        this.map.all(LandmarkKind.HOUSE, LandmarkKind.MILL).forEach(house -> this.yard(relief, house));
        this.map.all(LandmarkKind.CITY).forEach(city -> court(relief, city));
        relief.lay(new VillageLanes(this.map).trodden(), this.swarms ? LANE_DESERTED : LANE);
        this.map.all(LandmarkKind.POND).forEach(pond -> this.pond(relief, pond));
    }

    /** The ground trodden bare before the door of {@code house}, drawn back under it where a road runs close by. */
    private void yard(LaidPieces relief, Landmark house) {
        Vec2 door = HiveMap.foot(house);
        double back = Math.max(0.05, YARD_CLEAR + YARD_TALL - this.map.gap(door.x(), door.y()));
        relief.lay(SoftShapes.mass(door.x() + 0.05, door.y() - back, YARD_WIDE, YARD_TALL, 0.07, house.x() * 5 + house.y()),
                this.swarms ? YARD_DESERTED : YARD);
    }

    /** The paved court the city stands on. */
    private static void court(LaidPieces relief, Landmark city) {
        relief.lay(new Rectangle2D.Double(city.x() + 0.08, city.y() - 1, city.wide() + 1, city.tall() + 1.08), COURT_FOOT);
        relief.lay(new Rectangle2D.Double(city.x(), city.y() - 1, city.wide() + 1, city.tall() + 0.95), COURT);
    }

    private void pond(LaidPieces relief, Landmark pond) {
        relief.lay(outline(pond, SHORELINE), this.swarms ? SHORE_DESERTED : SHORE);
        Shape bank = outline(pond, WATERLINE);
        relief.lay(bank, BANK);
        Area water = new Area(bank);
        water.intersect(new Area(AffineTransform.getTranslateInstance(0.05, 0.13).createTransformedShape(bank)));
        relief.lay(water, WATER);
        Vec2 middle = HiveMap.middle(pond);
        double wide = pond.wide() / 2.0;
        double tall = pond.tall() / 2.0;
        double[][] shine = {{-0.6, 0.17}, {-0.27, -0.1}, {0.27, -0.23}, {0.7, -0.2}, {0.53, 0}, {0.07, 0.17}, {-0.33, 0.32}};
        for (double[] at : shine) {
            at[0] = middle.x() + at[0] * wide;
            at[1] = middle.y() + at[1] * tall;
        }
        relief.layWithin(water, FlatShapes.smooth(shine), this.swarms ? SHINE_DESERTED : SHINE);
        for (double[] at : new double[][] {{-0.84, -0.55}, {0.83, 0.6}, {-0.76, 0.76}}) {
            for (int blade = -1; blade <= 1; blade++) {
                double x = middle.x() + at[0] * wide + blade * 0.09;
                double foot = middle.y() + at[1] * tall + 0.13;
                relief.lay(FlatShapes.sliver(x, foot, x + blade * 0.08, foot - 0.47 + 0.07 * Math.abs(blade), 0.075), REED);
            }
        }
        landing(relief, HiveMap.foot(pond));
    }

    private static Path2D.Double outline(Landmark pond, double[][] line) {
        Vec2 middle = HiveMap.middle(pond);
        double[][] corners = new double[line.length][];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = new double[] {middle.x() + line[i][0] * pond.wide() / 2, middle.y() + line[i][1] * pond.tall() / 2};
        }
        return FlatShapes.smooth(corners);
    }

    /** A landing stage out from the shore at {@code foot}. */
    private static void landing(LaidPieces relief, Vec2 foot) {
        double west = foot.x() - 0.12;
        double north = foot.y() - 0.94;
        relief.lay(new Rectangle2D.Double(west + 0.04, north + 0.06, 0.24, 0.78), BANK);
        relief.lay(new Rectangle2D.Double(west, north, 0.24, 0.78), PLANK);
        for (int i = 1; i < 4; i++) {
            relief.lay(new Rectangle2D.Double(west, north + i * 0.2, 0.24, 0.03), PLANK_GAP);
        }
    }
}
