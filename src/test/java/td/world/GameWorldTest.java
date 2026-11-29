package td.world;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.tower.Tower;
import td.tower.TowerFactory;

import static org.assertj.core.api.Assertions.assertThat;

class GameWorldTest {

    private final RecordingGameHost host = new RecordingGameHost();
    private final GameWorld context = new GameWorld(this.host);

    @Test
    void sellingATowerRemovesItAndClearsItsCell() {
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, this.context, 2, 3);
        this.context.towers().add(tower);

        this.context.towers().sell(tower);

        assertThat(this.context.towers().all()).doesNotContain(tower);
        assertThat(this.host.lastClearedCell).containsExactly(2, 3);
    }
}
