package td.ui.being;

import td.ui.paint.HeightField;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.util.ArrayList;
import java.util.List;

/**
 * Traces the one outline round everything a being covers off a small picture of it, filled whole. A fill unites masses
 * however they meet, in a small part of the time it takes to unite their shapes; and uniting shapes
 * ({@code java.awt.geom.Area}) can lose part of a being of many masses, unless they are added one at a time.
 */
final class OutlineTracer {

    /**
     * How many samples of the picture lie along a body radius, and the fewest and the most along a board pixel: a small
     * being's thin parts are thinner, and a large one's picture grows with the square of them. The outline runs between
     * the samples, so it is finer still.
     */
    private static final double SAMPLES_PER_RADIUS = 120;
    private static final int LEAST_SAMPLES = 3;
    private static final int MOST_SAMPLES = 6;
    /** Clear samples round the being, so that its outline closes. */
    private static final int CLEAR = 2;
    /** Half a sample covered is where an edge runs through its middle. */
    private static final double EDGE = 127.5;
    /**
     * The outline keeps within this many board pixels of what is traced: a rim stroked round a being every frame costs its
     * corners, and finer than this it looks no different.
     */
    private static final double SLACK = 0.08;

    private OutlineTracer() {
    }

    /** The outline of {@code being} turned to {@code facing}, a body radius {@code radius}, round its ground centre. */
    static Shape outline(Being being, double facing, double radius, long seed) {
        List<Shape> masses = PlacedMass.fills(PlacedMass.of(being, facing, radius, seed));
        if (masses.isEmpty()) {
            return new Path2D.Float();
        }
        Rectangle2D reach = masses.getFirst().getBounds2D();
        masses.forEach(mass -> reach.add(mass.getBounds2D()));
        int samples = Math.clamp(Math.round(SAMPLES_PER_RADIUS / radius), LEAST_SAMPLES, MOST_SAMPLES);
        double left = reach.getMinX() - (double) CLEAR / samples;
        double top = reach.getMinY() - (double) CLEAR / samples;
        int across = (int) Math.ceil(reach.getWidth() * samples) + 2 * CLEAR + 1;
        int down = (int) Math.ceil(reach.getHeight() * samples) + 2 * CLEAR + 1;
        BufferedImage filled = new BufferedImage(across, down, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = filled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(samples, samples);
        g.translate(-left, -top);
        g.setColor(Color.BLACK);
        masses.forEach(g::fill);
        g.dispose();
        double middle = 0.5 / samples;
        HeightField covered = new HeightField(left + middle, top + middle, 1.0 / samples, across, down);
        Raster raster = filled.getRaster();
        int[] row = new int[across];
        for (int y = 0; y < down; y++) {
            raster.getDataElements(0, y, across, 1, row);
            for (int x = 0; x < across; x++) {
                covered.set(x, y, row[x] >>> 24);
            }
        }
        return straightened(covered.above(EDGE));
    }

    /** {@code outlines} without the corners that lie within {@link #SLACK} of a straight line past them. */
    private static Shape straightened(Path2D outlines) {
        Path2D.Float straightened = new Path2D.Float(outlines.getWindingRule());
        List<double[]> ring = new ArrayList<>();
        double[] point = new double[6];
        for (PathIterator path = outlines.getPathIterator(null); !path.isDone(); path.next()) {
            if (path.currentSegment(point) == PathIterator.SEG_CLOSE) {
                append(straightened, ring);
                ring.clear();
            } else {
                ring.add(new double[] {point[0], point[1]});
            }
        }
        return straightened;
    }

    private static void append(Path2D.Float outline, List<double[]> ring) {
        double[] from = ring.getFirst();
        outline.moveTo(from[0], from[1]);
        int start = 0;
        for (int to = 2; to < ring.size(); to++) {
            if (!straight(ring, start, to)) {
                start = to - 1;
                outline.lineTo(ring.get(start)[0], ring.get(start)[1]);
            }
        }
        outline.lineTo(ring.getLast()[0], ring.getLast()[1]);
        outline.closePath();
    }

    /** Whether every point of {@code ring} between two of it lies on the line from one to the other, as near as matters. */
    private static boolean straight(List<double[]> ring, int from, int to) {
        double[] a = ring.get(from);
        double[] b = ring.get(to);
        for (int i = from + 1; i < to; i++) {
            if (Line2D.ptSegDistSq(a[0], a[1], b[0], b[1], ring.get(i)[0], ring.get(i)[1]) > SLACK * SLACK) {
                return false;
            }
        }
        return true;
    }
}
