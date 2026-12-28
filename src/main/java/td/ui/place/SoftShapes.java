package td.ui.place;

import td.path.Vec2;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** The uneven, soft-edged shapes earth, moss and water lie in. */
final class SoftShapes {

    private SoftShapes() {
    }

    /** A mass round {@code x, y} that reaches {@code wide} and {@code tall} to its sides, its edge uneven by the share {@code rough}. */
    static Path2D.Double mass(double x, double y, double wide, double tall, double rough, int seed) {
        double[][] rim = new double[9][];
        for (int i = 0; i < rim.length; i++) {
            double angle = 2 * Math.PI * (i + 0.4 * (Noise.of(seed, i + 40) - 0.5)) / rim.length;
            double out = 1 - rough + 2 * rough * Noise.of(seed, i);
            rim[i] = new double[] {x + Math.cos(angle) * wide * out, y + Math.sin(angle) * tall * out};
        }
        return FlatShapes.smooth(rim);
    }

    /** Three blades of grass from {@code x, foot} up, the middle one {@code tall}. */
    static List<Shape> tuft(double x, double foot, double tall) {
        List<Shape> blades = new ArrayList<>();
        for (int side = -1; side <= 1; side++) {
            blades.add(FlatShapes.sliver(x + side * 0.05, foot, x + side * 0.22 * tall / 0.3, foot - tall * (1 - 0.25 * Math.abs(side)), 0.06));
        }
        return blades;
    }

    /** The ground within {@code wide} / 2 of any of {@code lines}, as one shape. */
    static Shape strip(List<List<Vec2>> lines, double wide) {
        Path2D.Double all = new Path2D.Double();
        for (List<Vec2> line : lines) {
            all.moveTo(line.getFirst().x(), line.getFirst().y());
            line.forEach(at -> all.lineTo(at.x(), at.y()));
        }
        return new BasicStroke((float) wide, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(all);
    }
}
