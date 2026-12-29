package td.ui.place;

import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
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
        if (bounds.contains(shape.getBounds2D())) {
            this.lay(shape, tone);
            return;
        }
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

    /** Lays the polygon through the corners whose x and y stand in {@code corners} in turn. */
    void cut(Color tone, double... corners) {
        this.lay(outline(corners), tone);
    }

    static Path2D.Double outline(double... corners) {
        Path2D.Double outline = new Path2D.Double();
        for (int i = 0; i < corners.length; i += 2) {
            FlatShapes.to(outline, corners[i], corners[i + 1]);
        }
        outline.closePath();
        return outline;
    }

    /** Lays {@code others} as they lie, {@code x, y} further. */
    void lay(LaidPieces others, double x, double y) {
        this.lay(others, AffineTransform.getTranslateInstance(x, y));
    }

    void lay(LaidPieces others, AffineTransform moved) {
        others.pieces.forEach(piece -> this.lay(moved.createTransformedShape(piece.shape()), piece.tone()));
    }

    /** Lays on {@code onto} all of this but what lies within {@code hole}. */
    void layInto(LaidPieces onto, Area hole) {
        for (Piece piece : this.pieces) {
            Area left = new Area(piece.shape());
            left.subtract(hole);
            onto.lay(left, piece.tone());
        }
    }

    int count() {
        return this.pieces.size();
    }

    /** Whether any piece laid after the first {@code count} lies over some of {@code shape}. */
    boolean hidesSince(int count, Shape shape) {
        return this.pieces.stream().skip(count).anyMatch(piece -> piece.shape().intersects(shape.getBounds2D()));
    }

    boolean isEmpty() {
        return this.pieces.isEmpty();
    }

    /** What all of it lies within: nothing where nothing is laid. */
    Rectangle2D bounds() {
        return this.pieces.stream().map(piece -> piece.shape().getBounds2D()).reduce(Rectangle2D::createUnion).orElseGet(Rectangle2D.Double::new);
    }

    void paint(Graphics2D g) {
        for (Piece piece : this.pieces) {
            g.setColor(piece.tone());
            g.fill(piece.shape());
        }
    }
}
