package td.enemy;

import java.util.List;

/** The body that broke off the same one as the caster, wherever it has got to. */
public record TwinTarget() implements BoundTarget {

    @Override
    public List<DefinedEnemyMob> boundTo(DefinedEnemyMob caster, EnemyRoster roster) {
        MobFight fight = caster.life().fight();
        return roster.bodiesOf(fight).stream()
                .filter(body -> body != caster && body.validTarget() && body.life().fight().isTwinOf(fight)).toList();
    }
}
