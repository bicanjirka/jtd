package td.tower.scorcher;

/**
 * How full a Scorcher's tank is.
 *
 * @param held     the oil in it
 * @param capacity the oil it holds when full
 */
public record OilLevel(float held, float capacity) {

    /** How full it is, 0 to 1. */
    public float share() {
        return this.capacity <= 0f ? 1f : Math.clamp(this.held / this.capacity, 0f, 1f);
    }

    public boolean isFull() {
        return this.held >= this.capacity;
    }
}
