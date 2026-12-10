package td.enemy;

/**
 * What an {@link Ability} does when it fires: apply an effect, bring others onto the board, fell those it called, leave a zone,
 * shove its allies, restore (rewind or cleanse), or freeze towers.
 */
public sealed interface AbilityAction permits ApplyEffectAction, BirthAction, LeaveZoneAction, ShoveAlliesAction, RestoringAction,
        FreezeTowersAction, FellCalledAction {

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

    /** Whether what it does depends on which towers hurt the caster. */
    default boolean answersAttackers() {
        return false;
    }
}
