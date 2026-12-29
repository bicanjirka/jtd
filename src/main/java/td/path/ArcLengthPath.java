package td.path;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * A {@link Path} with the cumulative distance to each point, so any distance along it resolves to
 * an exact position and facing, whatever the segment shapes. Shared by enemy movement and path
 * markers. One {@link #stitched} of several {@link Stretch}es is in as many pieces, joined by steps of no length.
 */
public final class ArcLengthPath {

    /** How far apart, in radians, two facings may be and still be one. */
    private static final double STRAIGHT = 1e-6;
    /** How near, in cells, two paths come and still meet. */
    private static final double MEETS = 1e-9;

    private final double[] xs;
    private final double[] ys;
    private final double[] cumulative;
    private final double totalLength;
    /** How far along the path each of its pieces ends. */
    private final double[] pieceEnds;

    private ArcLengthPath(double[] xs, double[] ys, double[] cumulative, double[] pieceEnds) {
        this.xs = xs;
        this.ys = ys;
        this.cumulative = cumulative;
        this.totalLength = cumulative[cumulative.length - 1];
        this.pieceEnds = pieceEnds;
    }

    /** Empty for fewer than two points or zero length. */
    public static Optional<ArcLengthPath> of(Path path) {
        List<Vec2> points = path.points();
        int n = points.size();
        if (n < 2) {
            return Optional.empty();
        }
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            Vec2 p = points.get(i);
            xs[i] = p.x();
            ys[i] = p.y();
        }
        double[] cumulative = new double[n];
        for (int i = 1; i < n; i++) {
            cumulative[i] = cumulative[i - 1] + Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
        }
        double totalLength = cumulative[n - 1];
        if (totalLength <= 0.0) {
            return Optional.empty();
        }
        return Optional.of(new ArcLengthPath(xs, ys, cumulative, new double[] {totalLength}));
    }

    /** The stretches one after another, each a piece; the step from one to the next, however far apart, has no length. */
    public static ArcLengthPath stitched(List<Stretch> stretches) {
        if (stretches.isEmpty()) {
            throw new IllegalArgumentException("A path is stitched of at least one stretch");
        }
        List<Vec2> points = new ArrayList<>();
        List<Double> distances = new ArrayList<>();
        double[] pieceEnds = new double[stretches.size()];
        double along = 0.0;
        for (int piece = 0; piece < pieceEnds.length; piece++) {
            List<Vec2> own = stretches.get(piece).points();
            for (int i = 0; i < own.size(); i++) {
                if (i > 0) {
                    along += Math.hypot(own.get(i).x() - own.get(i - 1).x(), own.get(i).y() - own.get(i - 1).y());
                }
                points.add(own.get(i));
                distances.add(along);
            }
            pieceEnds[piece] = along;
        }
        return new ArcLengthPath(points.stream().mapToDouble(Vec2::x).toArray(), points.stream().mapToDouble(Vec2::y).toArray(),
                distances.stream().mapToDouble(Double::doubleValue).toArray(), pieceEnds);
    }

    /** Part of a {@code lane}, from one distance along it to one further on. */
    public record Stretch(ArcLengthPath lane, double from, double to) {

        public Stretch {
            if (from < 0 || to <= from || to > lane.totalLength) {
                throw new IllegalArgumentException("No stretch of a lane " + lane.totalLength + " long: " + from + " to " + to);
            }
        }

        public static Stretch whole(ArcLengthPath lane) {
            return new Stretch(lane, 0, lane.totalLength);
        }

        /** Its corners, its two ends among them. */
        public List<Vec2> points() {
            List<Vec2> points = new ArrayList<>();
            points.add(this.lane.poseAt(this.from).position());
            for (int i = 0; i < this.lane.cumulative.length; i++) {
                if (this.lane.cumulative[i] > this.from && this.lane.cumulative[i] < this.to) {
                    points.add(new Vec2(this.lane.xs[i], this.lane.ys[i]));
                }
            }
            points.add(this.lane.poseAt(this.to).position());
            return points;
        }
    }

    /** The part of it that {@code span} lies on, by whole segments: from the corner before it to the corner after it, in one piece. */
    public ArcLengthPath around(Span span) {
        int first = this.segmentAt(span.from());
        int end = this.segmentAt(span.to()) + 2;
        double[] distances = Arrays.copyOfRange(this.cumulative, first, end);
        for (int i = 0; i < distances.length; i++) {
            distances[i] -= this.cumulative[first];
        }
        return new ArcLengthPath(Arrays.copyOfRange(this.xs, first, end), Arrays.copyOfRange(this.ys, first, end), distances,
                new double[] {distances[distances.length - 1]});
    }

    /** How many pieces it is in: one, unless it was {@link #stitched} of more. */
    public int pieces() {
        return this.pieceEnds.length;
    }

    /** Which piece {@code distance} is on, the first being 0: where one ends, the next. */
    public int pieceAt(double distance) {
        int piece = 0;
        while (piece < this.pieceEnds.length - 1 && distance >= this.pieceEnds[piece]) {
            piece++;
        }
        return piece;
    }

    /** How far along piece {@code piece} begins. */
    public double pieceStart(int piece) {
        return piece == 0 ? 0.0 : this.pieceEnds[piece - 1];
    }

    /** How far along piece {@code piece} ends, which is where the next begins. */
    public double pieceEnd(int piece) {
        return this.pieceEnds[piece];
    }

    /** {@code distance}, or the nearest to it that is still on piece {@code piece}. */
    public double heldOnPiece(int piece, double distance) {
        boolean last = piece == this.pieceEnds.length - 1;
        return Math.clamp(distance, this.pieceStart(piece), last ? this.totalLength : Math.nextDown(this.pieceEnds[piece]));
    }

    private static double lerp(double from, double to, double t) {
        return from + (to - from) * t;
    }

    public double totalLength() {
        return this.totalLength;
    }

    /**
     * Whether the stretch of path between distances {@code from} and {@code to} comes within
     * {@code radius} of the point. Allocation-free: it runs once per tower for every finished walk.
     */
    public boolean passesWithin(double pointX, double pointY, double radius, double from, double to) {
        double start = Math.max(0.0, Math.min(from, to));
        double end = Math.min(this.totalLength, Math.max(from, to));
        double radius2 = radius * radius;
        for (int i = 0; i < this.cumulative.length - 1; i++) {
            double segmentStart = this.cumulative[i];
            double segmentEnd = this.cumulative[i + 1];
            if (segmentEnd < start || segmentStart > end || segmentEnd == segmentStart) {
                continue;
            }
            double length = segmentEnd - segmentStart;
            double t0 = (Math.max(start, segmentStart) - segmentStart) / length;
            double t1 = (Math.min(end, segmentEnd) - segmentStart) / length;
            double ax = lerp(this.xs[i], this.xs[i + 1], t0);
            double ay = lerp(this.ys[i], this.ys[i + 1], t0);
            double bx = lerp(this.xs[i], this.xs[i + 1], t1);
            double by = lerp(this.ys[i], this.ys[i + 1], t1);
            if (distanceToSegment2(pointX, pointY, ax, ay, bx, by) <= radius2) {
                return true;
            }
        }
        return false;
    }

    /**
     * Where it runs within {@code radius} of the point: each stretch it enters the circle and leaves it, by distance along
     * it, the nearest first. Stretches that meet are one; the step between two pieces is no part of either.
     */
    public List<Span> spansWithin(double pointX, double pointY, double radius) {
        List<Span> spans = new ArrayList<>();
        double radius2 = radius * radius;
        for (int i = 0; i < this.cumulative.length - 1; i++) {
            double length = this.cumulative[i + 1] - this.cumulative[i];
            if (length == 0.0) {
                continue;
            }
            double dx = (this.xs[i + 1] - this.xs[i]) / length;
            double dy = (this.ys[i + 1] - this.ys[i]) / length;
            double fx = this.xs[i] - pointX;
            double fy = this.ys[i] - pointY;
            // Where along the segment, from its start, its line is radius from the point: s² + 2bs + c = 0.
            double b = fx * dx + fy * dy;
            double c = fx * fx + fy * fy - radius2;
            double discriminant = b * b - c;
            if (discriminant < 0.0) {
                continue;
            }
            double root = Math.sqrt(discriminant);
            double in = Math.max(0.0, -b - root);
            double out = Math.min(length, -b + root);
            if (in >= out) {
                continue;
            }
            Span span = new Span(this.cumulative[i] + in, this.cumulative[i] + out);
            if (!spans.isEmpty() && span.from() - spans.getLast().to() <= MEETS) {
                spans.set(spans.size() - 1, new Span(spans.getLast().from(), span.to()));
            } else {
                spans.add(span);
            }
        }
        return spans;
    }

    /** A stretch of it by distance along it, {@code from} before {@code to}. */
    public record Span(double from, double to) {
    }

    private static double distanceToSegment2(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double length2 = dx * dx + dy * dy;
        double t = length2 == 0.0 ? 0.0 : Math.clamp(((px - ax) * dx + (py - ay) * dy) / length2, 0.0, 1.0);
        double cx = ax + t * dx - px;
        double cy = ay + t * dy - py;
        return cx * cx + cy * cy;
    }

    /**
     * The point on the path closest to ({@code pointX}, {@code pointY}): how far along the path it is,
     * and how far from the point.
     */
    public Nearest nearest(double pointX, double pointY) {
        double bestAlong = 0.0;
        double bestDistance2 = Double.MAX_VALUE;
        for (int i = 0; i < this.cumulative.length - 1; i++) {
            if (this.cumulative[i + 1] == this.cumulative[i]) {
                continue;
            }
            double ax = this.xs[i];
            double ay = this.ys[i];
            double dx = this.xs[i + 1] - ax;
            double dy = this.ys[i + 1] - ay;
            double length2 = dx * dx + dy * dy;
            double t = Math.clamp(((pointX - ax) * dx + (pointY - ay) * dy) / length2, 0.0, 1.0);
            double cx = ax + t * dx - pointX;
            double cy = ay + t * dy - pointY;
            double distance2 = cx * cx + cy * cy;
            if (distance2 < bestDistance2) {
                bestDistance2 = distance2;
                bestAlong = this.cumulative[i] + t * (this.cumulative[i + 1] - this.cumulative[i]);
            }
        }
        return new Nearest(bestAlong, Math.sqrt(bestDistance2));
    }

    /**
     * How far along the path its lowest point straight below ({@code pointX}, {@code pointY}) is, the first of equals;
     * empty if nothing of it lies further down there.
     */
    public OptionalDouble lowestBelow(double pointX, double pointY) {
        double lowest = pointY + MEETS;
        OptionalDouble along = OptionalDouble.empty();
        for (int i = 0; i < this.cumulative.length - 1; i++) {
            double dx = this.xs[i + 1] - this.xs[i];
            double dy = this.ys[i + 1] - this.ys[i];
            boolean upright = Math.abs(dx) < MEETS;
            if (this.cumulative[i + 1] == this.cumulative[i]
                    || (upright ? Math.abs(pointX - this.xs[i]) >= MEETS
                    : (pointX - this.xs[i]) * (pointX - this.xs[i + 1]) > 0)) {
                continue;
            }
            double t = upright ? (dy > 0 ? 1 : 0) : (pointX - this.xs[i]) / dx;
            double y = this.ys[i] + t * dy;
            if (y > lowest) {
                lowest = y;
                along = OptionalDouble.of(lerp(this.cumulative[i], this.cumulative[i + 1], t));
            }
        }
        return along;
    }

    /** How far the path runs straight to {@code distance}, without a turn. */
    public double straightTo(double distance) {
        int segment = this.segmentAt(Math.nextDown(distance));
        double start = this.cumulative[segment];
        while (segment > 0 && Math.abs(Bearing.normalized(this.facingOf(segment - 1) - this.facingOf(segment))) < STRAIGHT) {
            segment--;
            start = this.cumulative[segment];
        }
        return distance - start;
    }

    private double facingOf(int segment) {
        return Math.atan2(this.ys[segment + 1] - this.ys[segment], this.xs[segment + 1] - this.xs[segment]);
    }

    /**
     * How far along it each place is where {@code other} crosses or touches it, the nearest first. Where the two meet
     * and do not part, at a corner of one that only touches the other or along a stretch they share, they meet once,
     * where they first do. The step between two pieces is no part of either.
     */
    public List<Double> crossings(ArcLengthPath other) {
        List<Double> meetings = new ArrayList<>();
        for (int i = 0; i < this.cumulative.length - 1; i++) {
            for (int j = 0; j < other.cumulative.length - 1; j++) {
                OptionalDouble meeting = this.cumulative[i + 1] > this.cumulative[i] && other.cumulative[j + 1] > other.cumulative[j]
                        ? this.meeting(i, other, j) : OptionalDouble.empty();
                if (meeting.isPresent()) {
                    meetings.add(lerp(this.cumulative[i], this.cumulative[i + 1], meeting.getAsDouble()));
                }
            }
        }
        meetings.sort(null);
        List<Double> crossings = new ArrayList<>();
        double before = Double.NaN;
        for (double along : meetings) {
            if (Double.isNaN(before) || !this.staysOn(other, before, along)) {
                crossings.add(along);
            }
            before = along;
        }
        return List.copyOf(crossings);
    }

    /** Whether it runs on {@code other} all the way from {@code from} to {@code to}, two places they meet. */
    private boolean staysOn(ArcLengthPath other, double from, double to) {
        Vec2 between = this.poseAt((from + to) / 2).position();
        return to - from < MEETS || other.nearest(between.x(), between.y()).distance() < MEETS;
    }

    /** How far along its segment {@code i}, 0 to 1, it first meets segment {@code j} of {@code other}, if they meet. */
    private OptionalDouble meeting(int i, ArcLengthPath other, int j) {
        double ax = this.xs[i];
        double ay = this.ys[i];
        double dx = this.xs[i + 1] - ax;
        double dy = this.ys[i + 1] - ay;
        double ox = other.xs[j] - ax;
        double oy = other.ys[j] - ay;
        double ex = other.xs[j + 1] - other.xs[j];
        double ey = other.ys[j + 1] - other.ys[j];
        double across = dx * ey - dy * ex;
        double off = ox * dy - oy * dx;
        if (Math.abs(across) < MEETS * Math.hypot(dx, dy) * Math.hypot(ex, ey)) {
            return Math.abs(off) < MEETS * Math.hypot(dx, dy) ? this.overlap(dx, dy, ox, oy, ex, ey) : OptionalDouble.empty();
        }
        double t = (ox * ey - oy * ex) / across;
        double u = off / across;
        boolean on = t > -MEETS && t < 1 + MEETS && u > -MEETS && u < 1 + MEETS;
        return on ? OptionalDouble.of(Math.clamp(t, 0.0, 1.0)) : OptionalDouble.empty();
    }

    /** Where a segment from the origin along ({@code dx}, {@code dy}) first shares a point with one in line with it. */
    private static OptionalDouble overlap(double dx, double dy, double ox, double oy, double ex, double ey) {
        double length2 = dx * dx + dy * dy;
        double start = (ox * dx + oy * dy) / length2;
        double end = ((ox + ex) * dx + (oy + ey) * dy) / length2;
        double first = Math.max(0.0, Math.min(start, end));
        return first <= Math.min(1.0, Math.max(start, end)) + MEETS ? OptionalDouble.of(Math.min(first, 1.0))
                : OptionalDouble.empty();
    }

    /** The closest point of a path to somewhere: its distance along the path, and from that somewhere. */
    public record Nearest(double along, double distance) {
    }

    public PathPose poseAt(double distance) {
        distance = Math.clamp(distance, 0.0, this.totalLength);
        int segment = this.segmentAt(distance);
        double segmentLength = this.cumulative[segment + 1] - this.cumulative[segment];
        double t = segmentLength == 0.0 ? 0.0 : (distance - this.cumulative[segment]) / segmentLength;
        double x = lerp(this.xs[segment], this.xs[segment + 1], t);
        double y = lerp(this.ys[segment], this.ys[segment + 1], t);
        return new PathPose(new Vec2(x, y), this.facingOf(segment));
    }

    /** The first segment that ends past {@code distance}, so never one of no length but at the path's end; the last if none does. */
    private int segmentAt(double distance) {
        int first = 0;
        int last = this.cumulative.length - 2;
        while (first < last) {
            int middle = (first + last) >>> 1;
            if (distance < this.cumulative[middle + 1]) {
                last = middle;
            } else {
                first = middle + 1;
            }
        }
        return first;
    }
}
