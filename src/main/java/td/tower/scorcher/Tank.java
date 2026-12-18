package td.tower.scorcher;

import td.util.ThreadConfined;

/**
 * The tank of fuel a Scorcher's stream burns. Its capacity is its owner's stat, so every call is handed the one that holds now: a
 * full tank stays full at any capacity, and one that isn't keeps what it holds, as far as that fits.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class Tank {

    /** Fuel within this of full or empty counts as it, which absorbs float error in a rate. */
    private static final double EPSILON = 1e-6;

    private double held;
    private boolean full = true;

    private Tank() {
    }

    static Tank full() {
        return new Tank();
    }

    boolean isFull() {
        return this.full;
    }

    float held(double capacity) {
        return (float) this.heldOf(capacity);
    }

    /** Takes {@code wanted} out, or what is left of it; the share of {@code wanted} that came. */
    float draw(double wanted, double capacity) {
        double before = this.heldOf(capacity);
        double drawn = Math.min(wanted, before);
        this.held = before - drawn < EPSILON ? 0 : before - drawn;
        this.full = false;
        return (float) (drawn / wanted);
    }

    boolean isEmpty() {
        return !this.full && this.held <= 0;
    }

    /** {@code more} fuel; what does not fit is lost. */
    void refill(double more, double capacity) {
        this.held = this.heldOf(capacity) + more;
        this.full |= this.held >= capacity - EPSILON;
    }

    private double heldOf(double capacity) {
        return this.full ? capacity : Math.min(this.held, capacity);
    }
}
