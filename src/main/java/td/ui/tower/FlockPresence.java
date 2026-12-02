package td.ui.tower;

import td.ui.paint.MomentLength;

import java.util.OptionalInt;

/**
 * How far an Aerie's flock has come in, on the tick clock: 0 none, 1 every bird circling. A flock comes once, as its
 * tower is placed, and stays whatever the tower does.
 */
record FlockPresence(double arrived) {

    /** The flock takes this long to come in after its tower is placed. */
    static final int ARRIVE_TICKS = MomentLength.LINGER.ticks();

    /**
     * The flock of a tower placed {@code ticksSincePlaced} ago, {@code alpha} of the way to the next tick; empty once the
     * window has passed, or for a tower a save brought back, whose flock is already there.
     */
    static FlockPresence of(OptionalInt ticksSincePlaced, double alpha) {
        if (ticksSincePlaced.isEmpty()) {
            return new FlockPresence(1);
        }
        return new FlockPresence(Math.clamp((ticksSincePlaced.getAsInt() + alpha) / ARRIVE_TICKS, 0, 1));
    }

    /** How far bird {@code i} of {@code count} is in: they come one after another. */
    double in(int i, int count) {
        double gap = 0.5 / count;
        return Math.clamp((this.arrived - i * gap) / (1 - (count - 1) * gap), 0, 1);
    }
}
