package td.enemy;

/**
 * What an {@link Ability} does when it fires: apply an effect, bring others onto the board, fell those it called, leave a zone,
 * shove its allies, restore (rewind or cleanse), freeze towers, put out those that light others, or send a signal.
 */
public sealed interface AbilityAction permits ApplyEffectAction, BirthAction, LeaveZoneAction, ShoveAlliesAction, RestoringAction,
        FreezeTowersAction, FellCalledAction, BlackoutAction, SignalAction, SignalArm {

    /** Whether it puts an effect on the caster or on others. */
    boolean appliesEffects();

    /** Whether its caster breaks apart by it. */
    default boolean breaksApart() {
        return false;
    }

    /** Whether others take its caster's place by it. */
    default boolean sendsInPlace() {
        return false;
    }

    /** Whether it is a signal, which the next of its caster's arms sends. */
    default boolean signals() {
        return false;
    }

    /** Whether what it does depends on which towers hurt the caster. */
    default boolean answersAttackers() {
        return false;
    }
}
