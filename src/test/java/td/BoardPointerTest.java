package td;

import org.junit.jupiter.api.Test;
import td.dev.CellReadout;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.sniper.SniperTower;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class BoardPointerTest {

    private static final int FREE_X = BoardFixtures.cellCenter(2);
    private static final int FREE_Y = BoardFixtures.cellCenter(1);

    private final List<Tower> selected = new ArrayList<>();
    private final AtomicInteger placingEnded = new AtomicInteger();
    private final AtomicInteger placingGoesOn = new AtomicInteger();

    /** A readout nobody reads. */
    private static final class SilentCellReadout implements CellReadout {
        @Override
        public void showClickedCell(int cellX, int cellY) {
        }

        @Override
        public void showPointerCell(int cellX, int cellY) {
        }

        @Override
        public void clearPointerCell() {
        }
    }

    private BoardPointer pointerOn(GameEngine engine) {
        return new BoardPointer(engine, new SilentCellReadout(), this.selected::add,
                this.placingEnded::incrementAndGet, this.placingGoesOn::incrementAndGet);
    }

    private static GameEngine engineWith(int credits) {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), credits));
        return engine;
    }

    @Test
    void aClickOnNothingWhileNotPlacingAsksForTheEnemyThere() {
        BoardPointer pointer = this.pointerOn(engineWith(1000));

        pointer.click(FREE_X, FREE_Y);

        assertThat(pointer.isInspectingEnemy()).isTrue();
        assertThat(this.selected).isEmpty();
    }

    @Test
    void aClickThatBuildsEndsPlacingAndSelectsTheTowerWithoutAskingForAnEnemy() {
        GameEngine engine = engineWith(1000);
        BoardPointer pointer = this.pointerOn(engine);
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);

        pointer.click(FREE_X, FREE_Y);

        assertThat(this.selected).containsExactlyElementsOf(engine.getTowers());
        assertThat(this.placingEnded).hasValue(1);
        assertThat(pointer.isInspectingEnemy()).isFalse();
    }

    @Test
    void aClickShortOfCashKeepsPlacingAndAsksForNoEnemy() {
        GameEngine engine = engineWith(0);
        BoardPointer pointer = this.pointerOn(engine);
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);

        pointer.click(FREE_X, FREE_Y);

        assertThat(engine.isPlacingTower()).isTrue();
        assertThat(this.placingGoesOn).hasValue(1);
        assertThat(this.placingEnded).hasValue(0);
        assertThat(pointer.isInspectingEnemy()).isFalse();
    }
}
