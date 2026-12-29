package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;

/** What feet and water have made of the open land where people live: yards before the doors, narrow lanes from door to door, and the pond. */
final class HiveVillage {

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
    private static final Color APRON = new Color(0x292414);
    private static final Color APRON_DESERTED = new Color(0x231C15);
    private static final Color COURT_FOOT = new Color(0x160F0A);
    /** The pond's bank round its water ({@link PondShape}): broad here and thin there, or the pond would have a ring round it. */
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
        this.map.all(LandmarkKind.HOUSE, LandmarkKind.MILL).forEach(house -> this.yard(relief, house));
        this.map.all(LandmarkKind.CITY).forEach(city -> this.court(relief, city));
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

    /** The paved court the city stands on, behind its two walls, and the bare ground in the bend before them. */
    private void court(LaidPieces relief, Landmark city) {
        relief.lay(SoftShapes.mass(city.x() + 0.66, city.y() + 3.18, 0.62, 0.46, 0.12, city.x()), this.swarms ? APRON_DESERTED : APRON);
        for (double wider : new double[] {0.14, 0.04}) {
            Shape court = LaidPieces.outline(-1, 0.6, -0.8, CityPlan.y(-0.8, 0) + wider, 2.25, CityPlan.y(2.25, 0) + wider, 4, CityPlan.y(2.25, 1.75) + wider, 4, -1, -1, -1);
            relief.lay(AffineTransform.getTranslateInstance(city.x(), city.y()).createTransformedShape(court), wider > 0.1 ? COURT_FOOT : COURT);
        }
        relief.lay(FieldThings.scree(4, city.y() + city.tall()), city.x() + 0.6, city.y() + 3.3);
    }

    private void pond(LaidPieces relief, Landmark pond) {
        Vec2 middle = HiveMap.middle(pond);
        AffineTransform there = AffineTransform.getTranslateInstance(middle.x(), middle.y());
        relief.lay(there.createTransformedShape(PondShape.line(SHORELINE, pond.wide(), pond.tall())), this.swarms ? SHORE_DESERTED : SHORE);
        Shape bank = there.createTransformedShape(PondShape.water(pond.wide(), pond.tall()));
        relief.lay(bank, BANK);
        Area water = new Area(bank);
        water.intersect(new Area(AffineTransform.getTranslateInstance(0.05, 0.13).createTransformedShape(bank)));
        relief.lay(water, WATER);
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
