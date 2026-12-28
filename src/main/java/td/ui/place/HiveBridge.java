package td.ui.place;

import td.path.Vec2;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The bridge that carries one road over another: a deck from bank to bank, and an arch toward the viewer that whoever
 * passes under is seen in. Laid from the middle of the far edge of its cells, two cells down to its foot.
 */
final class HiveBridge {

    private static final double TALL = 2;
    private static final Color TOP = new Color(0x3E3832);
    private static final Color LIT = new Color(0x4B443C);
    private static final Color FACE = new Color(0x2E2823);
    private static final Color STONE = new Color(0x39322B);
    private static final Color SIDE = new Color(0x1E1815);
    /** The way over it. */
    private static final List<Vec2> DECK = IntStream.rangeClosed(0, 8).mapToObj(step -> new Vec2(-0.8 + step * HiveRoads.STEP, 0.5)).toList();
    private static final Color DECK_EDGE = new Color(0x35271A);
    private static final Color DARK = new Color(0x0E0A08);
    private static final Color FLOOR = new Color(0x2A231B);
    private static final Color WALL = new Color(0x1C1612);
    /** The road's own marks run on over the deck, which hides those on the ground under it. */
    private static final Color MARK = new Color(0xF4, 0xC3, 0x5E, 61);
    /** The road and its marks on black ground. */
    private static final Color DARK_ROAD = new Color(0x090704);
    private static final Color DARK_MARK = new Color(0xBF994A);
    private static final double MARK_APART = 0.4992;
    /** Half the way through the arch, how far its crown is down, and its foot. */
    private static final double HALF = 0.48;
    private static final double CROWN = 1.08;
    private static final double FOOT = 1.9;
    private static final double BANK = 0.68;

    private HiveBridge() {
    }

    static StandingPieces bridge() {
        StandingPieces bridge = new StandingPieces();
        bridge.castFlat(BANK, FOOT - TALL, BANK, 1.1 - TALL, 0.98, 1.3 - TALL, 0.98, FOOT + 0.04 - TALL);
        LaidPieces back = new LaidPieces();
        Shape arch = arch(0);
        back.layWithin(arch, new Rectangle2D.Double(-HALF, 0.9, 2 * HALF, 1.1), DARK);
        back.layWithin(arch, LaidPieces.outline(-HALF, 1.0, -HALF + 0.14, 1.1, -HALF + 0.14, 1.52, -HALF, FOOT), WALL);
        back.layWithin(arch, LaidPieces.outline(-HALF, FOOT, -HALF + 0.14, 1.5, HALF - 0.1, 1.5, HALF, FOOT), FLOOR);
        LaidPieces front = new LaidPieces();
        face(front);
        deck(front);
        bridge.back().lay(back, 0, -TALL);
        bridge.front().lay(front, 0, -TALL);
        LaidPieces dark = new LaidPieces();
        // All of the deck that is seen between the parapets and their posts.
        dark.cut(DARK_ROAD, -0.82, 0.18, -0.66, 0.18, -0.66, 0.1, 0.66, 0.1, 0.66, 0.18, 0.82, 0.18, 0.82, 0.81, 0.66, 0.81, 0.66, 0.86, -0.66, 0.86, -0.66, 0.81,
                -0.82, 0.81);
        marks(dark, DARK_MARK);
        bridge.dark().lay(dark, 0, -TALL);
        return bridge;
    }

    /** The way through under it, {@code wider} than it is by so much. */
    private static Shape arch(double wider) {
        double half = HALF + wider;
        Area arch = new Area(new Ellipse2D.Double(-half, CROWN - wider, 2 * half, 2 * half));
        arch.add(new Area(new Rectangle2D.Double(-half, CROWN - wider + half, 2 * half, TALL)));
        arch.intersect(new Area(new Rectangle2D.Double(-half, 0, 2 * half, FOOT)));
        return arch;
    }

    private static void face(LaidPieces front) {
        Area face = new Area(new Rectangle2D.Double(-BANK, 0.94, 2 * BANK, FOOT - 0.94));
        face.subtract(new Area(arch(0)));
        front.lay(face, FACE);
        Area ring = new Area(arch(0.09));
        ring.subtract(new Area(arch(0)));
        front.lay(ring, STONE);
        front.lay(new Rectangle2D.Double(-BANK, 0.94, 0.08, FOOT - 0.94), LIT);
        front.lay(new Rectangle2D.Double(BANK - 0.1, 0.94, 0.1, FOOT - 0.94), SIDE);
    }

    private static void marks(LaidPieces onto, Color tone) {
        for (int i = -1; i <= 1; i++) {
            onto.lay(new RoundRectangle2D.Double(0.008 + i * MARK_APART - 0.1, 0.48, 0.2, 0.045, 0.045, 0.045), tone);
        }
    }

    /** The deck and its two parapets, the near one over the face. */
    private static void deck(LaidPieces front) {
        front.cut(DECK_EDGE, -0.8, 0.04, 0.8, 0.04, 0.8, 0.92, -0.8, 0.92);
        front.cut(Pavement.BUILT.mortar(), -0.8, 0.12, 0.8, 0.12, 0.8, 0.88, -0.8, 0.88);
        Pavement.BUILT.lay(front, new Ribbon(DECK), 0, 1.6, _ -> 1);
        marks(front, MARK);
        for (double y : List.of(-0.06, 0.86)) {
            front.cut(TOP, -0.78, y, 0.78, y, 0.78, y + 0.1, -0.78, y + 0.1);
            front.cut(SIDE, -0.78, y + 0.1, 0.78, y + 0.1, 0.78, y + 0.16, -0.78, y + 0.16);
            for (int side = -1; side <= 1; side += 2) {
                double x = side * 0.76;
                front.cut(LIT, x - 0.1, y - 0.05, x + 0.1, y - 0.05, x + 0.1, y + 0.08, x - 0.1, y + 0.08);
                front.cut(side < 0 ? FACE : SIDE, x - 0.1, y + 0.08, x + 0.1, y + 0.08, x + 0.1, y + 0.24, x - 0.1, y + 0.24);
            }
        }
    }
}
