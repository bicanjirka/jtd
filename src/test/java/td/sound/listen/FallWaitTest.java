package td.sound.listen;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.enemy.BossScore;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.Phases;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

/** What a fall holds back comes once: it is held from the fall on, let go for good, and what was told before stays told. */
class FallWaitTest {

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    @Test
    void whatCameWithAFallInPlayWaitsAWhileAndWhatCameBeforeNever() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, boss());
        this.clock.tick(3);
        boolean beforeTheFall = this.isHeld(3);
        boss.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(1);

        assertThat(beforeTheFall).isFalse();
        assertThat(this.isHeld(3)).isFalse();
        assertThat(this.isHeld(4)).isTrue();
        this.clock.tick(200);
        assertThat(this.isHeld(4)).isFalse();
    }

    @Test
    void whatCameWithAFallTheGameStandsStillForWaitsUntilItIsOver() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, boss().withPhases(Phases.startingIn(BoardMood.calm()).pausingAtEnd()));
        this.clock.tick(3);
        boss.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.clock.tick(1);
        this.world.phaseTurn().reach(0.9f);
        boolean whileItStands = this.isHeld(4);
        this.world.phaseTurn().end();

        assertThat(whileItStands).isTrue();
        assertThat(this.isHeld(4)).isFalse();
    }

    private boolean isHeld(int tick) {
        return FallWait.at(this.world.enemies().getEnemies(), this.clock.now()).holds(tick);
    }

    private static EnemyDefinition boss() {
        return EnemyFixtures.simpleDefinition("boss").withBossScore(new BossScore(100));
    }
}
