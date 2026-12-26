package td.dev;

import org.junit.jupiter.api.Test;
import td.GameEngine;
import td.damage.Damage;
import td.damage.DamageType;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.level.LevelOutcome;
import td.wave.RoundDefinition;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Two lanes and no tower: what the test does not kill leaks. */
class LiveRoundMeterTest {

    private static final int PRICE = 7;
    private static final EnemyDefinition GRUB = EnemyFixtures.simpleDefinition("grub").withHealthAndPrice(1_000, PRICE)
            .withBaseSpeed(1f);

    private final GameEngine engine = FakeGameHost.newBoundEngine();
    private final GameWorld world = this.engine.getGameWorld();
    private final LiveRoundMeter meter = new LiveRoundMeter(this.world, this.engine::getCurrentWaveIndex);
    private int time;

    LiveRoundMeterTest() {
        this.world.enemies().addWalkEndListener(this.meter);
        this.world.playtestHooks().add(this.meter::doTick);
        this.load(5);
    }

    private void load(int lives) {
        this.engine.loadLevel(LevelFixtures.twoPathLevelWith(List.of(RoundDefinition.of("2 grub", "grub").paying(20),
                        RoundDefinition.of("grub", "e"), RoundDefinition.of("e", "e")))
                .withCustomEnemies(List.of(GRUB)).withStartingLives(lives));
    }

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.time++;
            this.engine.doTick(this.time);
        }
    }

    private void tickUntilCleared() {
        for (int i = 0; i < 5_000 && !this.engine.isWaveReady(); i++) {
            this.tick(1);
        }
        assertThat(this.engine.isWaveReady()).isTrue();
    }

    private EnemyMob sent(int place) {
        return this.world.enemies().getEnemies()[place];
    }

    private static void kill(EnemyMob mob) {
        mob.doDamage(Damage.lethal(DamageType.PHYSICAL));
    }

    @Test
    void aRoundsKillsLeaksPayAndHowFarEachLanesEnemiesCameAreMeasuredToItsEnd() {
        this.meter.setOn(true);
        this.engine.requestNextWave();
        this.tick(20);
        EnemyMob onTheSecondLane = this.sent(2);
        float reached = onTheSecondLane.pathShare();
        kill(onTheSecondLane);
        kill(this.sent(0));
        this.tick(1);
        LiveRound underWay = this.meter.live();
        int paid = this.world.economy().getCredits() - 100;

        this.tickUntilCleared();
        this.tick(1);
        LiveRound over = this.meter.finished();

        assertThat(underWay.over()).isFalse();
        assertThat(underWay.round()).isEqualTo(1);
        assertThat(underWay.kills()).isEqualTo(2);
        assertThat(underWay.leaks()).isZero();
        assertThat(reached).isBetween(0.01f, 0.99f);
        assertThat(over).isEqualTo(new LiveRound(underWay.sent(), 1, 2, 1, paid, List.of(1f, reached), true));
        assertThat(this.meter.live()).isEqualTo(over);
    }

    /** The towers act after the round was told, and the enemies left are counted at any time. */
    @Test
    void betweenTwoTicksWhatFellAndWhatIsLeftAreAllThatCame() {
        this.meter.setOn(true);
        this.engine.requestNextWave();
        this.tick(20);
        kill(this.sent(0));

        this.meter.doFrame();
        LiveRoundMeter.Standing standing = this.meter.standing();

        assertThat(standing.round().kills()).isEqualTo(1);
        assertThat(standing.left()).isEqualTo(2);
        assertThat(this.meter.live().paid()).isEqualTo(this.world.economy().getCredits() - 100);
    }

    /** The panel looks at any time: money a kill paid and nobody has told yet would look like more than the rounds pay. */
    @Test
    void whatAKillPaidIsToldBeforeTheTickIsOver() {
        this.meter.setOn(true);
        this.engine.requestNextWave();
        this.tick(20);

        kill(this.sent(0));

        assertThat(this.world.economy().getCredits()).isGreaterThan(100);
        assertThat(this.meter.live().paid()).isEqualTo(this.world.economy().getCredits() - 100);
    }

    @Test
    void aRoundIsToldToItsEndThoughTheNextIsSentOnTheVeryNextTick() {
        this.meter.setOn(true);
        this.engine.requestNextWave();
        this.tick(1);
        this.tickUntilCleared();

        this.engine.requestNextWave();
        this.tick(1);

        assertThat(this.meter.finished().round()).isEqualTo(1);
        assertThat(this.meter.finished().leaks()).isEqualTo(3);
        assertThat(this.meter.live().round()).isEqualTo(2);
        assertThat(this.meter.live().leaks()).isZero();
        assertThat(this.meter.live().sent()).isGreaterThan(this.meter.finished().sent());
    }

    @Test
    void aRoundWhoseBeginningWasNotMeasuredIsPassedOver() {
        this.meter.setOn(true);
        this.engine.requestNextWave();
        this.tick(5);
        this.meter.setOn(false);
        kill(this.sent(0));
        this.tick(5);
        this.meter.setOn(true);

        this.tickUntilCleared();
        this.tick(1);

        assertThat(this.meter.finished()).isEqualTo(LiveRound.none());
    }

    @Test
    void whatFallsAfterTheLevelIsLostIsNotCounted() {
        this.load(1);
        this.meter.setOn(true);
        this.engine.requestNextWave();
        for (int i = 0; i < 5_000 && this.engine.outcome() == LevelOutcome.PLAYING; i++) {
            this.tick(1);
        }
        for (EnemyMob mob : this.world.enemies().getEnemies()) {
            if (!mob.isDead()) {
                kill(mob);
            }
        }

        this.tick(2);

        assertThat(this.engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(this.meter.finished().kills()).isZero();
        assertThat(this.meter.finished().paid()).isZero();
        assertThat(this.meter.finished().leaks()).isPositive();
    }
}
