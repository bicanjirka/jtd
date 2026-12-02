package td.ui.enemy;

/**
 * Where a live enemy's statuses are drawn this frame, as every builder of a place on it reads it.
 *
 * @param x          the centre of its art across
 * @param middle     the centre of its art up and down, which may stand above its point
 * @param hull       how far what wraps the body must reach
 * @param seed       its own number, which keeps a particle's place and timing for the enemy's whole life
 * @param seconds    the wall clock its idle motion runs on
 * @param visibility {@code 1} in full view, fading with a cloak
 */
record EnemyStatusSpot(float x, float middle, float hull, float seed, float seconds, float visibility) {

    /** What a sign on a hidden enemy keeps of itself: faint, never gone, as its badge row. */
    private static final float HIDDEN_SIGN_ALPHA = 0.45f;

    /** In full view, its particles standing still until {@link #seenAt} sets their clock. */
    static EnemyStatusSpot of(float x, float middle, float hull, float seed) {
        return new EnemyStatusSpot(x, middle, hull, seed, 0f, 1f);
    }

    EnemyStatusSpot seenAt(float atSeconds, float withVisibility) {
        return new EnemyStatusSpot(this.x, this.middle, this.hull, this.seed, atSeconds, withVisibility);
    }

    /** How strongly a sign on it shows: in full in full view, faint while it hides, never gone. */
    float signAlpha() {
        return signAlpha(this.visibility);
    }

    /** How strongly a sign shows on an enemy seen {@code visibility} of the way. */
    static float signAlpha(float visibility) {
        return Math.max(visibility, HIDDEN_SIGN_ALPHA);
    }
}
