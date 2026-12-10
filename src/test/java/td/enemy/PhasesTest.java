package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class PhasesTest {

    private static final BoardMood DARK = BoardMood.dark(Darkness.DARK);
    private static final Phases THREE = Phases.startingIn(BoardMood.calm()).thenAtHealth(0.6f, DARK)
            .thenAtHealth(0.3f, BoardMood.dark(Darkness.BLACK));

    @Test
    void healingUndoesNoPhase() {
        int hurt = THREE.reached(0, 0.5f);

        int healed = THREE.reached(hurt, 1f);

        assertThat(hurt).isEqualTo(1);
        assertThat(healed).isEqualTo(1);
    }

    @Test
    void aHitPastTwoMarksBeginsTheLaterPhase() {
        assertThat(THREE.reached(0, 0.1f)).isEqualTo(2);
    }

    @Test
    void aSilencedBossBeginsItsNextPhase() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withPhases(THREE));
        boss.applyEffect(Effect.silenced(100, DamageSink.none()));

        boss.doTick(1);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(2);
        world.phaseTurn().end();

        assertThat(boss.appearance().phase().mood()).isEqualTo(DARK);
    }

    @Test
    void theGameStandsStillForALaterPhaseAloneAndNotForGood() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withPhases(THREE));
        boss.doTick(1);
        boolean asItEnters = world.phaseTurn().isOn();

        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(2);
        world.phaseTurn().advance(100);
        boolean asItTurns = world.phaseTurn().isOn();
        world.phaseTurn().advance(100 + PhaseTurn.SECONDS);

        assertThat(asItEnters).isFalse();
        assertThat(asItTurns).isTrue();
        assertThat(world.phaseTurn().isOn()).isFalse();
    }
}
