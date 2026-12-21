package td.ui.tower;

import td.ui.render.FlameDraw;

import java.awt.geom.Path2D;

/**
 * The ground a stream burns, as its flame is drawn on it: places are a distance from its tower's centre and an angle off
 * its heading, so a band is as wide as it pours all the way out. From the nozzle's mouth it widens to the true cone.
 * {@code weight} is how much its colour tells where it meets others, less as it leaves. Drawn, it leaves the nozzle where
 * the tower holds it up, {@code liftX} and {@code liftY} off the cone's start, and comes down to the cone at its reach.
 */
record FlameWedge(double x, double y, double heading, double from, double to, double half, double reach, double mouth,
                  double bow, double weight, double cell, int seed, double inner, double liftX, double liftY) {

    /** The nozzle's half-width, in cells. */
    private static final double MOUTH_CELLS = 0.07;
    /** How much of the stream's length it takes to widen from the mouth to the true cone, and of its tail's as it leaves. */
    private static final double BOW = 0.24;
    private static final double TAIL_BOW = 0.85;
    /** How far out the tail gets, and how much of its width is gone by then: a last lick, never a bar along the reach. */
    private static final double TAIL_OUT = 0.74;
    private static final double TAIL_NARROWS = 0.88;

    static FlameWedge of(FlameDraw.Stream s, double cell) {
        double length = s.reach() - s.inner();
        double front = s.inner() + length * (1 - Math.pow(1 - s.lit(), 2));
        double tail = s.inner() + (front - s.inner()) * TAIL_OUT * Math.pow(s.spent(), 1.2);
        return new FlameWedge(s.x(), s.y(), s.headingRadians(), tail, front, s.halfWidthRadians() * widthLeft(s),
                s.reach(), MOUTH_CELLS * cell * (1 - s.spent()), BOW + (TAIL_BOW - BOW) * s.spent(), 1 - s.spent(), cell, (int) Math.round(s.x() * 7 + s.y() * 13),
                s.inner(), s.liftX(), s.liftY());
    }

    /** How much of a stream's width, and of each band's, is left as its tail leaves. */
    static double widthLeft(FlameDraw.Stream s) {
        return 1 - TAIL_NARROWS * Math.pow(s.spent(), 1.6);
    }

    double length() {
        return this.to - this.from;
    }

    /** The distance {@code share} of the way from its nozzle to its front. */
    double at(double share) {
        return this.from + this.length() * share;
    }

    /** The half-angle at {@code r} of a band {@code half} wide once the stream has widened. */
    double angle(double r, double band) {
        double open = Math.clamp((r - this.from) / (this.bow * this.length()), 0, 1);
        double eased = open * (2 - open);
        double narrow = Math.min(band, this.mouth / Math.max(1, r) * Math.sqrt(band / this.half));
        return narrow + (band - narrow) * eased;
    }

    double px(double r, double a) {
        return this.x + r * Math.cos(this.heading + a) + this.liftX * this.held(r);
    }

    double py(double r, double a) {
        return this.y + r * Math.sin(this.heading + a) + this.liftY * this.held(r);
    }

    /** How much of the nozzle's height the flame still has {@code r} from the tower's centre: all of it there, none at its reach. */
    private double held(double r) {
        return Math.clamp(1 - (r - this.inner) / Math.max(1, this.reach - this.inner), 0, 1);
    }

    void move(Path2D path, double r, double a) {
        path.moveTo(this.px(r, a), this.py(r, a));
    }

    void line(Path2D path, double r, double a) {
        path.lineTo(this.px(r, a), this.py(r, a));
    }

    void quad(Path2D path, double cr, double ca, double r, double a) {
        path.quadTo(this.px(cr, ca), this.py(cr, ca), this.px(r, a), this.py(r, a));
    }

    /** How many tongues, each about {@code cells} wide, stand along the front of a band {@code band} either side. */
    int across(double band, double cells, int least) {
        return Math.max(least, (int) Math.round(2 * band * this.reach / (cells * this.cell)));
    }

    /** How far off its heading a place lies, by ({@code dx}, {@code dy}) from its apex, in radians either side. */
    double offAxis(double dx, double dy) {
        double cos = Math.cos(this.heading);
        double sin = Math.sin(this.heading);
        return Math.abs(Math.atan2(dy * cos - dx * sin, dx * cos + dy * sin));
    }
}
