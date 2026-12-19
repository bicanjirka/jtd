package td.tower.obelisk;

import org.junit.jupiter.api.Test;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.ComposedTower;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class StoneSkyTest {

    private final GameWorld board = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);

    @Test
    void aNewWaveStartsUnderASkyThatRemembersNobodyFromTheLast() {
        StoneSky sky = this.board.stoneSky();
        ComposedTower<ObeliskTower> stone = TowerFixtures.obelisk(this.board, 5, 5);
        FakeEnemyMob enemy = FakeEnemyMob.at(0, 0);
        this.board.enemies().setEnemies(new EnemyMob[] {enemy});
        sky.takeSunToll(enemy, 0);
        sky.takeMoonToll(enemy, 0);
        sky.takeYesterday(enemy, 0);
        sky.takeKnell(enemy, StoneLook.STILLNESS, 0);
        sky.look(this.board.enemies(), 1);
        enemy.raiseTally(EffectKind.TOLL, StoneSky.TOLLS_PER_STRIKE);
        sky.look(this.board.enemies(), 2);
        boolean dueBefore = sky.anyStrikeDue();

        stone.endWave();

        assertThat(dueBefore).isTrue();
        assertThat(sky.anyStrikeDue()).isFalse();
        assertThat(sky.strikesFor(enemy, StoneLook.STILLNESS)).isZero();
        assertThat(sky.takeSunToll(enemy, 0)).isTrue();
        assertThat(sky.takeMoonToll(enemy, 0)).isTrue();
        assertThat(sky.takeYesterday(enemy, 0)).isTrue();
        assertThat(sky.takeKnell(enemy, StoneLook.STILLNESS, 0)).isTrue();
    }
}
