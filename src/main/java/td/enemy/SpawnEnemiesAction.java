package td.enemy;

import java.util.Optional;

/**
 * Spawns {@code shape.members()} of {@code definitionId}. With {@code consumesSelf}, the caster is
 * replaced in the same step - a transformation, not a kill, so no bounty, score or kill credit.
 * Only one-member consuming spawns are meaningful.
 *
 * @param rank       the rank they come at; empty for the caster's own
 * @param aheadCells how far along the caster's path from where it stands they land; {@code 0} at its feet
 */
public record SpawnEnemiesAction(String definitionId, AbilitySpawnShape shape, boolean consumesSelf,
                                 Optional<Rank> rank, float aheadCells) implements AbilityAction {

    public SpawnEnemiesAction {
        if (aheadCells < 0f) {
            throw new IllegalArgumentException("A call lands ahead of its caster or at its feet, was " + aheadCells);
        }
    }

    /** At the caster's rank. */
    public SpawnEnemiesAction(String definitionId, AbilitySpawnShape shape, boolean consumesSelf) {
        this(definitionId, shape, consumesSelf, Optional.empty(), 0f);
    }

    public SpawnEnemiesAction(String definitionId, int count, boolean consumesSelf) {
        this(definitionId, new AbilitySpawnShape(count, 1f, 1f, 1f, 0.0), consumesSelf);
    }

    /** These spawns at {@code fixed}, whatever the caster's rank. */
    public SpawnEnemiesAction atRank(Rank fixed) {
        return new SpawnEnemiesAction(this.definitionId, this.shape, this.consumesSelf, Optional.of(fixed),
                this.aheadCells);
    }

    /** These spawns {@code cells} further along the caster's path than it stands. */
    public SpawnEnemiesAction ahead(float cells) {
        return new SpawnEnemiesAction(this.definitionId, this.shape, this.consumesSelf, this.rank, cells);
    }

    @Override
    public boolean appliesEffects() {
        return false;
    }
}
