package td.ui.place;

import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.util.ArrayList;
import java.util.List;

/** The flat pieces a relief is cut into, each of one tone, painted in the order they were laid. */
final class LaidPieces {

    private final List<Piece> pieces = new ArrayList<>();

    private record Piece(Shape shape, Color tone) {
    }

    void lay(Shape shape, Color tone) {
        this.pieces.add(new Piece(shape, tone));
    }

    /** Lays what of {@code shape} lies within {@code bounds}: cut, not clipped, so that its edge stays smooth. */
    void layWithin(Shape bounds, Shape shape, Color tone) {
        Area cut = new Area(shape);
        cut.intersect(new Area(bounds));
        this.lay(cut, tone);
    }

    /** Lays what of {@code others} lies within {@code bounds}, in their order. */
    void layWithin(Shape bounds, LaidPieces others) {
        others.pieces.forEach(piece -> this.layWithin(bounds, piece.shape(), piece.tone()));
    }

    /** Lays the polygon through {@code corners}. */
    void lay(Color tone, double[]... corners) {
        this.lay(FlatShapes.polygon(corners), tone);
    }

    void paint(Graphics2D g) {
        for (Piece piece : this.pieces) {
            g.setColor(piece.tone());
            g.fill(piece.shape());
        }
    }
}
