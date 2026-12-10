package td.enemy;

/**
 * Breaks the dying caster apart into two of {@code definitionId}, at its rank, for its fight to go on in
 * ({@link MobFight}). The first two of a size turn the fight into its next phase.
 *
 * @param healthShare what each has of the caster's full health
 * @param sizeShare   how big each is beside its own definition's body
 * @param apartCells  how far apart along the path they land, half of it ahead of the caster and half behind
 */
public record SplitAction(String definitionId, float healthShare, float sizeShare, float apartCells) implements AbilityAction {

    @Override
    public boolean appliesEffects() {
        return false;
    }

    @Override
    public boolean breaksApart() {
        return true;
    }
}
