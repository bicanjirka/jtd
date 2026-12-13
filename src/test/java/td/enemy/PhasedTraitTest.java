package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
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

    @Test
    void aPhasedImmunityLetsItsKindInBeforeItsPhaseAndKeepsItOutInIt() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob boss = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1)
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()))
                .withTraits(List.of(new PhasedTrait(PhaseSpan.from(1), new ImmunityTrait(EffectKind.DAZED)))));
        boss.doTick(1);
        boss.applyEffect(Effect.dazed(1, DamageSink.none()));
        boolean before = boss.hasEffect(EffectKind.DAZED);
        boss.doTick(2);
        boss.doTick(3);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        boss.doTick(4);

        boss.applyEffect(Effect.dazed(1, DamageSink.none()));

        assertThat(before).isTrue();
        assertThat(boss.hasEffect(EffectKind.DAZED)).isFalse();
    }
}
