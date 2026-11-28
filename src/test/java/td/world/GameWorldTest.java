package td.world;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.fixtures.TowerFixtures;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.wave.Wave;
import td.wave.WaveScript;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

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

    @Test
    void startingAWaveNotifiesWaveStartListeners() {
        AtomicInteger waveStartedCalls = new AtomicInteger();
        this.context.waves().addListener(waveStartedCalls::incrementAndGet);
        Wave wave = new Wave(this.context, WaveScript.parse("walker walker", Rank.GRUNT, EnemyCatalog.builtIn()), 1L);

        this.context.startWave(List.of(wave), 0);

        assertThat(waveStartedCalls).hasValue(1);
    }
}
