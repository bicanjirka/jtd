package td.tower.targeting;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.FakeEnemyMob;

import static org.assertj.core.api.Assertions.assertThat;

class WithEffectTargetQueryTest {

    private static FakeEnemyMob prioritised(double x) {
        FakeEnemyMob mob = FakeEnemyMob.at(x, 0);
        mob.applyEffect(Effect.priority(100, DamageSink.none()));
        return mob;
    }

    @Test
    void matchesOnlyEnemiesInReachCarryingOneOfTheEffects() {
        FakeEnemyMob inReach = prioritised(50);
        FakeEnemyMob tooFar = prioritised(500);
        FakeEnemyMob plain = FakeEnemyMob.at(50, 0);

        var matches = new WithEffectTargetQuery(0, 0, 100f, EffectKind.PRIORITY, EffectKind.REVEALED)
                .matching(() -> new EnemyMob[]{inReach, tooFar, plain});

        assertThat(matches).containsExactly(inReach);
    }

    @Test
    void joiningTwoQueriesGivesEveryMatchOnce() {
        FakeEnemyMob both = prioritised(50);
        FakeEnemyMob onlyNear = FakeEnemyMob.at(60, 0);
        FakeEnemyMob onlyWithEffect = prioritised(150);
        TargetQuery near = InRangeTargetQuery.visible(0, 0, 100f);
        TargetQuery withEffect = new WithEffectTargetQuery(0, 0, 200f, EffectKind.PRIORITY);

        var matches = near.or(withEffect).matching(() -> new EnemyMob[]{both, onlyNear, onlyWithEffect});

        assertThat(matches).containsExactly(both, onlyNear, onlyWithEffect);
    }
}
