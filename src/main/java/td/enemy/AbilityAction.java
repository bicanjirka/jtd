package td.enemy;

/**
 * What an {@link Ability} does when it fires: apply an effect, bring others onto the board, fell those it called, leave a zone,
 * shove its allies, restore (rewind or cleanse), freeze the towers near, or set off a mechanic of its caster's fight.
 */
public sealed interface AbilityAction permits ApplyEffectAction, BirthAction, LeaveZoneAction, ShoveAlliesAction, RestoringAction,
        FreezeNearAction, FellCalledAction, MechanicAction, SignalArm {

    /** Whether it puts an effect on the caster or on others. */
    boolean appliesEffects();

    /** How many it sends in its caster's place; none for one that sends none. */
    default int sendsInPlace() {
        return 0;
    }

    /** Whether its caster breaks apart by it. */
    default boolean breaksApart() {
        return false;
    }

    /** It as cast by a Boss sent at {@code power}; {@code ladders} has the ranks of whatever it calls. */
    default AbilityAction atPower(BossPower power, EnemyCatalog ladders) {
        return this;
    }

    /** A cast of it by {@code caster} that takes time is called for, which may yet be broken. */
    default void calledFor(DefinedEnemyMob caster) {
    }
}
