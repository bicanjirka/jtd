package td.ui.enemy;

/**
 * A ring of flat panes that stand on the ground round a point, edge to edge, the far side of the ring flatter than it is
 * wide.
 *
 * @param on   the ground it stands on
 * @param turn where its first pane starts, in radians
 */
record PaneRing(Ground on, double turn, int panes) {

    /** A ring's middle and reach, and how flat it lies: its height on the screen beside its width. */
    record Ground(double x, double y, double radius, double tilt) {
    }

    /** How far a pane has come off the ring: out along its bearing, up, round and down to what size. */
    record Flight(double away, double up, double spin, double size) {

        static final Flight NONE = new Flight(0, 0, 0, 1);
    }

    /** One of the panes. It turns round the point {@code pivot} over the middle of its foot as it flies. */
    record Pane(PaneRing ring, int number, Flight flight, double pivot) {

        /** The point {@code out} rings out and {@code along} its foot, {@code high} over the ground. */
        double[] at(double out, double along, double high) {
            Ground on = this.ring.on;
            double[] from = this.foot(0);
            double[] to = this.foot(1);
            double x = (from[0] + (to[0] - from[0]) * along) * out;
            double y = (from[1] + (to[1] - from[1]) * along) * out - high;
            if (this.flight.equals(Flight.NONE)) {
                return new double[] {on.x() + x, on.y() + y};
            }
            double middleX = (from[0] + to[0]) / 2;
            double middleY = (from[1] + to[1]) / 2 - this.pivot;
            double dx = (x - middleX) * this.flight.size();
            double dy = (y - middleY) * this.flight.size();
            double cos = Math.cos(this.flight.spin());
            double sin = Math.sin(this.flight.spin());
            double bearing = this.ring.bearing(this.number);
            return new double[] {on.x() + Math.cos(bearing) * this.flight.away() + middleX + dx * cos - dy * sin,
                on.y() + Math.sin(bearing) * this.flight.away() * on.tilt() - this.flight.up() + middleY + dx * sin + dy * cos};
        }

        private double[] foot(int end) {
            Ground on = this.ring.on;
            double angle = this.ring.turn + (this.number + end) * this.ring.step();
            return new double[] {Math.cos(angle) * on.radius(), Math.sin(angle) * on.radius() * on.tilt()};
        }
    }

    Pane pane(int number) {
        return new Pane(this, number, Flight.NONE, 0);
    }

    Pane pane(int number, Flight flight, double pivot) {
        return new Pane(this, number, flight, pivot);
    }

    /** Which way from its middle a pane's own middle is, in radians. */
    double bearing(int pane) {
        return this.turn + (pane + 0.5) * this.step();
    }

    /** Whether a pane stands on the half farther from the eye. */
    boolean isBehind(int pane) {
        return Math.sin(this.bearing(pane)) < 0;
    }

    /** How lit a pane's face is by the light from the left, 0 to 1. */
    double lit(int pane) {
        return 0.5 - 0.5 * Math.cos(this.bearing(pane));
    }

    private double step() {
        return EnemyEffects.TAU / this.panes;
    }
}
