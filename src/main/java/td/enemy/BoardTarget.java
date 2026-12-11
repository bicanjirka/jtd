package td.enemy;

import java.util.List;

/** The caster and every other enemy on the board. */
public record BoardTarget() implements BoundTarget {

    /** Itself alone in daylight. */
    @Override
    public List<DefinedEnemyMob> boundTo(DefinedEnemyMob caster, EnemyRoster roster) {
        return caster.inDaylight() ? List.of(caster) : roster.allOnBoard();
    }
}
