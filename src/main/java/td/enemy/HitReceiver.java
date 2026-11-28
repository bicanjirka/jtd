package td.enemy;

/**
 * An enemy as a hit sees it: what lands, what it is already suffering, and whether it died. A consumer that uses one
 * of the parts it extends takes that part.
 */
public interface HitReceiver extends HitTaker, EffectTaker, EffectStatus, HeldEffects {

    /** All the damage that has landed on it so far, hits and periodic damage alike, in units. */
    long damageTaken();

    boolean isDead();

    /** Paid on death, and lost as score if it leaks. */
    int getBounty();
}
