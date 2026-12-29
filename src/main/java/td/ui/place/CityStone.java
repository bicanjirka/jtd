package td.ui.place;

import java.awt.Color;

/** What the city's walls and towers are built of, and the towers and battlements themselves. */
final class CityStone {

    static final Color TOP = new Color(0x3E3832);
    static final Color LIT = new Color(0x4B443C);
    static final Color FACE = new Color(0x2C2622);
    static final Color SIDE = new Color(0x1E1815);
    static final Color DARK = new Color(0x120D0A);
    static final Color WINDOW = new Color(0xBC8F4D);
    private static final Color SPIRE_LIT = new Color(0x453A33);
    private static final Color SPIRE_BODY = new Color(0x40332D);
    private static final Color SPIRE = new Color(0x2A201D);
    private static final int CORNERS = 8;
    /** How much wider than its tower a roof or a crown of merlons is. */
    private static final double EAVES = 1.2;
    /** How long a merlon is, and how far from one to the next. */
    private static final double MERLON = 0.12;
    private static final double MERLONS_APART = 0.2;
    /** How wide the walk on a wall is, and how high the ledge before it. */
    private static final double WALK = 0.14;
    private static final double LEDGE = 0.05;

    private CityStone() {
    }

    /** A tower of eight sides: half its width, how tall it is up to its roof, and how far that rises over it. */
    record Tower(double reach, double tall, double roof) {
    }

    /** Lays {@code tower} round the spot {@code along} and {@code behind} of the {@link CityPlan}. */
    static void tower(LaidPieces onto, Tower tower, double along, double behind) {
        double x = CityPlan.x(along, behind);
        double middle = CityPlan.y(along, behind);
        sides(onto, new Color[] {SIDE, SIDE, FACE, LIT}, x, middle, tower.reach(), tower.tall());
        double eaves = middle - tower.tall();
        sides(onto, new Color[] {DARK, DARK, SIDE, SIDE}, x, eaves + 0.07, tower.reach(), 0.05);
        double[][] rim = rim(x, eaves + 0.03, tower.reach() * EAVES);
        // Whole, under its planes: what stands behind it would shine through the seams between them.
        onto.cut(SPIRE_BODY, x, eaves - tower.roof(), rim[CORNERS - 1][0], rim[CORNERS - 1][1], rim[0][0], rim[0][1], rim[1][0], rim[1][1], rim[2][0], rim[2][1], rim[3][0], rim[3][1]);
        Color[] planes = {SPIRE, SPIRE, SPIRE_BODY, SPIRE_LIT};
        for (int i = 0; i < planes.length; i++) {
            double[] from = rim[Math.floorMod(i - 1, CORNERS)];
            onto.cut(planes[i], x, eaves - tower.roof(), from[0], from[1], rim[i][0], rim[i][1]);
        }
    }

    /** The four sides of a tower that are seen, from the right to the left, each {@code tall}. */
    private static void sides(LaidPieces onto, Color[] tones, double x, double y, double reach, double tall) {
        double[][] rim = rim(x, y, reach);
        for (int i = 0; i < tones.length; i++) {
            double[] from = rim[Math.floorMod(i - 1, CORNERS)];
            onto.cut(tones[i], from[0], from[1], rim[i][0], rim[i][1], rim[i][0], rim[i][1] - tall, from[0], from[1] - tall);
        }
    }

    private static double[][] rim(double x, double y, double reach) {
        double[][] rim = new double[CORNERS][];
        for (int i = 0; i < CORNERS; i++) {
            double angle = Math.PI / CORNERS + i * 2 * Math.PI / CORNERS;
            rim[i] = new double[] {x + Math.cos(angle) * reach, y + Math.sin(angle) * reach * 0.6};
        }
        return rim;
    }

    /** A battlemented wall along the gate's side, {@code behind} it, {@code high} up to its walk. */
    static void wallWest(LaidPieces onto, double behind, double from, double to, double high) {
        CityPlan.lay(onto, FACE, from, behind, high, to, behind, high, to, behind + WALK, high, from, behind + WALK, high);
        onto.lay(CityPlan.west(behind, from, to, 0, high + LEDGE), TOP);
        onto.lay(CityPlan.west(behind, from, to, 0, 0.07), FACE);
        onto.lay(CityPlan.west(behind, from, to, high - 0.07, high - 0.02), FACE);
        for (double at = from + 0.04; at + MERLON < to; at += MERLONS_APART) {
            onto.lay(CityPlan.west(behind, at, at + MERLON, high, high + LEDGE + 0.09), LIT);
        }
    }

    /** One along the side in the shade. */
    static void wallEast(LaidPieces onto, double along, double from, double to, double high) {
        CityPlan.lay(onto, SIDE, along, from, high, along, to, high, along - WALK, to, high, along - WALK, from, high);
        onto.lay(CityPlan.east(along, from, to, 0, high + LEDGE), FACE);
        onto.lay(CityPlan.east(along, from, to, 0, 0.07), SIDE);
        onto.lay(CityPlan.east(along, from, to, high - 0.07, high - 0.02), SIDE);
        for (double at = from + 0.04; at + MERLON < to; at += MERLONS_APART) {
            onto.lay(CityPlan.east(along, at, at + MERLON, high, high + LEDGE + 0.09), TOP);
        }
    }
}
