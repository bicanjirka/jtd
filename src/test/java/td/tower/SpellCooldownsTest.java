package td.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.CooldownFixtures;
import td.fixtures.FakeSpellMechanic;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.stat.TowerFreeze;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

class SpellCooldownsTest {

    private static final UpgradeNode NODE = UpgradeNode.of("test.spell", "Spell", 0);
    private static final int LENGTH = 100;

    private final GameWorld world = WorldFixtures.newWorld();

    private ComposedTower<FakeTower> caster() {
        this.world.economy().startEconomy(1000, 5);
        ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 0, 0, UpgradeTree.of(NODE),
                MechanicCatalogue.of(entry(NODE.id(), () -> FakeSpellMechanic.lasting("Spell", LENGTH))));
        tower.buyUpgrade(NODE);
        return tower;
    }

    private static int left(Tower tower) {
        return CooldownFixtures.of(tower).remainingTicks();
    }

    /** Ticks {@code tower} from {@code from} to {@code to}, both counted. */
    private static void play(Tower tower, int from, int to) {
        for (int tick = from; tick <= to; tick++) {
            tower.beginTick(tick);
            tower.doTick(tick);
        }
    }

    @Test
    void everyWaveStartsPartWayDownThoughTheLastEndedWithTheSpellReady() {
        ComposedTower<FakeTower> tower = this.caster();
        CooldownFixtures.letRunWith(this.world);
        play(tower, 1, LENGTH + 1);
        boolean ready = CooldownFixtures.of(tower).isReady();

        tower.readyForWave();
        play(tower, LENGTH + 2, LENGTH + 2);

        assertThat(ready).isTrue();
        assertThat(left(tower)).isPositive().isLessThan(LENGTH);
    }

    @Test
    void afterACastInTheWaveItRunsItsWholeLength() {
        ComposedTower<FakeTower> tower = this.caster();
        tower.readyForWave();
        CooldownFixtures.letRunWith(this.world);
        play(tower, 1, LENGTH);
        SpellCooldowns cooldowns = tower.parts().cooldowns();

        cooldowns.startOver(cooldowns.first().orElseThrow(), new Vec2(0, 0));
        play(tower, LENGTH + 1, LENGTH + 1);

        assertThat(left(tower)).isEqualTo(LENGTH);
    }

    @Test
    void boughtWhileAWaveIsOutItStartsOnItsWholeLengthHoweverOftenItIsBought() {
        ComposedTower<FakeTower> tower = this.caster();
        tower.readyForWave();
        CooldownFixtures.letRunWith(this.world);
        play(tower, 1, 5);

        tower.downgrade(NODE);
        tower.buyUpgrade(NODE);
        play(tower, 6, 6);

        assertThat(left(tower)).isEqualTo(LENGTH);
    }

    @Test
    void itStandsWithNoWaveOutAndNoEnemyOnTheBoard() {
        ComposedTower<FakeTower> tower = this.caster();

        play(tower, 1, 1);
        int before = left(tower);
        play(tower, 2, 5);
        tower.parts().cooldowns().shorten(1f);

        assertThat(left(tower)).isEqualTo(before);
    }

    @Test
    void itRunsOnWhileItsTowerIsFrozen() {
        ComposedTower<FakeTower> tower = this.caster();
        CooldownFixtures.letRunWith(this.world);
        this.world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, 1, 50));

        play(tower, 1, 11);

        assertThat(tower.isFrozen()).isTrue();
        assertThat(left(tower)).isEqualTo(LENGTH - 10);
    }

    @Test
    void nothingRunsOrShortensItOnceTheLevelIsDecided() {
        ComposedTower<FakeTower> tower = this.caster();
        CooldownFixtures.letRunWith(this.world);
        play(tower, 1, 1);
        this.world.economy().close();

        tower.standDown(2);
        tower.parts().cooldowns().shorten(1f);

        assertThat(left(tower)).isEqualTo(LENGTH);
    }

    @Test
    void oneTowersWorkLeavesAnothersCooldownAlone() {
        ComposedTower<FakeTower> working = this.caster();
        ComposedTower<FakeTower> other = this.caster();
        CooldownFixtures.letRunWith(this.world);
        play(working, 1, 1);
        play(other, 1, 1);

        working.parts().cooldowns().shorten(1f);

        assertThat(left(working)).isLessThan(LENGTH);
        assertThat(left(other)).isEqualTo(LENGTH);
    }
}
