package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.util.TickRate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class HurtRegenerationTraitTest {

    private static final float SHARE = 0.01f;

    @Test
    void aRegrowingMobRegrowsAShareOfTheHealthItWasBornWithForEachTenthItIsMissing() {
        for (int points : List.of(1000, 2000)) {
            DefinedEnemyMob mob = mob(points);

            lose(mob, 0.34f);

            assertThat(pointsPerSecond(mob)).isCloseTo(3 * SHARE * points, within(0.01f));
        }
    }

    @Test
    void healedBackUpItRegrowsNoFasterThanItsHealthNowSays() {
        DefinedEnemyMob mob = mob(1000);
        lose(mob, 0.5f);

        mob.restoreHealth();

        assertThat(pointsPerSecond(mob)).isZero();
    }

    private static DefinedEnemyMob mob(int points) {
        return EnemyFixtures.liveMob(WorldFixtures.newWorld(), EnemyFixtures.simpleDefinition("regrower")
                .withHealthAndPrice(points, 1).withTraits(List.of(HurtRegenerationTrait.ofHealth(SHARE))));
    }

    private static void lose(DefinedEnemyMob mob, float share) {
        mob.doDamage(Damage.physical(Math.round(mob.getHealth() * share)));
    }

    /** As its sheet shows it. */
    private static float pointsPerSecond(DefinedEnemyMob mob) {
        return mob.inspect().stat(EnemyStat.REGENERATION) * TickRate.TICKS_PER_SECOND / DamageUnits.PER_POINT;
    }
}
