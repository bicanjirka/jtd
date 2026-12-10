package td.enemy;

import java.util.List;

/** The mob that called the caster, wherever it has got to; none for a caster in daylight. */
public record CallerTarget() implements BoundTarget {

    @Override
    public List<DefinedEnemyMob> boundTo(DefinedEnemyMob caster, EnemyRoster roster) {
        return caster.inDaylight() ? List.of() : roster.callerOf(caster).filter(DefinedEnemyMob::validTarget).stream().toList();
    }
}
