package td.ui.place;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/**
 * One thing that stands, cut into flat pieces, in cells from the middle of its foot: the shadow it casts on the ground, the
 * dark back of one that covers a road, its front, and what of that is ground, which darkens as the board does. The light comes from the top left, so a thing is light on its left.
 */
final class StandingPieces {

    /** The shadow anything casts on the ground, whatever tone that has. */
    static final Color CAST = new Color(8, 5, 8, 105);

    private final LaidPieces cast = new LaidPieces();
    private final LaidPieces back = new LaidPieces();
    private final LaidPieces front = new LaidPieces();
    private final LaidPieces dark = new LaidPieces();

    /** What goes over the front as far as the board is dark. */
    LaidPieces dark() {
        return this.dark;
    }

    LaidPieces cast() {
        return this.cast;
    }

    LaidPieces back() {
        return this.back;
    }

    LaidPieces front() {
        return this.front;
    }

    /** Casts a shadow round {@code x, y} that reaches {@code wide} and {@code tall}. */
    void castRound(double x, double y, double wide, double tall) {
        this.cast.lay(new Ellipse2D.Double(x - wide, y - tall, 2 * wide, 2 * tall), CAST);
    }

    /** Casts the shadow through {@code corners}, as {@link LaidPieces#cut} takes them. */
    void castFlat(double... corners) {
        this.cast.cut(CAST, corners);
    }

    /** Lays a beam {@code wide} thick on {@code onto}. */
    static void beam(LaidPieces onto, Color tone, double wide, double fromX, double fromY, double toX, double toY) {
        onto.lay(new BasicStroke((float) wide, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND)
                .createStrokedShape(new Line2D.Double(fromX, fromY, toX, toY)), tone);
    }
}
