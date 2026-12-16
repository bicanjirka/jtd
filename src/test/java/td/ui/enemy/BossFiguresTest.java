package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.enemy.CutAttackersRule;
import td.enemy.DefinedEnemyMob;
import td.enemy.Phases;
import td.enemy.SharedFaithTrait;
import td.fixtures.EnemyFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static td.ui.enemy.EnemyFrameBuilds.contextWithStraightPath;

/** Counts a boss's surroundings show the player, read from the rules of its fight rather than typed again. */
class BossFiguresTest {

    private static final Phases TWO_PHASES = Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm());

    @Test
    void aDuellistWalksWithADoubleForEachTowerItsCutWouldTakeAndAShareOfTheNext() {
        DefinedEnemyMob few = EnemyFixtures.liveMob(contextWithStraightPath(), EnemyFixtures.simpleDefinition("duellist")
                .withAgility(150f).withPhases(TWO_PHASES).withMechanics(List.of(new CutAttackersRule(100f, 4, 10))));
        DefinedEnemyMob capped = EnemyFixtures.liveMob(contextWithStraightPath(), EnemyFixtures.simpleDefinition("capped")
                .withAgility(450f).withPhases(TWO_PHASES).withMechanics(List.of(new CutAttackersRule(100f, 2, 10))));

        assertThat(UntouchableSeconds.agile(few)).isEqualTo(1.5f);
        assertThat(UntouchableSeconds.agile(capped)).isEqualTo(2f);
    }

    @Test
    void aPilgrimCarriesALampForEachOfItsCalledThatMustFallToStripIt() {
        DefinedEnemyMob pilgrim = EnemyFixtures.liveMob(contextWithStraightPath(), EnemyFixtures.simpleDefinition("pilgrim")
                .withTraits(List.of(new SharedFaithTrait(10f, 95f))));

        assertThat(PilgrimagePoses.lampsLit(pilgrim)).isEqualTo(10);
    }
}
