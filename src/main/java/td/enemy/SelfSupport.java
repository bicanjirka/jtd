package td.enemy;

/** Whether an enemy helps itself or its allies: what a hex that turns help into harm looks for. */
public interface SelfSupport {

    /** Whether one of its abilities puts an effect on itself or on others: a heal, a shield, a vanishing. */
    boolean appliesEffects();

    /** Whether a tick would bring it health, from a trait or a heal. */
    boolean regenerates();
}
