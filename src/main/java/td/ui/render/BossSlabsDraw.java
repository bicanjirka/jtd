package td.ui.render;

/**
 * The half of the stone slabs circling a boss that are behind it, or before it.
 *
 * @param x      the middle of their ring across
 * @param y      the middle of their ring up and down
 * @param radius how far out they circle, sideways
 * @param size   how tall a slab is
 * @param turn   how far round the ring has turned, in radians
 * @param count  how many of {@link #MOST} there are
 * @param fallen how far from circling they are, 0 up in their ring to 1 down on the ground
 */
public record BossSlabsDraw(EnemyLook look, float x, float y, float radius, float size, float turn, int count,
                            float fallen, boolean last, float alpha, Half half) implements BossDraw {

    /** The slabs of a whole skin. */
    public static final int MOST = 8;

    /** Which half of the ring: the far one is painted under the boss, the near one over it. */
    public enum Half { BEHIND, BEFORE }
}
