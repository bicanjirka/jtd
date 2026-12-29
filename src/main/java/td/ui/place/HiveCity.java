package td.ui.place;

import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The city, aslant over the board's far corner: a wall with its gate on the road and a tower where it turns back, behind it
 * roof over roof up to an inner wall, and over that the great hall and the spires. Who comes out of the open gate comes from
 * under it; over the shut one the brood goes, so then all of the gate is behind it. Laid from the corner of its cells, whose
 * foot is {@link #WIDE} / 2 across and {@link #TALL} down.
 */
final class HiveCity {

    static final double WIDE = 3;
    static final double TALL = 4;
    static final CityHouse.Roof TILES = new CityHouse.Roof(new Color(0x44352E), new Color(0x2F231F), new Color(0x392C27));
    private static final CityHouse.Roof SLATE = new CityHouse.Roof(new Color(0x403B37), new Color(0x292623), new Color(0x35312D));
    private static final CityHouse.Roof CLAY = new CityHouse.Roof(new Color(0x50392D), new Color(0x36261F), new Color(0x432F26));
    private static final List<CityHouse.Roof> ROOFS = List.of(TILES, CLAY, SLATE, TILES, CLAY);
    /** Where the outer wall turns back at the near corner, and the inner one; how far that lies behind the gate's wall. */
    private static final double CORNER = 2.25;
    private static final double INNER_CORNER = 1.3;
    private static final double INNER = 1.2;
    private static final double HIGH = 0.46;
    /** How far from house to house. */
    private static final double LOT = 0.36;
    /** The last lane that is still on the board's ground, and the last that is seen before its edge. */
    private static final double FARTHEST = 0.05;
    private static final double SEEN = 3.4;

    private HiveCity() {
    }

    /** How it is seen: its gate {@code open}, or shut once the village has fled into it. */
    record State(boolean open) {

        /** Whether its windows are: somebody is at home. */
        boolean lit() {
            return !this.open;
        }
    }

    static StandingPieces of(State state) {
        StandingPieces city = new StandingPieces();
        LaidPieces back = new LaidPieces();
        LaidPieces front = new LaidPieces();
        CityWindows windows = new CityWindows();
        // Its own ground: what lies over the board's would shine up between the houses.
        CityPlan.lay(back, CityStone.SIDE, -0.6, 0.5, 0, 0.45, 0.5, 0, 0.45, 0.05, 0, CORNER, 0.05, 0, CORNER, 1.6, 0, 1, 2.4, 0, 0.2, 1.6, 0);
        upperTown(back, windows);
        lowerTown(back, windows);
        CityStone.wallWest(back, 0, 0.6, CORNER, HIGH);
        HiveGate.behind(back, state.open());
        CityStone.wallEast(front, CORNER, 0, 1.6, HIGH);
        HiveGate.over(state.open() ? front : back);
        HiveGate.nearTower(front, state.open());
        CityStone.tower(front, new CityStone.Tower(0.24, 0.62, 0.44), 1.5, 0);
        CityStone.tower(front, new CityStone.Tower(0.32, 0.72, 0.56), CORNER, 0);
        windows.lay(back, front, state.lit() ? CityStone.WINDOW : CityStone.DARK);
        // Of the wall in the shade and of the corner's tower, on the open land beside them.
        city.castFlat(1.05, -0.8, 2.5, -2.03, 2.5, -1.72, 1.6, -0.95, 1.62, -0.62, 1.2, -0.36, 0.7, -0.38);
        onBoard(city.back(), back);
        onBoard(city.front(), front);
        return city;
    }

    /** Lays what of {@code pieces} is on the board, whose edge the city runs on over. */
    private static void onBoard(LaidPieces onto, LaidPieces pieces) {
        LaidPieces kept = new LaidPieces();
        kept.layWithin(new Rectangle2D.Double(-WIDE, -TALL, 2 * WIDE, 3 * TALL), pieces);
        onto.lay(kept, -WIDE / 2, -TALL);
    }

    /** Paints the gate {@code shut} of the way over the open one; {@code g} draws from the middle of the city's foot. */
    static void shut(Graphics2D g, double shut) {
        g.translate(-WIDE / 2, -TALL);
        HiveGate.shut(g, shut);
        g.translate(WIDE / 2, TALL);
    }

    /** What stands high behind the inner wall: the hall, its bell tower, the spires and the houses round them. */
    private static void upperTown(LaidPieces onto, CityWindows windows) {
        CityStone.tower(onto, new CityStone.Tower(0.17, 0.62, 0.4), 0.62, 2.1);
        houses(onto, new Lots(-0.4, INNER_CORNER - 0.1, INNER + 0.2, 2.6), windows);
        new CityHouse(0.8, 1.42, new CityHouse.Size(0.62, 0.7, 0.5, 0.42)).layGabled(onto, TILES);
        windows.cut(onto, CityPlan.west(1.42, 0.28, 0.33, 0.24, 0.44));
        windows.cut(onto, CityPlan.west(1.42, 0.65, 0.7, 0.24, 0.44));
        windows.cut(onto, CityPlan.west(1.42, 0.45, 0.53, 0.3, 0.62));
        // The bell tower at the hall's corner, the highest thing on the board.
        CityStone.tower(onto, new CityStone.Tower(0.22, 0.8, 0.52), 0.05, 1.42);
        double belfryX = CityPlan.x(0.05, 1.42);
        double belfryY = CityPlan.y(0.05, 1.42) - 0.52;
        windows.cut(onto, new Rectangle2D.Double(belfryX - 0.055, belfryY, 0.045, 0.2));
        windows.cut(onto, new Rectangle2D.Double(belfryX + 0.02, belfryY, 0.045, 0.2));
        CityStone.wallWest(onto, INNER, -0.35, INNER_CORNER, 0.3);
        CityStone.tower(onto, new CityStone.Tower(0.17, 0.42, 0.3), -0.38, INNER);
        CityStone.wallEast(onto, INNER_CORNER, INNER, 2.2, 0.3);
        CityStone.tower(onto, new CityStone.Tower(0.2, 0.5, 0.42), INNER_CORNER, INNER);
    }

    /** The roofs between the two walls. */
    private static void lowerTown(LaidPieces onto, CityWindows windows) {
        houses(onto, new Lots(INNER_CORNER + 0.1, CORNER - 0.15, 0.2, 2.2), windows);
        houses(onto, new Lots(-0.75, INNER_CORNER + 0.1, 0.2, INNER - 0.05), windows);
    }

    /** The ground that houses stand on: from where to where along the gate's wall and behind it. */
    private record Lots(double from, double to, double near, double far) {
    }

    /** A house, its ridge along the gate's wall or toward it. */
    private record Built(CityHouse house, boolean isAlong) {
    }

    /** Fills {@code lots} with houses no two of which are alike side by side, the farthest first. */
    private static void houses(LaidPieces onto, Lots lots, CityWindows windows) {
        List<Built> houses = new ArrayList<>();
        int across = (int) Math.round((lots.to() - lots.from()) / LOT);
        int deep = (int) Math.round((lots.far() - lots.near()) / LOT);
        double wide = (lots.to() - lots.from()) / across;
        double far = (lots.far() - lots.near()) / deep;
        for (int i = 1; i <= across; i++) {
            for (int k = 0; k < deep; k++) {
                double along = lots.from() + i * wide - 0.03;
                double behind = lots.near() + k * far + 0.03;
                int seed = seedOf(along, behind);
                if (CityPlan.y(along, behind) > FARTHEST && CityPlan.x(along - wide, behind) < SEEN && !isGatehouse(along, wide, behind)) {
                    CityHouse house = new CityHouse(along, behind, new CityHouse.Size(wide - 0.07, far - 0.07, 0.18 + 0.16 * Noise.of(seed, 1), 0.15 + 0.08 * Noise.of(seed, 2)));
                    // Two ridges in one line would read as one long house.
                    houses.add(new Built(house, (i + k) % 2 == 0 && Noise.of(seed, 5) < 0.7));
                }
            }
        }
        houses.sort(Comparator.comparingDouble(built -> built.house().along() - built.house().behind()));
        for (Built built : houses) {
            CityHouse house = built.house();
            int seed = seedOf(house.along(), house.behind());
            CityHouse.Roof roof = ROOFS.get((int) (Noise.of(seed, 3) * ROOFS.size()));
            if (built.isAlong()) {
                house.layAlong(onto, roof);
                windows.cut(onto, house.sideWindow());
            } else {
                house.layGabled(onto, roof);
                windows.cut(onto, house.window());
            }
        }
    }

    private static boolean isGatehouse(double along, double wide, double behind) {
        return behind < 0.45 && along - wide < 0.75;
    }

    private static int seedOf(double along, double behind) {
        return (int) Math.round(along * 37 + behind * 101);
    }
}
