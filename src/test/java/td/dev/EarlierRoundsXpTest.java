package td.dev;

import org.junit.jupiter.api.Test;
import td.GameEngine;
import td.enemy.EnemyDefinition;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.save.GameSave;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.wave.RoundDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Two lanes, a tower beside the first that does not reach the second, and the third round next. */
class EarlierRoundsXpTest {

    private static final int PRICE = 7;
    private static final EnemyDefinition GRUB = EnemyFixtures.simpleDefinition("grub").withHealthAndPrice(1_000, PRICE);
    /** The first lane's two and one, of the first two rounds. */
    private static final int DUE = 3 * PRICE;

    private final GameEngine engine = FakeGameHost.newBoundEngine();
    private final EarlierRoundsXp earlier = new EarlierRoundsXp(this.engine.getGameWorld(), this.engine::roundsBefore);
    private final Tower tower;
    private int time;

    EarlierRoundsXpTest() {
        this.engine.loadLevel(LevelFixtures.twoPathLevelWith(List.of(RoundDefinition.of("2 grub", "5 grub"),
                        RoundDefinition.of("grub", "e").paying(1), RoundDefinition.of("4 grub", "4 grub"), RoundDefinition.of("e", "e")))
                .withCustomEnemies(List.of(GRUB)).withStartingCredits(1_000));
        this.engine.getGameWorld().playtestHooks().add(_ -> this.earlier.doTick());
        this.engine.requestJumpToWave(3);
        this.tick();
        this.engine.startPlacing(TowerFactory.Type.SNIPER, 0f);
        this.tower = this.engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(0)).orElseThrow();
    }

    private void tick() {
        this.time++;
        this.engine.doTick(this.time);
    }

    private int xp() {
        return this.tower.experience().xp();
    }

    @Test
    void aTowerIsGivenWhatTheRoundsBeforeThisOneAreWorthOnTheLaneItReachesAndNothingOfTheRoundThatIsOut() {
        this.tick();
        int off = this.xp();

        this.earlier.setOn(true);
        this.tick();
        int waiting = this.xp();
        this.engine.requestNextWave();
        this.tick();

        assertThat(off).isZero();
        assertThat(waiting).isEqualTo(DUE);
        assertThat(this.xp()).isEqualTo(DUE);
    }

    @Test
    void aTowerThatKnowsMoreKeepsItAndOneThatWasGivenItsDueKeepsThatOnceItIsOff() {
        this.tower.earnXp(DUE - 1);
        this.earlier.setOn(true);
        this.tick();
        int lifted = this.xp();
        this.tower.earnXp(1);
        this.engine.requestJumpToWave(1);
        this.tick();
        this.earlier.setOn(false);
        this.tick();

        assertThat(lifted).isEqualTo(DUE);
        assertThat(this.xp()).isEqualTo(DUE + 1);
    }

    @Test
    void aTowerASaveBringsBackIsGivenItsDue() {
        GameSave before = this.engine.save().orElseThrow();
        this.earlier.setOn(true);
        this.tick();

        this.engine.restore(before);
        int restored = this.engine.getTowers().getFirst().experience().xp();
        this.tick();

        assertThat(restored).isZero();
        assertThat(this.engine.getTowers().getFirst().experience().xp()).isEqualTo(DUE);
    }

    @Test
    void anEarlierRoundRewrittenToBeWorthMoreIsMadeUpFor() {
        this.earlier.setOn(true);
        this.tick();

        this.engine.changeRounds(LevelFixtures.twoPathLevelWith(List.of(RoundDefinition.of("3 grub", "e"),
                RoundDefinition.of("grub", "e"), RoundDefinition.of("e", "e"), RoundDefinition.of("e", "e"))));
        this.tick();

        assertThat(this.xp()).isEqualTo(DUE + PRICE);
    }
}
