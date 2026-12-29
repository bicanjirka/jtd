package td.enemy;

import td.path.Vec2;

/**
 * A straight way off its lane that water drags one mob, and back again: swept to {@code to} after a while however fast it
 * walks, then walking back at its own pace to the place on its lane it was taken from. How far along its lane it is does
 * not change meanwhile, so it is no nearer its exit.
 *
 * @param to     where it is swept to
 * @param waits  the ticks until it is swept off
 * @param sweeps the ticks the sweep still takes
 * @param sweep  the ticks it takes in all
 * @param out    how far off it is, as a share of the whole way
 */
record Detour(Vec2 to, int waits, int sweeps, int sweep, double out) {

    static Detour to(Vec2 to, int afterTicks, int sweepTicks) {
        int sweep = Math.max(1, sweepTicks);
        return new Detour(to, afterTicks, sweep, sweep, 0);
    }

    /** Whether it still waits for the water or is in its hold, so it goes nowhere by itself. */
    boolean isSwept() {
        return this.sweeps > 0;
    }

    /** Whether it is back where it was taken from. */
    boolean isOver() {
        return !this.isSwept() && this.out <= 0;
    }

    /** One tick on, of a mob that would walk {@code step} in it, with its place on its lane at {@code place}. */
    Detour next(double step, Vec2 place) {
        if (this.waits > 0) {
            return new Detour(this.to, this.waits - 1, this.sweeps, this.sweep, this.out);
        }
        if (this.isSwept()) {
            // It gathers speed and loses it again, as the water does.
            double done = 1 - (this.sweeps - 1) / (double) this.sweep;
            return new Detour(this.to, 0, this.sweeps - 1, this.sweep, done * done * (3 - 2 * done));
        }
        double whole = this.length(place);
        return new Detour(this.to, 0, 0, this.sweep, whole <= 0 ? 0 : Math.max(0, this.out - step / whole));
    }

    /** Where it is, with its place on its lane at {@code place}. */
    Vec2 at(Vec2 place) {
        return new Vec2(place.x() + (this.to.x() - place.x()) * this.out, place.y() + (this.to.y() - place.y()) * this.out);
    }

    /** Where it stands once it has walked {@code distance} back to {@code place}. */
    Vec2 after(double distance, Vec2 place) {
        double whole = this.length(place);
        return new Detour(this.to, 0, 0, this.sweep, whole <= 0 ? 0 : Math.max(0, this.out - distance / whole)).at(place);
    }

    /** How far it still has to walk back to {@code place}. */
    double back(Vec2 place) {
        return this.out * this.length(place);
    }

    private double length(Vec2 place) {
        return Math.hypot(this.to.x() - place.x(), this.to.y() - place.y());
    }
}
