package td.enemy;

import java.util.ArrayList;
import java.util.List;

/** The caster and every body it called, wherever they have got to. */
public record MarchTarget() implements BoundTarget {

    /** Itself alone in daylight. */
    @Override
    public List<DefinedEnemyMob> boundTo(DefinedEnemyMob caster, EnemyRoster roster) {
        List<DefinedEnemyMob> marchers = new ArrayList<>(List.of(caster));
        if (!caster.inDaylight()) {
            roster.bodiesCalledBy(caster.id()).stream().filter(DefinedEnemyMob::validTarget).forEach(marchers::add);
        }
        return marchers;
    }
}
