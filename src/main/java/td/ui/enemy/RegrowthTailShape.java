package td.ui.enemy;

import java.awt.geom.Path2D;

/** The outline of one of the Regrowth's tails, thick at its root and bending along its way to a point. */
final class RegrowthTailShape {

    /** How many of its last joints are bare. */
    private static final int PLAIN_JOINTS = 3;

    private final double[] x;
    private final double[] y;
    private final double[] wide;

    /**
     * The way a tail goes, in radians.
     *
     * @param angle where it leaves its root
     * @param bend  how far it turns on its way
     * @param wave  how far it sways about that, and {@code at} where in its sway it is
     */
    record Way(double angle, double bend, double wave, double at) {
    }

    /** How a tail is built: its length, its width at its root, how much of its length shows up and down the board, its joints. */
    record Build(double length, double wide, double flat, int joints) {
    }

    /** One with its root at {@code x}, {@code y}. */
    RegrowthTailShape(double x, double y, Way way, Build build) {
        int joints = build.joints();
        double wide = build.wide();
        this.x = new double[joints + 1];
        this.y = new double[joints + 1];
        this.wide = new double[joints + 1];
        this.x[0] = x;
        this.y[0] = y;
        this.wide[0] = wide / 2;
        for (int i = 1; i <= joints; i++) {
            double t = (double) i / joints;
            double turned = way.angle() + way.bend() * t * t + way.wave() * t * Math.sin(way.at() - 4.2 * t);
            this.x[i] = this.x[i - 1] + Math.cos(turned) * build.length() / joints;
            this.y[i] = this.y[i - 1] + Math.sin(turned) * build.length() / joints * build.flat();
            this.wide[i] = wide / 2 * Math.pow(1 - t, 0.75);
        }
    }

    /** On to {@code path}: what lies between {@code from} and {@code to} of its width, -1 its one edge and 1 its other, from {@code start} of its joints on. */
    void addTo(Path2D path, double from, double to, double start) {
        int last = this.x.length - 1;
        int first = (int) Math.round(start * last);
        for (int i = first; i <= last; i++) {
            this.corner(path, i, to, i == first);
        }
        for (int i = last - 1; i >= first; i--) {
            this.corner(path, i, from, false);
        }
        path.closePath();
    }

    /** On to {@code path}: thorns swept back along both its edges, one at every other joint but the last few. */
    void addThorns(Path2D path) {
        for (int i = 1; i < this.x.length - PLAIN_JOINTS; i += 2) {
            for (int side = -1; side <= 1; side += 2) {
                this.corner(path, i, side * 0.8, true);
                this.corner(path, i + 1, side * 1.9, false);
                this.corner(path, i + 1, side * 0.8, false);
                path.closePath();
            }
        }
    }

    /** On to {@code path}: a ring across it, {@code from} to {@code to} of its width, at every other joint but the last few. */
    void addRings(Path2D path, double from, double to) {
        for (int i = 1; i < this.x.length - PLAIN_JOINTS; i += 2) {
            this.corner(path, i, from, true);
            this.corner(path, i, to, false);
            this.corner(path, i + 1, to, false);
            this.corner(path, i + 1, from, false);
            path.closePath();
        }
    }

    double tipX() {
        return this.x[this.x.length - 1];
    }

    double tipY() {
        return this.y[this.y.length - 1];
    }

    private void corner(Path2D path, int i, double out, boolean starts) {
        int before = Math.max(0, i - 1);
        int after = Math.min(this.x.length - 1, i + 1);
        double dx = this.x[after] - this.x[before];
        double dy = this.y[after] - this.y[before];
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        double px = this.x[i] - dy / length * this.wide[i] * out;
        double py = this.y[i] + dx / length * this.wide[i] * out;
        if (starts) {
            path.moveTo(px, py);
        } else {
            path.lineTo(px, py);
        }
    }
}
