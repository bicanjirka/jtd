package td.ui.place;

import java.awt.Color;
import java.awt.Shape;

/**
 * The city's own ground plan: all of it stands aslant to the board, on the line of its gate. A spot is told by how far it lies
 * along the wall with the gate, from the middle of that to the near corner, how far behind that wall, and how high.
 */
final class CityPlan {

    /** The middle of the gate, from the corner of the city's cells: the middle of the road's end. */
    private static final double GATE_Y = 1.5;
    /** How far down the board, or up it, a cell to the side leads. */
    private static final double SLANT = 0.85;

    private CityPlan() {
    }

    static double x(double along, double behind) {
        return along + behind;
    }

    static double y(double along, double behind) {
        return GATE_Y + SLANT * (along - behind);
    }

    /** What lies through {@code spots}, each along, behind and high. */
    static Shape shape(double... spots) {
        double[] corners = new double[spots.length / 3 * 2];
        for (int i = 0; i < spots.length / 3; i++) {
            corners[2 * i] = x(spots[3 * i], spots[3 * i + 1]);
            corners[2 * i + 1] = y(spots[3 * i], spots[3 * i + 1]) - spots[3 * i + 2];
        }
        return LaidPieces.outline(corners);
    }

    static void lay(LaidPieces onto, Color tone, double... spots) {
        onto.lay(shape(spots), tone);
    }

    /** A piece of a wall toward the gate's side, {@code behind} the gate's wall: from one end to the other and from one height to another. */
    static Shape west(double behind, double from, double to, double low, double high) {
        return shape(from, behind, low, from, behind, high, to, behind, high, to, behind, low);
    }

    /** The same of a wall toward the other side that is seen, which lies in the shade. */
    static Shape east(double along, double from, double to, double low, double high) {
        return shape(along, from, low, along, from, high, along, to, high, along, to, low);
    }
}
