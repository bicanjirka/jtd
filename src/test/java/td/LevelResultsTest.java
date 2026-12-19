package td;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.enemy.BossScore;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.fixtures.TowerFixtures;
import td.result.BestTower;
import td.result.BossRow;
import td.result.Headline;
import td.result.HitRecords;
import td.result.LevelResult;
import td.result.TypeTotals;
import td.tower.Tower;
import td.tower.TowerBests;
import td.tower.TowerFactory;
import td.tower.TowerTally;
import td.tower.TowerUse;
import td.wave.RoundDefinition;
import td.world.GameWorld;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LevelResultsTest {

    private static final int WAVES = 5;
    private static final int LIVES = 7;
    /** The fourth wave is out, and an enemy escaped the first. */
    private static final RoundState IN_THE_FOURTH = RoundState.between(3, Set.of(0), Map.of()).begun(0L);
    private static final RoundState LOST = IN_THE_FOURTH.settled(1, 1L, true, WAVES);

    private GameWorld world;

    @BeforeEach
    void loadALevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(Collections.nCopies(WAVES, RoundDefinition.of("walker")), 100)
                .withStartingLives(LIVES));
        this.world = engine.getGameWorld();
    }

    /** A tower on the board that did what {@code tally} says. */
    private Tower built(TowerFactory.Type type, int cellX, TowerTally tally) {
        Tower tower = TowerFixtures.tower(type, this.world, cellX, 1);
        this.world.towers().add(tower);
        tower.restore(tally, TowerUse.used());
        return tower;
    }

    private LevelResult lost() {
        return LevelResults.of(this.world, LOST, 1);
    }

    @Test
    void aTypesTotalsAreItsStandingTowersPlusItsSoldOnesMostDamageFirst() {
        this.built(TowerFactory.Type.SNIPER, 1, TowerTally.of(0, 100L, 1));
        this.world.towers().sell(this.built(TowerFactory.Type.SNIPER, 2, TowerTally.of(0, 250L, 2)));
        this.built(TowerFactory.Type.MORTAR, 3, TowerTally.of(0, 900L, 4));

        LevelResult result = this.lost();

        assertThat(result.towers()).containsExactly(
                TypeTotals.of(TowerFactory.Type.MORTAR, 1).withDealt(900L, 4),
                TypeTotals.of(TowerFactory.Type.SNIPER, 2).withSold(1).withDealt(350L, 3));
    }

    @Test
    void theMvpIsTheFirstBuiltOfTheStandingTowersThatDealtTheMost() {
        this.world.towers().sell(this.built(TowerFactory.Type.SNIPER, 1, TowerTally.of(0, 900L, 9)));
        this.built(TowerFactory.Type.SNIPER, 2, TowerTally.of(0, 100L, 8));
        this.built(TowerFactory.Type.MORTAR, 3, TowerTally.of(0, 500L, 2));
        this.built(TowerFactory.Type.SNIPER, 4, TowerTally.of(0, 500L, 3));

        LevelResult result = this.lost();

        assertThat(result.mvp())
                .contains(BestTower.of(TowerFactory.Type.MORTAR, 3, 1, 0).withDealt(500L, 2));
    }

    @Test
    void noTowerIsTheMvpWhenNoneStandingDealtAnything() {
        this.world.towers().sell(this.built(TowerFactory.Type.SNIPER, 1, TowerTally.of(0, 900L, 9)));
        this.built(TowerFactory.Type.SNIPER, 2, TowerTally.of(0, 0L, 0));

        LevelResult result = this.lost();

        assertThat(result.mvp()).isEmpty();
    }

    @Test
    void theRecordsAreTheBestOfStandingAndSoldTowersWithTheTypeThatLandedThem() {
        this.world.towers().sell(this.built(TowerFactory.Type.SNIPER, 1,
                TowerTally.of(0, 900L, 9).withBests(new TowerBests(700L, 0L, 0))));
        this.built(TowerFactory.Type.MORTAR, 2, TowerTally.of(0, 800L, 1).withBests(new TowerBests(200L, 600L, 3)));
        this.built(TowerFactory.Type.BURST, 3, TowerTally.of(0, 800L, 1).withBests(new TowerBests(100L, 400L, 8)));

        LevelResult result = this.lost();

        assertThat(result.records()).isEqualTo(new HitRecords(
                Optional.of(new HitRecords.BestHit(700L, TowerFactory.Type.SNIPER)),
                Optional.of(new HitRecords.BestBlast(600L, 3, TowerFactory.Type.MORTAR))));
    }

    @Test
    void aBossStillOnTheBoardIsAStandingRow() {
        EnemyDefinition boss = EnemyFixtures.simpleDefinition("boss").withBossScore(new BossScore(100));
        EnemyFixtures.liveMob(this.world, boss, Rank.BOSS);
        EnemyFixtures.tickEnemies(this.world, 10, 25);

        LevelResult result = LevelResults.of(this.world, LOST, 25);

        assertThat(result.bosses()).containsExactly(new BossRow("boss", BossRow.End.STANDING, 25 - 10, 0));
    }

    @Test
    void aLostLevelHeldTheWavesBeforeTheOneInPlayAndAWonOneAll() {
        RoundState won = RoundState.between(WAVES - 1, Set.of(0), Map.of()).begun(0L).settled(0, 1L, false, WAVES);

        LevelResult lost = this.lost();
        LevelResult held = LevelResults.of(this.world, won, 1);

        Headline nothingHeld = Headline.of(this.world.economy().state(), LIVES, WAVES);
        assertThat(lost.won()).isFalse();
        assertThat(lost.headline()).isEqualTo(nothingHeld.withHeld(3, 2));
        assertThat(held.won()).isTrue();
        assertThat(held.headline()).isEqualTo(nothingHeld.withHeld(WAVES, WAVES - 2));
    }
}
