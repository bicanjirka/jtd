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
import java.util.ArrayList;
import java.util.Comparator;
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
    private static final Color SHORE = new Color(0x2E2216);
    private static final Color BANK = new Color(0x0B1112);
    private static final Color WATER = new Color(0x111B1C);
    private static final Color SHINE = new Color(0x1A2A2C);
    private static final Color SHINE_DESERTED = new Color(0x141E1F);
    private static final Color REED = new Color(0x2C2F18);
    private static final Color PLANK = new Color(0x3A2C1F);
    private static final Color PLANK_GAP = new Color(0x231810);
    private static final Color COURT = new Color(0x1E1712);
    private static final Color COURT_FOOT = new Color(0x160F0A);
    private static final double LANE_WIDE = 0.12;
    /** In cells: how near a road of the game a lane of the village may come, and how long one may be. */
    private static final double CLEAR_OF_ROAD = 0.42;
    private static final double LONGEST = 3.05;
    /** The pond's water and its shore as corners round its middle, 1 to the edge of its cells. */
    private static final double[][] WATERLINE = {{-0.89, -0.1}, {-0.77, -0.52}, {-0.43, -0.76}, {0.07, -0.67}, {0.52, -0.85}, {0.8, -0.63},
        {0.88, -0.2}, {0.75, 0.32}, {0.43, 0.67}, {-0.03, 0.77}, {-0.5, 0.75}, {-0.81, 0.47}};
    private static final double SHORE_PAST = 1.1;

    private final HiveMap map;
    private final boolean swarms;

    /** A way from one door to another. */
    private record Link(int from, int to, double length) {
    }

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
        this.map.all(LandmarkKind.HOUSE).forEach(house -> {
            Vec2 door = HiveMap.foot(house);
            relief.lay(SoftShapes.mass(door.x() + 0.1, door.y() - 0.05, 0.72, 0.27, 0.13, house.x() * 5 + house.y()),
                    this.swarms ? YARD_DESERTED : YARD);
        });
        this.map.all(LandmarkKind.CITY).forEach(city -> court(relief, city));
        this.lanes(relief);
        this.map.all(LandmarkKind.POND).forEach(pond -> this.pond(relief, pond));
    }

    /** The paved court the city stands on. */
    private static void court(LaidPieces relief, Landmark city) {
        relief.lay(new Rectangle2D.Double(city.x() + 0.08, city.y() - 1, city.wide() + 1, city.tall() + 1.08), COURT_FOOT);
        relief.lay(new Rectangle2D.Double(city.x(), city.y() - 1, city.wide() + 1, city.tall() + 0.95), COURT);
    }

    /** The shortest lanes that join the doors, the kept hive, the city and the landing, and never cross a road. */
    private void lanes(LaidPieces relief) {
        List<Vec2> ends = new ArrayList<>();
        this.map.all(LandmarkKind.HOUSE, LandmarkKind.CITY).forEach(at -> ends.add(HiveMap.foot(at)));
        this.map.all(LandmarkKind.VILLAGE_HIVE).forEach(hive -> ends.add(HiveMap.middle(hive)));
        this.map.all(LandmarkKind.POND).forEach(pond -> ends.add(HiveMap.foot(pond)));
        List<Link> links = new ArrayList<>();
        for (int a = 0; a < ends.size(); a++) {
            for (int b = a + 1; b < ends.size(); b++) {
                links.add(new Link(a, b, Math.hypot(ends.get(a).x() - ends.get(b).x(), ends.get(a).y() - ends.get(b).y())));
            }
        }
        links.sort(Comparator.comparingDouble(Link::length));
        int[] joined = new int[ends.size()];
        for (int i = 0; i < joined.length; i++) {
            joined[i] = i;
        }
        for (Link link : links) {
            List<Vec2> way = this.way(ends.get(link.from()), ends.get(link.to()));
            int from = joined[link.from()];
            int to = joined[link.to()];
            if (from != to && link.length() < LONGEST && way.stream().allMatch(at -> this.map.gap(at.x(), at.y()) > CLEAR_OF_ROAD)) {
                for (int i = 0; i < joined.length; i++) {
                    joined[i] = joined[i] == to ? from : joined[i];
                }
                relief.lay(SoftShapes.strip(List.of(way), LANE_WIDE), this.swarms ? LANE_DESERTED : LANE);
            }
        }
    }

    /** From {@code a} to {@code b} in a bow away from the pond. */
    private List<Vec2> way(Vec2 a, Vec2 b) {
        double mx = (a.x() + b.x()) / 2;
        double my = (a.y() + b.y()) / 2;
        double nx = -(b.y() - a.y());
        double ny = b.x() - a.x();
        double length = Math.max(1e-6, Math.hypot(nx, ny));
        double bow = 0.07 * length;
        for (Landmark pond : this.map.all(LandmarkKind.POND)) {
            Vec2 middle = HiveMap.middle(pond);
            bow *= nx * (middle.x() - mx) + ny * (middle.y() - my) > 0 ? -1 : 1;
        }
        double cx = mx + nx / length * bow * 2;
        double cy = my + ny / length * bow * 2;
        List<Vec2> way = new ArrayList<>();
        for (int i = 0; i <= 20; i++) {
            double t = i / 20.0;
            way.add(new Vec2((1 - t) * (1 - t) * a.x() + 2 * t * (1 - t) * cx + t * t * b.x(),
                    (1 - t) * (1 - t) * a.y() + 2 * t * (1 - t) * cy + t * t * b.y()));
        }
        return way;
    }

    private void pond(LaidPieces relief, Landmark pond) {
        relief.lay(outline(pond, SHORE_PAST), SHORE);
        Shape bank = outline(pond, 1);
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

    private static Path2D.Double outline(Landmark pond, double past) {
        Vec2 middle = HiveMap.middle(pond);
        double[][] corners = new double[WATERLINE.length][];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = new double[] {middle.x() + WATERLINE[i][0] * past * pond.wide() / 2, middle.y() + WATERLINE[i][1] * past * pond.tall() / 2};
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
