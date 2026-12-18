package td.tower.scorcher;

import td.util.TickRate;

/**
 * How a fuel's breath holds its prey: once the enemy it streams at walks out of reach, the breath stretches after it,
 * reaching further and narrowing as it goes, until the stretch is whole.
 *
 * @param reachTimes the reach at the whole stretch, in times the tower's own
 * @param widthTimes the width at the whole stretch, in times the cone's own
 * @param ticks      how long the stretch takes to grow whole; 0 for a breath that holds nothing
 */
public record PreyHold(float reachTimes, float widthTimes, int ticks) {

    public static final float REACH_TIMES = 2f;
    public static final float WIDTH_TIMES = 1f / 3f;
    public static final float SECONDS = 2f;

    private static final PreyHold NONE = new PreyHold(1f, 1f, 0);

    /** A breath that lets its prey go at the edge of its reach. */
    public static PreyHold none() {
        return NONE;
    }

    /** A breath that stretches after its prey. */
    public static PreyHold stretching() {
        return new PreyHold(REACH_TIMES, WIDTH_TIMES, Math.round(SECONDS * TickRate.TICKS_PER_SECOND));
    }

    /** Whether it holds its prey past its reach at all. */
    public boolean holds() {
        return this.ticks > 0;
    }

    /** Its reach after {@code ticksOut} ticks of stretching, in times the tower's own. */
    public float reachAt(int ticksOut) {
        return 1f + (this.reachTimes - 1f) * this.grown(ticksOut);
    }

    /** Its width after {@code ticksOut} ticks of stretching, in times the cone's own. */
    public float widthAt(int ticksOut) {
        return 1f + (this.widthTimes - 1f) * this.grown(ticksOut);
    }

    private float grown(int ticksOut) {
        return this.holds() ? Math.min(1f, (float) ticksOut / this.ticks) : 0f;
    }
}
