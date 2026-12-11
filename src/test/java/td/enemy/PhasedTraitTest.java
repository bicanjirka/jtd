package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PhasedTraitTest {

    private static final float FASTER = 2f;

    @Test
    void aPhasedTraitChangesNothingBeforeItsPhaseAndWorksFromIt() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyDefinition inHalves = EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1)
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()));
        DefinedEnemyMob plain = EnemyFixtures.liveMob(world, inHalves);
        DefinedEnemyMob phased = EnemyFixtures.liveMob(world, inHalves
                .withTraits(List.of(new PhasedTrait(PhaseSpan.from(1), new ProcessionTrait(FASTER)))));
        plain.doTick(1);
        phased.doTick(1);
        float before = phased.getSpeed();

        phased.doDamage(Damage.physical(phased.getHealth() / 2));
        phased.doTick(2);

        assertThat(before).isEqualTo(plain.getSpeed());
        assertThat(phased.getSpeed()).isEqualTo(FASTER * plain.getSpeed());
    }
}
