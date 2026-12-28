package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.ComposedTower;
import td.tower.aerie.AerieTower;
import td.ui.render.FlockDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.Underpasses;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class AerieEffectFrameBuilderTest {

    private static final int SCALE = BoardFixtures.SCALE;

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;

    /** The birds the board draws over {@code tower} this tick. */
    private FlockDraw flockOf(ComposedTower<AerieTower> tower) {
        TowerEffectFrameBuilder frame = new TowerEffectFrameBuilder(this.world, this.tick, 0.0,
                0.0, Underpasses.none());
        frame.add(tower);
        return frame.build().stream().map(PlacedDraw::draw).filter(FlockDraw.class::isInstance)
                .map(FlockDraw.class::cast).findFirst().orElseThrow();
    }

    /** One turn of {@code tower}, begun as the engine begins it. */
    private void turn(ComposedTower<AerieTower> tower) {
        tower.beginTick(this.tick);
        tower.doTick(this.tick++);
    }

    @Test
    void aFlockArrivesOnceAndStaysWhileItsTowerFights() {
        ComposedTower<AerieTower> tower = TowerFixtures.aerie(this.world, 3, 3);
        tower.readyForWave();
        this.turn(tower);
        FlockDraw coming = this.flockOf(tower);
        while (this.tick <= FlockPresence.ARRIVE_TICKS + 1) {
            this.turn(tower);
        }
        FlockDraw settled = this.flockOf(tower);
        this.world.enemies().setEnemies(new EnemyMob[] {FakeEnemyMob.at(tower.getX() + 2 * SCALE, tower.getY()).movingAt(1f)});
        int fightUntil = this.tick + FlockPresence.ARRIVE_TICKS;
        boolean fought = false;
        while (this.tick < fightUntil) {
            this.turn(tower);
            fought |= !this.world.projectiles().getProjectiles().isEmpty();
        }
        this.world.enemies().setEnemies(new EnemyMob[0]);

        FlockDraw fighting = this.flockOf(tower);

        assertThat(coming.arrived()).isLessThan(1f);
        assertThat(settled.arrived()).isEqualTo(1f);
        assertThat(fought).isTrue();
        assertThat(fighting.arrived()).isEqualTo(1f);
        assertThat(fighting.count()).isEqualTo(settled.count());
    }
}
