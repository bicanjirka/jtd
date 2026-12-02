package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.ComposedTower;
import td.tower.TowerModifiers;
import td.tower.aerie.AerieTower;
import td.ui.render.NestDraw;
import td.ui.render.NestEgg;
import td.ui.render.PlacedDraw;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class AerieEffectFrameBuilderTest {

    private static final int SCALE = BoardFixtures.SCALE;

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;

    /** The nest the board draws at {@code tower}'s foot this tick. */
    private NestDraw nestOf(ComposedTower<AerieTower> tower) {
        TowerEffectFrameBuilder frame = new TowerEffectFrameBuilder(this.world, TowerSelection.none(), this.tick, 0.0,
                0.0);
        frame.add(tower);
        return frame.build().stream().map(PlacedDraw::draw).filter(NestDraw.class::isInstance).map(NestDraw.class::cast)
                .findFirst().orElseThrow();
    }

    private static long count(NestDraw nest, NestEgg.State state) {
        return nest.places().stream().filter(place -> place.state() == state).count();
    }

    private static int capacityOf(ComposedTower<AerieTower> tower) {
        return tower.kind().nestPlaces();
    }

    @Test
    void theNestHasAPlaceForEveryMissileItCanHold() {
        ComposedTower<AerieTower> tower = TowerFixtures.buffed(TowerFixtures.aerie(this.world, 3, 3), this.world,
                TowerModifiers.nestCapacity(2));
        tower.readyForWave();

        NestDraw nest = this.nestOf(tower);

        assertThat(nest.places()).hasSize(capacityOf(tower));
        assertThat(count(nest, NestEgg.State.HELD)).isEqualTo(tower.kind().nestMissiles().size());
    }

    @Test
    void aSpentPlaceIsEmptyUntilItLoads() {
        ComposedTower<AerieTower> tower = TowerFixtures.aerie(this.world, 3, 3);
        tower.readyForWave();
        this.world.enemies().setEnemies(new EnemyMob[] {FakeEnemyMob.at(tower.getX() + 2 * SCALE, tower.getY()).movingAt(1f)});
        // A nest that never loaded loads again at once: the second missile out leaves a place that waits a reload.
        while (this.world.projectiles().getProjectiles().size() < 2 && this.tick < 200) {
            tower.doTick(this.tick++);
        }
        this.world.enemies().setEnemies(new EnemyMob[0]);
        while (count(this.nestOf(tower), NestEgg.State.SENDING) > 0 && this.tick < 200) {
            tower.doTick(this.tick++);
        }
        int held = tower.kind().nestMissiles().size();
        NestDraw spent = this.nestOf(tower);
        while (tower.kind().nestMissiles().size() < capacityOf(tower) && this.tick < 400) {
            tower.doTick(this.tick++);
        }

        NestDraw loaded = this.nestOf(tower);

        assertThat(held).isLessThan(capacityOf(tower));
        assertThat(count(spent, NestEgg.State.EMPTY)).isEqualTo(capacityOf(tower) - held);
        assertThat(count(spent, NestEgg.State.HELD)).isEqualTo(held);
        assertThat(count(loaded, NestEgg.State.EMPTY)).isZero();
        assertThat(count(loaded, NestEgg.State.HELD)).isEqualTo(capacityOf(tower));
    }
}
