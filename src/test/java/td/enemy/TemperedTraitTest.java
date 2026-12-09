package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TemperedTraitTest {

    private static final float PER_CRIT = 15f;
    private static final int MOST = 2;

    @Test
    void eachCritSurvivedAddsResilienceUpToItsCap() {
        DefinedEnemyMob glass = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
                EnemyFixtures.simpleDefinition("glass").withHealthAndPrice(1000, 1)
                        .withTraits(List.of(new TemperedTrait(PER_CRIT, MOST))));
        float untouched = glass.stats().value(EnemyStat.RESILIENCE);

        glass.takeHit(Damage.physical(10), AttackProfile.none());
        float afterPlainHit = glass.stats().value(EnemyStat.RESILIENCE);
        glass.takeHit(crit(), AttackProfile.none());
        float afterOneCrit = glass.stats().value(EnemyStat.RESILIENCE);
        for (int i = 0; i < MOST + 2; i++) {
            glass.takeHit(crit(), AttackProfile.none());
        }

        assertThat(afterPlainHit).isEqualTo(untouched);
        assertThat(afterOneCrit - untouched).isEqualTo(PER_CRIT);
        assertThat(glass.stats().value(EnemyStat.RESILIENCE) - untouched).isEqualTo(MOST * PER_CRIT);
    }

    private static Damage crit() {
        return new Damage(10, DamageType.PHYSICAL, true);
    }
}
