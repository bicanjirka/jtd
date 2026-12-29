package td.enemy;

/**
 * A mob being carried back along its course by one who has to hold it up all the while: let go of, it is set down where
 * it is.
 *
 * @param waits the ticks until it is taken up
 * @param left  how much further back it goes
 * @param step  how far it goes in a tick
 * @param held  whether its carrier has held it since its last tick
 */
record Carry(int waits, double left, double step, boolean held) {

    private static final Carry NONE = new Carry(0, 0, 0, false);

    static Carry none() {
        return NONE;
    }

    /** {@code distance} back at {@code perTick}, from {@code afterTicks} on; none if that leads nowhere. */
    static Carry back(int afterTicks, double distance, double perTick) {
        return distance > 0 && perTick > 0 ? new Carry(Math.max(0, afterTicks), distance, perTick, true) : NONE;
    }

    /** Whether it is to be carried, or carried now. */
    boolean isOn() {
        return this.left > 0;
    }

    /** Whether it is off the ground now. */
    boolean hasIt() {
        return this.isOn() && this.waits == 0;
    }

    /** Its carrier holds it for one more tick. */
    Carry heldUp() {
        return this.isOn() && !this.held ? new Carry(this.waits, this.left, this.step, true) : this;
    }

    /** As the next tick begins: none any more if nobody held it since the last. */
    Carry goesOn() {
        return this.held ? new Carry(this.waits, this.left, this.step, false) : NONE;
    }

    /** One tick of waiting to be taken up. */
    Carry waited() {
        return this.waits > 0 ? new Carry(this.waits - 1, this.left, this.step, this.held) : this;
    }

    /** How far back it goes in this tick. */
    double nextStep() {
        return Math.min(this.step, this.left);
    }

    /** What is left of it once it has gone {@code moved} further back; none if something held it where it is. */
    Carry gone(double moved) {
        return moved > 0 && moved < this.left ? new Carry(this.waits, this.left - moved, this.step, this.held) : NONE;
    }
}
