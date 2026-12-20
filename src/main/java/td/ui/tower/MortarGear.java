package td.ui.tower;

import td.ui.paint.Easing;

/**
 * How the toothed ring at a Mortar's mouth stands between waves: now and then, at random, it turns a few teeth one way or
 * the other and rests. It turns whole teeth, so wherever it stops it stands as it did before.
 */
final class MortarGear {

    /** The ring is kept at this many steps from one tooth to the next. */
    static final int STEPS = 12;
    /** In each stretch of this many seconds it turns at most once, this often, starting in the first part of it. */
    private static final double STRETCH_SECONDS = 6;
    private static final double TURNS = 0.6;
    private static final double STARTS_WITHIN = 3;
    private static final int MOST_TEETH = 3;
    private static final double SECONDS_A_TOOTH = 0.8;

    private MortarGear() {
    }

    /**
     * The step the ring of the tower told by {@code seed} stands at, {@code seconds} into its life; {@code calm}, 0..1, is
     * how far the wave's end has settled it, so a ring caught turning by the next wave runs back to its rest.
     */
    static int stepAt(int seed, double seconds, float calm) {
        long stretch = (long) Math.floor(seconds / STRETCH_SECONDS);
        if (calm <= 0f || TowerLifeArt.hash(seed, stretch) >= TURNS) {
            return 0;
        }
        double way = 2 * TowerLifeArt.hash(seed + 1L, stretch) - 1;
        int teeth = 1 + (int) (Math.abs(way) * MOST_TEETH);
        double start = STARTS_WITHIN * TowerLifeArt.hash(seed + 2L, stretch);
        double turned = teeth * Easing.inOut(start, start + teeth * SECONDS_A_TOOTH, seconds - stretch * STRETCH_SECONDS);
        return Math.floorMod(Math.round(Math.signum(way) * turned * calm * STEPS), STEPS);
    }
}
