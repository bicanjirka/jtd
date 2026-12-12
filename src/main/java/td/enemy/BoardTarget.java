package td.enemy;

import java.util.List;

/**
 * The caster and every other enemy on the board; unless {@code evenInDaylight}, the caster alone while it stands in a
 * Beacon's daylight.
 */
public record BoardTarget(boolean evenInDaylight) implements BoundTarget {

    /** Kept to the caster by daylight. */
    public static BoardTarget unlessInDaylight() {
        return new BoardTarget(false);
    }

    /** Never kept to the caster. */
    public static BoardTarget always() {
        return new BoardTarget(true);
    }

    @Override
    public List<DefinedEnemyMob> boundTo(DefinedEnemyMob caster, EnemyRoster roster) {
        return this.keptTo(caster) ? List.of(caster) : roster.allOnBoard();
    }

    /** Whether what {@code caster} casts on it now reaches nobody but {@code caster}. */
    public boolean keptTo(DefinedEnemyMob caster) {
        return !this.evenInDaylight && caster.inDaylight();
    }
}
