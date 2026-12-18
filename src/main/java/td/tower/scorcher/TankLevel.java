package td.tower.scorcher;

import td.tower.TowerTerm;

/**
 * How full a Scorcher's tank is, and with what.
 *
 * @param held      the fuel in it
 * @param capacity  the fuel it holds when full
 * @param most      the capacity its upgrades can take it to
 * @param perSecond the fuel it gains a second as it refills, below 0 the fuel its stream takes, and 0 while it rests
 * @param fuel      the name of what it holds
 */
public record TankLevel(float held, float capacity, float most, float perSecond, TowerTerm fuel) {

    /** A tank of Oil. */
    public static TankLevel of(float held, float capacity, float most, float perSecond) {
        return new TankLevel(held, capacity, most, perSecond, TowerTerm.OIL);
    }

    public TankLevel withFuel(TowerTerm named) {
        return new TankLevel(this.held, this.capacity, this.most, this.perSecond, named);
    }

    /** How full it is, 0 to 1. */
    public float share() {
        return this.capacity <= 0f ? 1f : Math.clamp(this.held / this.capacity, 0f, 1f);
    }

    public boolean isFull() {
        return this.held >= this.capacity;
    }
}
