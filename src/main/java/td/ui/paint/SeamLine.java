package td.ui.paint;

import td.path.ArcLengthPath;
import td.path.PathPose;

import java.awt.geom.Path2D;

/**
 * The line a seam takes along a course, torn or yet to tear: it zigzags through points a step apart, each pushed aside
 * by an amount of its own, the same for all who draw it, so a torn seam lies on the crack that foretold it.
 *
 * @param cell a cell, in board pixels
 */
public record SeamLine(ArcLengthPath course, float cell) {

    /** How wide a seam yet to tear is, in cells. */
    public static final double HAIR_CELLS = 0.035;
    private static final float STEP_CELLS = 0.25f;
    /** How far the line zigzags off its course, as a share of the step between its points. */
    private static final double JAG = 0.4;

    /** The line from {@code from} to {@code to} along its course. */
    public Path2D.Double between(double from, double to) {
        double step = this.step();
        Path2D.Double line = new Path2D.Double();
        double[] start = this.at(from);
        line.moveTo(start[0], start[1]);
        for (int i = (int) Math.floor(from / step) + 1; i * step < to; i++) {
            double[] point = this.point(i);
            line.lineTo(point[0], point[1]);
        }
        double[] end = this.at(to);
        line.lineTo(end[0], end[1]);
        return line;
    }

    /** Where the line is {@code along} its course, between the points either side. */
    public double[] at(double along) {
        double steps = along / this.step();
        int i = (int) Math.floor(steps);
        double[] a = this.point(i);
        double[] b = this.point(i + 1);
        double t = steps - i;
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
    }

    private double step() {
        return STEP_CELLS * this.cell;
    }

    private double[] point(int i) {
        PathPose pose = this.course.poseAt(Math.min(this.course.totalLength(), i * this.step()));
        double aside = (Noise.of(i) - 0.5) * 2 * JAG * this.step();
        return new double[] {pose.position().x() - Math.sin(pose.facingRadians()) * aside,
            pose.position().y() + Math.cos(pose.facingRadians()) * aside};
    }
}
