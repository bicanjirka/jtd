package td.ui.place;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;

/**
 * The city: a wall with its gate on the road and roofs that climb behind it to a hall and spires over the board's far edge.
 * Who comes out of the open gate comes from under its lintel; over the shut one the brood goes, so then all of the gate is
 * behind it. Laid from the corner of its cells, whose foot is {@link #WIDE} / 2 across and {@link #TALL} down.
 */
final class HiveCity {

    static final double WIDE = 3;
    static final double TALL = 3;
    private static final Color TOP = new Color(0x3E3832);
    private static final Color LIT = new Color(0x4B443C);
    private static final Color FACE = new Color(0x2C2622);
    private static final Color SIDE = new Color(0x1E1815);
    private static final Color DARK = new Color(0x120D0A);
    private static final Color SPIRE_LIT = new Color(0x453A33);
    private static final Color SPIRE = new Color(0x2A201D);
    /** The way through the open gate, from its dark mouth to the light at its far end. */
    private static final Color[] PASSAGE = {new Color(0x2B1B0E), new Color(0x523618), new Color(0x7B5520), new Color(0xA87A35)};
    private static final Color WOOD = new Color(0x4A3826);
    private static final Color WOOD_DARK = new Color(0x33241A);
    private static final Color IRON = new Color(0x17120F);
    private static final Color WINDOW = new Color(0xBC8F4D);
    private static final int CORNERS = 8;
    /** How far down the middle of the gate lies, where its leaves meet, and how tall each of them is. */
    private static final double GATE_MIDDLE = 1.53;
    private static final double GATE_HALF = 0.52;
    private static final LaidPieces DOORS = laidDoors();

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
        hall(back, state.lit());
        roofs(back, state.lit());
        wallWest(back, state.open());
        turret(back, 0.42, 1.06, 0.3, 0.72, 0.62);
        if (state.open()) {
            lintel(front);
        } else {
            lintel(back);
            doors(back);
        }
        wallSouth(front, state.lit());
        turret(front, 0.42, 3, 0.36, 0.66, 0.46);
        city.back().lay(back, -WIDE / 2, -TALL);
        city.front().lay(front, -WIDE / 2, -TALL);
        return city;
    }

    /** The great hall at the back and the spires beside it. */
    private static void hall(LaidPieces onto, boolean lit) {
        HiveHouses.Roofs roofs = HiveHouses.OF_THE_CITY;
        turret(onto, 2.62, 0.85, 0.26, 0.85, 0.62);
        HiveHouses.gabled(onto, roofs, new HiveHouses.Build(0.44, 0.5, 0.46, 0.55), 1.8, 1.2);
        // The bell tower before the hall's corner, the highest thing on the board.
        double x = 1.18;
        double foot = 1.2;
        onto.cut(FACE, x - 0.2, foot, x - 0.2, foot - 1.3, x + 0.04, foot - 1.3, x + 0.04, foot);
        onto.cut(SIDE, x + 0.04, foot, x + 0.04, foot - 1.3, x + 0.2, foot - 1.3, x + 0.2, foot);
        onto.cut(LIT, x - 0.2, foot, x - 0.2, foot - 1.3, x - 0.14, foot - 1.3, x - 0.14, foot);
        onto.cut(SPIRE_LIT, x - 0.25, foot - 1.27, x, foot - 2.13, x + 0.02, foot - 1.25);
        onto.cut(SPIRE, x + 0.02, foot - 1.25, x, foot - 2.13, x + 0.25, foot - 1.27);
        onto.cut(lit ? WINDOW : DARK, x - 0.09, foot - 0.9, x - 0.09, foot - 1.08, x - 0.05, foot - 1.13, x - 0.01, foot - 1.08, x - 0.01, foot - 0.9);
        onto.cut(lit ? WINDOW : DARK, 1.74, 1.02, 1.74, 0.72, 1.8, 0.64, 1.86, 0.72, 1.86, 1.02);
    }

    private static void roofs(LaidPieces onto, boolean lit) {
        HiveHouses.Roofs roofs = HiveHouses.OF_THE_CITY;
        HiveHouses.ridged(onto, roofs, new HiveHouses.Build(0.34, 0.24, 0.28, 0.5), 1.12, 1.78);
        window(onto, 0.99, 1.6, lit);
        HiveHouses.gabled(onto, roofs, new HiveHouses.Build(0.36, 0.26, 0.3, 0.5), 2.56, 1.72);
        window(onto, 2.42, 1.52, lit);
        HiveHouses.gabled(onto, roofs, new HiveHouses.Build(0.34, 0.24, 0.28, 0.5), 1.5, 2.36);
        window(onto, 1.4, 2.16, lit);
        HiveHouses.ridged(onto, roofs, new HiveHouses.Build(0.38, 0.24, 0.28, 0.5), 2.38, 2.38);
    }

    /** A window of the house laid last, so that a house before it hides it too. */
    private static void window(LaidPieces onto, double x, double y, boolean lit) {
        if (lit) {
            onto.lay(new Rectangle2D.Double(x, y, 0.11, 0.11), WINDOW);
        }
    }

    /** The wall along the road's end, its face leaning out so that it is seen, and the gate in it. */
    private static void wallWest(LaidPieces onto, boolean open) {
        onto.cut(FACE, 0.1, 0.1, 0.3, -0.16, 0.3, 2.5, 0.1, 2.72);
        onto.cut(TOP, 0.3, -0.16, 0.56, -0.16, 0.56, 2.42, 0.3, 2.42);
        onto.cut(LIT, 0.3, -0.16, 0.36, -0.16, 0.36, 2.42, 0.3, 2.42);
        gateway(onto, 0, DARK);
        if (open) {
            for (int i = 0; i < PASSAGE.length; i++) {
                gateway(onto, 0.05 + i * 0.065, PASSAGE[i]);
            }
        }
    }

    /** The way through, seen aslant, as it is {@code far} further in: narrower, and its crown lower. */
    private static void gateway(LaidPieces onto, double far, Color tone) {
        double crown = 1.02 + far * 0.9;
        onto.cut(tone, 0.06 + far, 2.02, 0.06 + far, crown + 0.26, 0.15 + far, crown + 0.08, 0.28 + far, crown, 0.6, crown, 0.6, 2.02);
    }

    /** The gatehouse over the gate, from one turret to the other: a roof whose ridge runs along the wall. */
    private static void lintel(LaidPieces onto) {
        HiveHouses.Roofs roofs = HiveHouses.OF_THE_CITY;
        onto.cut(SIDE, 0.37, 0.86, 0.46, 0.8, 0.46, 2.02, 0.37, 2.02);
        onto.cut(FACE, 0.42, 2.02, 0.42, 1.88, 0.64, 1.6, 0.86, 1.88, 0.86, 2.02);
        onto.cut(roofs.lit(), 0.36, 0.8, 0.64, 0.42, 0.64, 1.62, 0.36, 2.0);
        onto.cut(roofs.body(), 0.64, 0.42, 0.9, 0.8, 0.9, 2.0, 0.64, 1.62);
    }

    /**
     * Paints the leaves of the gate {@code shut} of the way from its jambs together, over the open one; {@code g} draws
     * from the middle of the city's foot.
     */
    static void shut(Graphics2D g, double shut) {
        Shape clip = g.getClip();
        for (int leaf = -1; leaf <= 1; leaf += 2) {
            double still = leaf * GATE_HALF * (1 - shut);
            g.setClip(clip);
            g.clip(new Rectangle2D.Double(-WIDE / 2 + 0.06, GATE_MIDDLE - TALL + (leaf < 0 ? -GATE_HALF : still), 0.44, GATE_HALF * shut));
            g.translate(-WIDE / 2, -TALL + still);
            DOORS.paint(g);
            g.translate(WIDE / 2, TALL - still);
        }
        g.setClip(clip);
    }

    private static LaidPieces laidDoors() {
        LaidPieces doors = new LaidPieces();
        doors(doors);
        return doors;
    }

    /** Both leaves of the gate, barred. */
    private static void doors(LaidPieces onto) {
        for (int i = 0; i < 4; i++) {
            double from = 1.06 + i * 0.235;
            onto.cut(i % 2 == 0 ? WOOD : WOOD_DARK, 0.08, from + 0.02, 0.4, from - 0.04, 0.4, from + 0.195, 0.08, from + 0.255);
        }
        onto.cut(IRON, 0.15, 1.05, 0.2, 1.04, 0.2, 2.02, 0.15, 2.02);
        onto.cut(IRON, 0.31, 1.01, 0.36, 1.0, 0.36, 2.0, 0.31, 2.0);
    }

    private static void wallSouth(LaidPieces onto, boolean lit) {
        onto.cut(TOP, 0.4, 2.38, WIDE, 2.38, WIDE, 2.58, 0.4, 2.58);
        onto.cut(FACE, 0.4, 2.56, WIDE, 2.56, WIDE, 2.97, 0.4, 2.97);
        onto.cut(SIDE, 0.4, 2.9, WIDE, 2.9, WIDE, 2.97, 0.4, 2.97);
        for (double at = 0.98; at < WIDE; at += 0.34) {
            double to = Math.min(at + 0.2, WIDE);
            onto.cut(LIT, at, 2.47, to, 2.47, to, 2.58, at, 2.58);
            onto.cut(FACE, at, 2.58, to, 2.58, to, 2.64, at, 2.64);
        }
    }

    /** A turret of eight sides on {@code foot} round {@code x}, {@code tall} up to its roof, which rises {@code roof} more. */
    private static void turret(LaidPieces onto, double x, double foot, double reach, double tall, double roof) {
        double[][] rim = new double[CORNERS][];
        for (int i = 0; i < CORNERS; i++) {
            double angle = Math.PI / CORNERS + i * 2 * Math.PI / CORNERS;
            rim[i] = new double[] {x + Math.cos(angle) * reach, foot - reach * 0.6 + Math.sin(angle) * reach * 0.6};
        }
        Color[] sides = {SIDE, SIDE, FACE, LIT};
        for (int i = 0; i < sides.length; i++) {
            double[] a = rim[Math.floorMod(i - 1, CORNERS)];
            double[] b = rim[i];
            onto.cut(sides[i], a[0], a[1], b[0], b[1], b[0], b[1] - tall, a[0], a[1] - tall);
        }
        double eaves = 1.2;
        double top = foot - reach * 0.6 - tall;
        for (int i = 0; i < sides.length; i++) {
            double[] a = rim[Math.floorMod(i - 1, CORNERS)];
            double[] b = rim[i];
            onto.cut(i < 2 ? SPIRE : i == 2 ? HiveHouses.OF_THE_CITY.lit() : SPIRE_LIT, x, top - roof, x + (a[0] - x) * eaves,
                    top + (a[1] - tall - top) * eaves + 0.03,
                    x + (b[0] - x) * eaves, top + (b[1] - tall - top) * eaves + 0.03);
        }
    }
}
