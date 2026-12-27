package td.ui.render;

/**
 * The half of the stones that float round the Monolith that are behind it, or before it.
 *
 * @param x      the middle of their ring across
 * @param y      the middle of their ring up and down
 * @param radius how far out they are
 * @param size   how tall a stone is
 * @param turn   how far round the ring has turned, in radians
 * @param count  how many there are
 * @param grown  how far the last {@link #JOINING} of them have risen out of the ground, one after another, 0 to 1
 * @param lit    how many of them burn
 * @param flare  how bright they flare, 0 to 1
 * @param seconds the wall clock, by which each floats in its own time
 * @param gate   how far their ring has stood up, 0 circling it to 1 a gate behind it
 */
public record MonolithStonesDraw(float x, float y, float radius, float size, float turn, int count, float grown, int lit,
                                 float flare, float seconds, float gate, boolean last, float alpha, Half half) implements MonolithBossDraw {

    /** How many stones join the ring with each phase. */
    public static final int JOINING = 3;

    /** Which half of the ring: the far one is painted under the boss, the near one over it. */
    public enum Half { BEHIND, BEFORE }

    @Override
    public DrawHeight drawHeight() {
        return this.half == Half.BEFORE ? DrawHeight.STANDING : DrawHeight.GROUND;
    }
}
