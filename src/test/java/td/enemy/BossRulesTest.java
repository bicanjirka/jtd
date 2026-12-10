package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** What other enemies cannot do to a Boss. */
class BossRulesTest {

    private static final int CAST = 20;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private DefinedEnemyMob bossBeside(AbilityAction action) {
        EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("ally").withBaseSpeed(0f)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(CAST), action))));
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss").withBaseSpeed(0f), Rank.BOSS);
    }

    @Test
    void aShovePassesOverABoss() {
        DefinedEnemyMob boss = this.bossBeside(new ShoveAlliesAction(1f, 2f));
        double before = boss.getX();

        EnemyFixtures.tickEnemies(this.world, 1, CAST);

        assertThat(boss.getX()).isEqualTo(before);
    }

    @Test
    void aRewindPassesOverABoss() {
        DefinedEnemyMob boss = this.bossBeside(new RewindAction(CAST / 2, new RadiusTarget(2.5f)));
        EnemyFixtures.tickEnemies(this.world, 1, CAST / 2);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        int wounded = boss.getHealth();

        EnemyFixtures.tickEnemies(this.world, CAST / 2 + 1, CAST);

        assertThat(boss.getHealth()).isEqualTo(wounded);
    }
}
