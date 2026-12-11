package td.enemy;

import java.util.List;

/** Every body the caster called, wherever it has got to, in daylight too. */
public record CalledTarget() implements BoundTarget {

    @Override
    public List<DefinedEnemyMob> boundTo(DefinedEnemyMob caster, EnemyRoster roster) {
        return roster.bodiesCalledBy(caster.id()).stream().filter(DefinedEnemyMob::validTarget).toList();
    }
}
