package td.ui.number;

import td.util.ThreadConfined;

import java.util.Arrays;

/**
 * How loaded each region and the whole board read, smoothed: it rises fast as the board fills and falls slowly as it
 * empties, so numbers don't flicker on and off with every volley. It sets the bar a hit must reach.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class NumberPressure {

    private static final float FORGOTTEN = 0.01f;

    // Primitives rather than a map of boxed keys, which would be garbage every frame.
    private int[] regions = new int[16];
    private float[] pressures = new float[16];
    private int count;
    private float board;

    /** Moves every pressure toward the load {@code air} puts on it, over {@code seconds}. */
    void step(NumberAdmission.Air air, DamageNumberTuning tuning, double seconds) {
        float rise = tuning.value(DamageNumberKnob.RISE_SECONDS);
        float fall = tuning.value(DamageNumberKnob.FALL_SECONDS);
        float perRegion = tuning.value(DamageNumberKnob.PER_REGION);
        int kept = 0;
        for (int i = 0; i < this.count; i++) {
            int region = this.regions[i];
            int inRegion = air.inRegion(region);
            float pressure = toward(this.pressures[i], load(inRegion, perRegion), seconds, rise, fall);
            if (pressure >= FORGOTTEN || inRegion > 0) {
                this.regions[kept] = region;
                this.pressures[kept] = pressure;
                kept++;
            }
        }
        this.count = kept;
        for (int r = 0; r < air.regionCount(); r++) {
            int region = air.regionAt(r);
            if (this.find(region) < 0) {
                this.add(region, toward(0f, load(air.inRegion(region), perRegion), seconds, rise, fall));
            }
        }
        this.board = toward(this.board, load(air.rising(), tuning.value(DamageNumberKnob.BOARD)), seconds, rise, fall);
    }

    /** The bar a hit in {@code region} must reach: from the floor to the ceiling, by the more loaded of it and the board. */
    float bar(int region, DamageNumberTuning tuning) {
        int i = this.find(region);
        float pressure = Math.max(i < 0 ? 0f : this.pressures[i], this.board);
        float floor = tuning.value(DamageNumberKnob.BAR_FLOOR);
        return floor + (tuning.value(DamageNumberKnob.BAR_CEILING) - floor) * pressure;
    }

    /** Forgets every pressure: the board reads empty. */
    void clear() {
        this.count = 0;
        this.board = 0f;
    }

    /** {@code pressure} moved toward {@code load} over {@code seconds}: by {@code riseSeconds} up, {@code fallSeconds} down. */
    static float toward(float pressure, float load, double seconds, float riseSeconds, float fallSeconds) {
        float tau = load > pressure ? riseSeconds : fallSeconds;
        return pressure + (load - pressure) * (float) (1 - Math.exp(-seconds / tau));
    }

    private static float load(int count, float cap) {
        return Math.min(1f, count / cap);
    }

    private int find(int region) {
        for (int i = 0; i < this.count; i++) {
            if (this.regions[i] == region) {
                return i;
            }
        }
        return -1;
    }

    private void add(int region, float pressure) {
        if (this.count == this.regions.length) {
            this.regions = Arrays.copyOf(this.regions, this.count * 2);
            this.pressures = Arrays.copyOf(this.pressures, this.count * 2);
        }
        this.regions[this.count] = region;
        this.pressures[this.count] = pressure;
        this.count++;
    }
}
