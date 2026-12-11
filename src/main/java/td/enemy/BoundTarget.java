package td.enemy;

import java.util.List;

/** The mobs something binds the caster to, wherever they have got to. */
public sealed interface BoundTarget extends EffectTarget permits TwinTarget, CallerTarget, MarchTarget, CalledTarget, BoardTarget {

    /** Those of {@code roster} it finds for {@code caster}, all of them alive and on the board. */
    List<DefinedEnemyMob> boundTo(DefinedEnemyMob caster, EnemyRoster roster);
}
