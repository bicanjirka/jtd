package td.enemy;

import td.enemy.MobMoments.Moment;

import java.util.OptionalInt;

/**
 * What just happened to a caster, for a trigger that fires on an event. Each is captured on the mob's next tick, since
 * a hit can land in another phase of the tick, and is true only on that tick.
 */
public interface CasterMoments {

    /** Its death is first observed; reaching the end of the path is not a death. */
    boolean justDied();

    /** {@code moment} is first observed. */
    boolean just(Moment moment);

    /** {@code moment} has come to it, on this tick or before. */
    boolean came(Moment moment);

    /**
     * Once a hit that broke its shield is first observed, the phase of its fight in which the first of the shields that
     * stood there together went on; empty otherwise, and once those of that phase have broken before.
     */
    OptionalInt brokenShieldPhase();
}
