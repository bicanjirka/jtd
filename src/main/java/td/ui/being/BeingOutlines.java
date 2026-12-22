package td.ui.being;

import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * The outlines of a being's masses on the screen, in board pixels round its ground centre: a ball's lumpy round, a
 * limb's rounded hull, a plate's or a wing's oval. Each is a smoothed ring of points, wound one way but for the few
 * {@link #runsOneWay} names.
 */
final class BeingOutlines {

    /** How many points go round a mass's outline before it is smoothed. */
    static final int ROUND = 28;
    /** The same for each stretch of a bend: their many corners make it round together. */
    private static final int BEND_ROUND = 18;
    static final double TAU = 2 * Math.PI;
    private static final double SOFT_WOBBLE = 0.025;
    private static final double STONE_WOBBLE = 0.075;

    private BeingOutlines() {
    }

    /** A mass's outline on the screen; none for a halo, which is light, or a mark or a band, which lie on a mass. */
    static Shape outline(BeingPart part, Being.Style style, double radius, double facing, long seed) {
        return switch (part) {
            case BeingPart.Ball ball -> ballOutline(ball, style, radius, facing, seed);
            case BeingPart.Limb limb -> limbOutline(limb, radius);
            case BeingPart.Plate plate -> ovalOutline(plate.middle(), plate.across(), plate.up(), plate.squareness(), radius);
            case BeingPart.Veil veil -> ovalOutline(veil.middle(), veil.across(), veil.up(), 1, radius);
            case BeingPart.Facet facet -> facetOutline(facet, radius);
            case BeingPart.Bend bend -> bendOutline(bend.limbs(), radius);
            case BeingPart.Halo _, BeingPart.Mark _, BeingPart.Band _ -> null;
        };
    }

    /** Whether {@code outline}, the one of {@code part}, runs the way round most do, all along it. */
    static boolean runsOneWay(BeingPart part, Shape outline) {
        return switch (part) {
            // Cut out of its ball, what a bite leaves runs the other way.
            case BeingPart.Ball ball -> ball.bite().isEmpty();
            // Seen nearly edge-on, a facet may cross itself.
            case BeingPart.Facet _ -> !turnsBothWays(outline);
            case BeingPart.Limb _, BeingPart.Plate _, BeingPart.Veil _, BeingPart.Halo _, BeingPart.Mark _,
                 BeingPart.Band _, BeingPart.Bend _ -> true;
        };
    }

    private static boolean turnsBothWays(Shape polygon) {
        List<double[]> corners = new ArrayList<>();
        for (PathIterator path = polygon.getPathIterator(null); !path.isDone(); path.next()) {
            double[] corner = new double[6];
            if (path.currentSegment(corner) != PathIterator.SEG_CLOSE) {
                corners.add(corner);
            }
        }
        boolean left = false;
        boolean right = false;
        for (int i = 0; i < corners.size(); i++) {
            double turn = turn(corners.get(i), corners.get((i + 1) % corners.size()), corners.get((i + 2) % corners.size()));
            left |= turn < 0;
            right |= turn > 0;
        }
        return left && right;
    }

    private static Shape ballOutline(BeingPart.Ball ball, Being.Style style, double radius, double facing, long seed) {
        double cx = ball.at().x() * radius;
        double cy = ball.at().screenY() * radius;
        double r = ball.radius() * radius;
        boolean stone = ball.material() == BeingPart.Material.STONE;
        double wobble = switch (ball.material()) {
            case SOFT -> style == Being.Style.SMOOTH ? 0 : SOFT_WOBBLE;
            case STONE -> STONE_WOBBLE;
            case LAMP, SHEER -> 0;
        };
        // A stone's lumps turn with it; a soft mass's wobble stays put, as paint on a picture would.
        double turn = stone ? facing : 0;
        double p1 = BeingPainter.unit(seed, 0) * TAU;
        double p2 = BeingPainter.unit(seed, 1) * TAU;
        double p3 = BeingPainter.unit(seed, 2) * TAU;
        List<double[]> points = new ArrayList<>(ROUND);
        for (int i = 0; i < ROUND; i++) {
            double a = TAU * i / ROUND;
            double lumpy = Math.sin(2 * (a - turn) + p1) + 0.7 * Math.sin(3 * (a - turn) + p2)
                    + (stone ? 0.8 * Math.sin(5 * (a - turn) + p3) : 0);
            double rr = r * (1 + wobble * lumpy);
            points.add(new double[] {cx + rr * Math.cos(a), cy + rr * Math.sin(a)});
        }
        Shape whole = smooth(points);
        return ball.bite().<Shape>map(bite -> {
            double bx = bite.at().x() * radius;
            double by = bite.at().screenY() * radius;
            double br = bite.radius() * radius;
            Area left = new Area(whole);
            left.subtract(new Area(new Ellipse2D.Double(bx - br, by - br, br * 2, br * 2)));
            return left;
        }).orElse(whole);
    }

    private static Shape limbOutline(BeingPart.Limb limb, double radius) {
        return smooth(limbHull(limb, radius, ROUND));
    }

    private static List<double[]> limbHull(BeingPart.Limb limb, double radius, int round) {
        double ax = limb.from().x() * radius;
        double ay = limb.from().screenY() * radius;
        double bx = limb.to().x() * radius;
        double by = limb.to().screenY() * radius;
        double ar = limb.fromRadius() * radius;
        double br = limb.toRadius() * radius;
        List<double[]> points = new ArrayList<>(round * 2);
        for (int i = 0; i < round; i++) {
            double a = TAU * i / round;
            points.add(new double[] {ax + ar * Math.cos(a), ay + ar * Math.sin(a)});
            points.add(new double[] {bx + br * Math.cos(a), by + br * Math.sin(a)});
        }
        return hull(points);
    }

    /** All round what the {@code stretches} of a bend cover together. */
    static Shape bendOutline(List<BeingPart.Limb> stretches, double radius) {
        Path2D.Double whole = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (BeingPart.Limb stretch : stretches) {
            List<double[]> hull = limbHull(stretch, radius, BEND_ROUND);
            whole.moveTo(hull.getFirst()[0], hull.getFirst()[1]);
            hull.stream().skip(1).forEach(corner -> whole.lineTo(corner[0], corner[1]));
            whole.closePath();
        }
        return whole;
    }

    private static Shape ovalOutline(BeingPoint middle, BeingPoint across, BeingPoint up, double squareness, double radius) {
        List<double[]> points = new ArrayList<>(ROUND);
        for (int i = 0; i < ROUND; i++) {
            double a = TAU * i / ROUND;
            double c = Math.signum(Math.cos(a)) * Math.pow(Math.abs(Math.cos(a)), squareness);
            double s = Math.signum(Math.sin(a)) * Math.pow(Math.abs(Math.sin(a)), squareness);
            double px = middle.x() + across.x() * c + up.x() * s;
            double py = middle.y() + across.y() * c + up.y() * s;
            double pz = middle.z() + across.z() * c + up.z() * s;
            points.add(new double[] {px * radius, (py - BeingPainter.LIFT * pz) * radius});
        }
        return smooth(points);
    }

    /** The side of {@code band} turned to the eye, whole where it shows all round, null where none does. */
    static Shape bandShown(BeingPart.Band band, double radius) {
        BeingPoint from = band.from().at();
        BeingPoint to = band.to().at();
        BeingPoint along = new BeingPoint(to.x() - from.x(), to.y() - from.y(), to.z() - from.z());
        double length = along.length();
        double plan = Math.hypot(along.x(), along.y());
        BeingPoint side = plan < length * 1e-6 ? new BeingPoint(1, 0, 0) : new BeingPoint(-along.y() / plan, along.x() / plan, 0);
        BeingPoint up = new BeingPoint((along.y() * side.z() - along.z() * side.y()) / length,
                (along.z() * side.x() - along.x() * side.z()) / length, (along.x() * side.y() - along.y() * side.x()) / length);
        double bySide = towardTheEye(side);
        double byUp = towardTheEye(up);
        double turned = (band.to().radius() - band.from().radius()) * towardTheEye(along) / length / (length * Math.hypot(bySide, byUp));
        if (turned >= 1) {
            return null;
        }
        double half = turned <= -1 ? Math.PI : Math.acos(turned);
        double middle = Math.atan2(byUp, bySide);
        Path2D.Double shown = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        for (int i = 0; i <= ROUND; i++) {
            onRing(shown, i == 0, from, band.from().radius(), side, up, middle - half + 2 * half * i / ROUND, radius);
        }
        if (half == Math.PI) {
            shown.closePath();
        }
        for (int i = ROUND; i >= 0; i--) {
            onRing(shown, i == ROUND && half == Math.PI, to, band.to().radius(), side, up, middle - half + 2 * half * i / ROUND,
                    radius);
        }
        shown.closePath();
        return shown;
    }

    private static double towardTheEye(BeingPoint way) {
        return way.y() * BeingPainter.LIFT + way.z();
    }

    private static void onRing(Path2D.Double path, boolean first, BeingPoint middle, double ring, BeingPoint side, BeingPoint up,
            double angle, double radius) {
        double c = ring * Math.cos(angle);
        double s = ring * Math.sin(angle);
        double x = (middle.x() + side.x() * c + up.x() * s) * radius;
        // A mass is painted as round as it is, not as tall as its height would make it: so is what goes round it.
        double y = (middle.screenY() + (side.screenY() * c + up.screenY() * s) / BeingPainter.VIEW_LENGTH) * radius;
        if (first) {
            path.moveTo(x, y);
        } else {
            path.lineTo(x, y);
        }
    }

    private static Shape facetOutline(BeingPart.Facet facet, double radius) {
        List<double[]> points = new ArrayList<>(facet.corners().size());
        for (BeingPoint corner : facet.corners()) {
            points.add(new double[] {corner.x() * radius, corner.screenY() * radius});
        }
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (double[] point : clockwise(points)) {
            if (path.getCurrentPoint() == null) {
                path.moveTo(point[0], point[1]);
            } else {
                path.lineTo(point[0], point[1]);
            }
        }
        path.closePath();
        return path;
    }

    /** A closed curve through the middles of a ring of points, rounding every corner, always wound the same way. */
    static Shape smooth(List<double[]> ring) {
        List<double[]> points = clockwise(ring);
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        int n = points.size();
        double[] last = points.get(n - 1);
        double[] first = points.get(0);
        path.moveTo((last[0] + first[0]) / 2, (last[1] + first[1]) / 2);
        for (int i = 0; i < n; i++) {
            double[] p = points.get(i);
            double[] next = points.get((i + 1) % n);
            path.quadTo(p[0], p[1], (p[0] + next[0]) / 2, (p[1] + next[1]) / 2);
        }
        path.closePath();
        return path;
    }

    /** The ring as it is or reversed, so that every outline winds one way and a union of them fills without holes. */
    private static List<double[]> clockwise(List<double[]> ring) {
        double area = 0;
        for (int i = 0; i < ring.size(); i++) {
            double[] p = ring.get(i);
            double[] q = ring.get((i + 1) % ring.size());
            area += p[0] * q[1] - q[0] * p[1];
        }
        if (area >= 0) {
            return ring;
        }
        List<double[]> reversed = new ArrayList<>(ring);
        Collections.reverse(reversed);
        return reversed;
    }

    private static List<double[]> hull(List<double[]> points) {
        List<double[]> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.<double[]>comparingDouble(p -> p[0]).thenComparingDouble(p -> p[1]));
        List<double[]> out = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = out.size();
            for (double[] p : sorted) {
                while (out.size() >= start + 2 && turn(out.get(out.size() - 2), out.get(out.size() - 1), p) <= 0) {
                    out.removeLast();
                }
                out.add(p);
            }
            out.removeLast();
            Collections.reverse(sorted);
        }
        return out;
    }

    private static double turn(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }
}
