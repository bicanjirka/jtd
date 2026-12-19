package td.balance;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import td.damage.Damage;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** The bench searches health, so what an enemy gives itself back must grow with it: a fixed heal would vanish at the top. */
class BenchEnemyTest {

    private static final int HEALTH = 10_000;

    @ParameterizedTest
    @EnumSource(names = {"REGENERATING", "MENDING"})
    void anEnemyWithTwiceTheHealthHealsTwiceThePoints(BenchEnemy enemy) {
        double once = healed(enemy, HEALTH);
        double twice = healed(enemy, 2 * HEALTH);

        assertThat(once).isPositive();
        assertThat(twice / once).isCloseTo(2, within(0.02));
    }

    private static double healed(BenchEnemy enemy, int health) {
        GameWorld world = WorldFixtures.newWorld();
        EnemyDefinition definition = enemy.ladder("healer", walker -> walker.withHealthAndPrice(health, 0))
                .definitionFor(Rank.VETERAN);
        DefinedEnemyMob mob = EnemyFixtures.liveMob(world, definition);
        mob.doDamage(Damage.physical(Math.round(mob.getHealth() * 0.5f)));
        int hurtTo = mob.getHealth();
        EnemyFixtures.tickEnemies(world, 0, 150);
        return mob.getHealth() - hurtTo;
    }
}
