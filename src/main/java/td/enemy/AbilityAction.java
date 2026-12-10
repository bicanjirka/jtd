package td.enemy;

/**
 * What an {@link Ability} does when it fires: apply an effect, spawn enemies, leave a zone, shove its allies, restore
 * (rewind or cleanse), or freeze towers.
 */
public sealed interface AbilityAction permits ApplyEffectAction, SpawnEnemiesAction, LeaveZoneAction, ShoveAlliesAction, RestoringAction,
        FreezeTowersAction {

    /** Whether it puts an effect on the caster or on others. */
    boolean appliesEffects();

    /** Whether what it does depends on which towers hurt the caster. */
    default boolean answersAttackers() {
        return false;
    }
}
