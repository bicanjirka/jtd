package td.tower.scorcher;

/**
 * How full a Scorcher's tank is.
 *
 * @param held      the oil in it
 * @param capacity  the oil it holds when full
 * @param most      the capacity its upgrades can take it to
 * @param perSecond the oil it gains a second as it refills, below 0 the oil its flame takes, and 0 while it rests
 */
public record OilLevel(float held, float capacity, float most, float perSecond) {

    /** How full it is, 0 to 1. */
    public float share() {
        return this.capacity <= 0f ? 1f : Math.clamp(this.held / this.capacity, 0f, 1f);
    }

    public boolean isFull() {
        return this.held >= this.capacity;
    }
}
