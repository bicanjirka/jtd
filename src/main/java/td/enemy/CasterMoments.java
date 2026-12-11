package td.enemy;

import java.util.OptionalInt;

/**
 * What just happened to a caster, for a trigger that fires on an event. Each is captured on the mob's next tick, since
 * a hit can land in another phase of the tick, and is true only on that tick.
 */
public interface CasterMoments {

    /** Its death is first observed; reaching the end of the path is not a death. */
    boolean justDied();

    /** A critical hit it survived is first observed. */
    boolean justTookCriticalHit();

    /** A hit it dodged is first observed. */
    boolean justDodged();

    /** Any damage it took is first observed. */
    boolean justTookDamage();

    /**
     * Once a hit that broke its shield is first observed, the phase of its fight in which the first of the shields that
     * stood there together went on; empty otherwise, and once those of that phase have broken before.
     */
    OptionalInt brokenShieldPhase();
}
