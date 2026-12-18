package td.enemy;

import org.junit.jupiter.api.Test;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.WorldFixtures;
import td.path.FinishLine;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class ExitWatchTest {

    private static final int SCALE = BoardFixtures.SCALE;
    private static final int TICK = 7;

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private final ExitWatch watch = this.world.watches().exits();

    /** An enemy halfway along its lane, {@code cells} from its exit. */
    private static FakeEnemyMob cellsFromItsExit(float cells) {
        return FakeEnemyMob.at(SCALE, SCALE).atPathShare(0.5f).withDistanceToExit(cells * SCALE);
    }

    @Test
    void aHiddenEnemyAtItsLanesEndIsSeen() {
        this.world.enemies().setEnemies(new EnemyMob[] {cellsFromItsExit(FinishLine.REACH_CELLS / 2).hidden()});

        assertThat(this.watch.anyAtLanesEnd(TICK)).isTrue();
    }

    @Test
    void anEnemyThatDiedOrWasPutBackAfterTheTicksFirstQuestionIsNotSeenOnThatTick() {
        FakeEnemyMob dying = cellsFromItsExit(FinishLine.REACH_CELLS / 2);
        FakeEnemyMob putBack = cellsFromItsExit(FinishLine.REACH_CELLS / 2);
        this.world.enemies().setEnemies(new EnemyMob[] {dying, putBack});
        boolean before = this.watch.anyAtLanesEnd(TICK);

        dying.invalidate();
        putBack.withDistanceToExit((FinishLine.REACH_CELLS + 1) * SCALE);

        assertThat(before).isTrue();
        assertThat(this.watch.anyAtLanesEnd(TICK)).isFalse();
        assertThat(this.watch.nearestItsExit(TICK, _ -> true)).isEmpty();
    }

    @Test
    void anEnemyTakenInAtItsLanesEndAfterTheTicksFirstQuestionIsSeenOnThatTick() {
        this.world.enemies().setEnemies(new EnemyMob[] {cellsFromItsExit(FinishLine.REACH_CELLS + 1)});
        boolean before = this.watch.anyAtLanesEnd(TICK);

        this.world.enemies().add(cellsFromItsExit(FinishLine.REACH_CELLS / 2));

        assertThat(before).isFalse();
        assertThat(this.watch.anyAtLanesEnd(TICK)).isTrue();
    }

    @Test
    void ofTheEnemiesAtTheirLanesEndsTheOneNearestItsExitIsPickedAmongThoseLetThrough() {
        FakeEnemyMob nearest = cellsFromItsExit(1);
        FakeEnemyMob next = cellsFromItsExit(2);
        FakeEnemyMob further = cellsFromItsExit(3);
        this.world.enemies().setEnemies(new EnemyMob[] {further, nearest, next});

        assertThat(this.watch.nearestItsExit(TICK, _ -> true)).containsSame(nearest);
        assertThat(this.watch.nearestItsExit(TICK, enemy -> enemy != nearest)).containsSame(next);
    }
}
