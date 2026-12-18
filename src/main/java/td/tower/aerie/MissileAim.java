package td.tower.aerie;

import td.enemy.EnemyMob;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.SoonestOutSelector;
import td.tower.targeting.TargetSelector;

import java.util.List;
import java.util.Optional;

/**
 * Whom an Aerie's missile goes for, at launch, in a Release and when it turns to another enemy: the one that would
 * leave soonest, an enemy with priority first.
 */
final class MissileAim {

    private static final TargetSelector SOONEST_OUT = PreferringSelector.priority(new SoonestOutSelector());

    private MissileAim() {
    }

    /** Of {@code candidates}, the one a missile goes for; empty when there is none. */
    static Optional<EnemyMob> soonestOut(List<EnemyMob> candidates) {
        return SOONEST_OUT.selectFrom(candidates);
    }
}
