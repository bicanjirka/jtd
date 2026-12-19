package td.enemy;

import org.junit.jupiter.api.Test;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Putting an enemy back along its lane, for a while it has walked. */
class LaneSetbackTest {

    private static final int WALK = 60;
    private static final int BACK = 30;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    @Test
    void anEnemyIsPutBackToWhereItStoodThatLongAgo() {
        DefinedEnemyMob mob = EnemyFixtures.plainMob(this.world, 100, 7);
        double start = mob.distanceToExit();
        EnemyFixtures.tickEnemies(this.world, 1, WALK);

        mob.setBack(BACK);

        assertThat(mob.distanceToExit()).isCloseTo(start - mob.getSpeed() * (WALK - BACK), within((double) mob.getSpeed() * TickSamples.EVERY_TICKS));
    }

    @Test
    void aSetbackNeverTakesAnEnemyForwardThoughWhereItStoodThenIsAheadOfIt() {
        DefinedEnemyMob mob = EnemyFixtures.plainMob(this.world, 100, 7);
        EnemyFixtures.tickEnemies(this.world, 1, WALK);
        mob.setBack(BACK);
        double back = mob.distanceToExit();

        mob.setBack(BACK / 3);

        assertThat(mob.distanceToExit()).isGreaterThanOrEqualTo(back);
    }
}
