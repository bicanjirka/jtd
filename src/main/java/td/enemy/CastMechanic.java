package td.enemy;

import td.term.TermText;

/** A mechanic that an ability of its mob sets off ({@link MechanicAction}). */
public interface CastMechanic extends EnemyMechanic {

    /**
     * An ability sets it off.
     *
     * @return whether that shows as a cast released
     */
    boolean cast(MobAbilityContext cast);

    /** A cast of it that takes time is called for, which may yet be broken. */
    default void calledFor(DefinedEnemyMob caster) {
    }

    CastFamily family();

    /** Whether it puts an effect on the caster or on others. */
    boolean appliesEffects();

    /** What it does, as the player reads it, naming in {@code words} the enemies it brings. */
    TermText says(AbilityText.Words words);
}
