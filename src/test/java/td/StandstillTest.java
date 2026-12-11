package td;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.enemy.DefinedEnemyMob;
import td.enemy.PhaseTurn;
import td.enemy.Phases;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class StandstillTest {

    @Test
    void aStandstillBegunDuringALongerOneNeverShortensIt() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        Standstill standstill = new Standstill(world.phaseTurn(),
                occasion -> occasion == PhaseTurn.Occasion.FIGHT_ENDED ? 10 : 5);
        Phases phases = Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm());
        DefinedEnemyMob falling = EnemyFixtures.liveMob(world,
                EnemyFixtures.simpleDefinition("falling").withPhases(Phases.startingIn(BoardMood.calm()).pausingAtEnd()));
        DefinedEnemyMob turning = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("turning").withPhases(phases));
        EnemyFixtures.tickEnemies(world, 1, 1);
        falling.doDamage(Damage.physical(falling.getHealth()));
        EnemyFixtures.tickEnemies(world, 2, 2);
        turning.doDamage(Damage.physical(turning.getHealth() / 2));
        EnemyFixtures.tickEnemies(world, 3, 3);

        standstill.advance(0);
        standstill.advance(7);

        assertThat(standstill.isOn()).isTrue();
    }
}
