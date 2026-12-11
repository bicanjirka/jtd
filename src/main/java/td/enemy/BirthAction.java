package td.enemy;

/** What brings other enemies onto the board out of its caster. */
public sealed interface BirthAction extends AbilityAction permits SpawnEnemiesAction, SplitAction, MarchAction,
        SendInPlaceAction, HauntAction, SquadAction {

    /** The id of what it brings. */
    String definitionId();

    @Override
    default boolean appliesEffects() {
        return false;
    }
}
