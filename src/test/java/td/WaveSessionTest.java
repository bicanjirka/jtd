package td;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import td.damage.Damage;
import td.damage.DamageType;
import td.dev.DevControls;
import td.dev.RoundMoney;
import td.dev.WaveSheet;
import td.dev.WaveSheet.Mode;
import td.dev.WaveSheet.Result;
import td.dev.WaveSheet.Row;
import td.dev.WaveSheet.Unspent;
import td.economy.EconomyDelta;
import td.effect.EffectKind;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.level.LevelWaveFiles;
import td.level.LevelWaves;
import td.level.WaveFileFixtures;
import td.save.GameSave;
import td.spell.MoraleSpell;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerTerm;
import td.wave.RoundDefinition;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** One lane, no tower: what the test does not kill leaks. A stop of the loop is on its way until the test lets it come. */
class WaveSessionTest {

    private static final EnemyDefinition GRUB = EnemyFixtures.simpleDefinition("grub").withHealthAndPrice(1_000, 7).withBaseSpeed(1f);
    private static final String LEVEL = "Test Level";
    private static final int CREDITS = 100;
    private static final int FIRST_PAYS = 20;
    private static final String TEXT = "credits " + CREDITS + "\nround pays " + FIRST_PAYS + "\ngrub\nround\n2 grub\nround\ngrub\n";
    private static final RoundDefinition THREE_GRUBS = RoundDefinition.of("3 grub");

    @TempDir
    private Path folder;
    private Path file;
    private Path rounds;
    private final GameEngine engine = FakeGameHost.newBoundEngine();
    private final DevControls devControls = new DevControls(this.engine.getGameWorld(), this.engine::cellHighlight, this.engine::roundsBefore);
    private final FakeLoop loop = new FakeLoop();
    private WaveSession session;
    private int time;

    /** The loop as {@link LevelLifecycle} stops it: a later stop takes the place of one still on its way. */
    private static final class FakeLoop {

        private boolean running;
        private Runnable stopped = () -> { };

        private void stop(Supplier<Optional<String>> rebuild, Consumer<Optional<String>> then) {
            this.running = false;
            this.stopped = () -> {
                Optional<String> problem = rebuild.get();
                this.running = true;
                then.accept(problem);
            };
        }

        private void comeToAStop() {
            Runnable next = this.stopped;
            this.stopped = () -> { };
            next.run();
        }
    }

    private static LevelDefinition level(LevelWaves written) {
        return LevelFixtures.levelWith(written.rounds(), written.startingCredits()).withCustomEnemies(List.of(GRUB)).withStartingLives(4);
    }

    @BeforeEach
    void aGameOfThreeRounds() throws IOException {
        this.file = this.folder.resolve("test.waves");
        this.rounds = this.folder.resolve("rounds");
        Files.writeString(this.file, TEXT);
        this.session = this.newSession();
        this.start(true);
    }

    private WaveSession newSession() {
        LevelWaveFiles files = WaveFileFixtures.filesIn(this.folder, "test", WaveSessionTest::level);
        return new WaveSession(this.engine, this.devControls, files, new RoundNotebook(this.rounds),
                new WaveSession.Loop(() -> this.loop.running, this.loop::stop, this.loop::stop));
    }

    private void start(boolean dev) {
        this.session.setDev(dev);
        assertThat(this.session.open(LEVEL)).isEmpty();
        this.session.load();
        this.loop.running = true;
    }

    private void frame() {
        this.devControls.runPending();
        this.session.doFrame();
        this.session.pulse();
    }

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.time++;
            this.engine.doTick(this.time);
            this.frame();
        }
    }

    private void send() {
        this.session.sendRound();
        this.tick(1);
        assertThat(this.engine.isWaveReady()).isFalse();
    }

    private void clearWithNoLeak() {
        for (int i = 0; i < 5_000 && !this.engine.isWaveReady(); i++) {
            for (EnemyMob mob : this.engine.getGameWorld().enemies().getEnemies()) {
                mob.doDamage(Damage.lethal(DamageType.PHYSICAL));
            }
            this.tick(1);
        }
        assertThat(this.engine.isWaveReady()).isTrue();
    }

    private int enemiesOut() {
        return this.engine.getGameWorld().enemies().getEnemies().length;
    }

    /** Beside the lane, which it reaches. */
    private Tower build(int cellX) {
        this.engine.startPlacing(TowerFactory.Type.SNIPER, 0f);
        return this.engine.mouseClicked(BoardFixtures.cellCenter(cellX), BoardFixtures.cellCenter(0)).orElseThrow();
    }

    private void selectFirstEnemy() {
        EnemyMob mob = this.engine.getGameWorld().enemies().getEnemies()[0];
        this.engine.requestEnemySelectionAt((int) mob.getX(), (int) mob.getY());
        this.tick(1);
    }

    private void play() {
        this.send();
        this.clearWithNoLeak();
        this.tick(1);
    }

    private void edit(int round, RoundDefinition to) {
        this.session.applyRound(round, to);
        this.loop.comeToAStop();
    }

    private void goBack(int round) {
        this.session.goBack(round);
        this.loop.comeToAStop();
    }

    private void spend(int credits) {
        this.engine.getGameWorld().economy().apply(EconomyDelta.credits(-credits));
    }

    private void closeAndStartTheProgramAgain() {
        this.session.close();
        this.session = this.newSession();
        this.start(true);
    }

    /** Whether round {@code round} shows what it was sent with, and going back to it, as of a game written otherwise. */
    private boolean isSentStale(int round) {
        assertThat(this.row(round).kept().goBack().stale()).isEqualTo(this.row(round).kept().unspent().orElseThrow().stale());
        return this.row(round).kept().goBack().stale();
    }

    private boolean isResultStale(int round) {
        return this.row(round).kept().result().orElseThrow().stale();
    }

    private int credits() {
        return this.engine.getGameWorld().economy().getCredits();
    }

    private Row row(int round) {
        return this.session.sheet().table().rows().get(round - 1);
    }

    private WaveSheet.Note note() {
        return this.session.sheet().stage().note();
    }

    @Test
    void withDevOffNothingIsKeptAndTheFileIsReadOnlyAsTheLevelStarts() throws IOException {
        this.start(false);
        this.send();
        this.clearWithNoLeak();
        Files.writeString(this.file, TEXT.replace("2 grub", "3 grub"));

        this.session.restartRound();
        this.loop.comeToAStop();
        this.send();
        this.clearWithNoLeak();
        this.send();
        int asStarted = this.enemiesOut();
        this.start(false);
        this.send();
        this.clearWithNoLeak();
        this.send();

        assertThat(asStarted).isEqualTo(2);
        assertThat(this.enemiesOut()).isEqualTo(3);
        assertThat(this.session.sheet()).isSameAs(WaveSheet.none());
        assertThat(this.devControls.cheatsOn()).isEmpty();
        assertThat(this.rounds).doesNotExist();
    }

    @Test
    void devTurnedOnWithARoundOutMeasuresTheNextOnesAndSaysNobodyKnowsWhatTheyFollow() {
        this.start(false);
        this.send();

        this.session.setDev(true);
        WaveSheet.Note said = this.note();
        this.clearWithNoLeak();
        this.play();

        assertThat(said.text()).contains("Round 1 is not measured");
        assertThat(this.row(1).kept().result()).isEmpty();
        assertThat(this.row(2).kept().result()).isPresent();
        assertThat(this.isSentStale(2)).isTrue();
    }

    @Test
    void devTurnedOnBeforeTheFirstRoundIsSentKnowsTheWholeGame() {
        this.start(false);

        this.session.setDev(true);
        this.play();

        assertThat(this.isSentStale(1)).isFalse();
        assertThat(this.isResultStale(1)).isFalse();
    }

    @Test
    void devTurnedOffInALevelWritesWhatIsTypedAndEndsEveryCheat() throws IOException {
        this.devControls.setInfiniteLives(true);
        this.session.typed(2, THREE_GRUBS);

        this.session.setDev(false);

        assertThat(Files.readString(this.file)).contains("3 grub");
        assertThat(this.devControls.cheatsOn()).isEmpty();
        assertThat(this.engine.getGameWorld().economy().refundsInFull()).isFalse();
    }

    @Test
    void devTurnedOffInALevelAnswersWhatWasTypedIfItCannotBeWritten() throws IOException {
        this.session.typed(2, RoundDefinition.of("3 nobody"));

        Optional<String> lost = this.session.setDev(false);

        assertThat(lost.orElseThrow()).contains("Round 2", "3 nobody");
        assertThat(Files.readString(this.file)).isEqualTo(TEXT);
    }

    @Test
    void twoEditsInABreakAreBothWrittenAndPlayedThoughTheRoundIsSentBeforeTheLoopStopped() throws IOException {
        this.session.applyRound(1, THREE_GRUBS.paying(FIRST_PAYS));
        this.session.applyRound(2, RoundDefinition.of("4 grub"));
        this.session.sendRound();
        boolean sentTooEarly = !this.engine.isWaveReady();

        this.loop.comeToAStop();
        this.tick(1);
        int first = this.enemiesOut();
        this.clearWithNoLeak();
        this.send();

        assertThat(sentTooEarly).isFalse();
        assertThat(first).isEqualTo(3);
        assertThat(this.enemiesOut()).isEqualTo(4);
        assertThat(Files.readString(this.file)).isEqualTo(TEXT.replace("2 grub", "4 grub").replace("0\ngrub", "0\n3 grub"));
    }

    @Test
    void anEditWhileARoundIsOutIsWrittenAtOnceAndPlayedOnceTheRoundHasPaidWhatItWasSentWith() throws IOException {
        this.send();

        this.session.applyRound(1, RoundDefinition.of("grub").paying(50));
        this.session.applyRound(2, THREE_GRUBS);
        boolean stoppedForIt = !this.loop.running;
        boolean waits = this.session.sheet().stage().edits().waiting();
        this.clearWithNoLeak();
        this.loop.comeToAStop();
        this.send();

        assertThat(Files.readString(this.file)).contains("pays 50", "3 grub");
        assertThat(stoppedForIt).isFalse();
        assertThat(waits).isTrue();
        assertThat(this.credits()).isEqualTo(CREDITS + FIRST_PAYS);
        assertThat(this.enemiesOut()).isEqualTo(3);
        assertThat(this.session.sheet().stage().edits().waiting()).isFalse();
    }

    @Test
    void anEditWhileARoundIsOutIsPlayedByTheRoundPutBack() {
        this.send();
        this.session.applyRound(1, THREE_GRUBS.paying(FIRST_PAYS));

        this.session.restartRound();
        this.loop.comeToAStop();
        this.send();

        assertThat(this.enemiesOut()).isEqualTo(3);
    }

    @Test
    void anEditDoesNotWriteOverWhatAnEditorMadeOfTheRoundSinceTheTypingBegan() throws IOException {
        this.session.typed(2, RoundDefinition.of("3 gru"));
        String elsewhere = TEXT.replace("2 grub", "4 grub");
        Files.writeString(this.file, elsewhere);

        this.session.applyRound(2, THREE_GRUBS);
        WaveSheet.Note said = this.note();
        this.loop.comeToAStop();
        this.send();
        this.clearWithNoLeak();
        this.send();

        assertThat(Files.readString(this.file)).isEqualTo(elsewhere);
        assertThat(this.enemiesOut()).isEqualTo(4);
        assertThat(said.problem()).isTrue();
        assertThat(said.text()).contains("Round 2");
        assertThat(said.whole()).contains("3 grub");
    }

    @Test
    void anEditOfAFileThatHasAnotherNumberOfRoundsByNowIsRefused() throws IOException {
        this.session.typed(2, THREE_GRUBS);
        Files.writeString(this.file, TEXT + "round\ngrub\n");

        this.session.settle();

        assertThat(this.note().problem()).isTrue();
        assertThat(this.note().text()).contains("Round 2", "4 rounds");
        assertThat(Files.readString(this.file)).isEqualTo(TEXT + "round\ngrub\n");
        assertThat(this.session.sheet().table().rows()).hasSize(3);
    }

    @Test
    void aFaultyEditChangesNothingAndStaysOpenUntilItIsMended() throws IOException {
        boolean settled = this.session.applyRound(2, RoundDefinition.of("3 nobody"));
        String unchanged = Files.readString(this.file);
        boolean problem = this.note().problem();
        this.session.typed(2, THREE_GRUBS);

        this.session.settle();

        assertThat(settled).isFalse();
        assertThat(unchanged).isEqualTo(TEXT);
        assertThat(problem).isTrue();
        assertThat(Files.readString(this.file)).isEqualTo(TEXT.replace("2 grub", "3 grub"));
    }

    @Test
    void aNumberOnTheLastRoundIsAFaultLikeAnyOther() throws IOException {
        boolean settled = this.session.applyRound(3, RoundDefinition.of("grub").paying(5));

        assertThat(settled).isFalse();
        assertThat(this.note().problem()).isTrue();
        assertThat(Files.readString(this.file)).isEqualTo(TEXT);
    }

    @Test
    void leavingTheLevelWritesAnOpenEditAndTellsOfOneThatCannotBe() throws IOException {
        this.session.typed(2, THREE_GRUBS);
        Optional<String> nothingLost = this.session.close();
        String written = Files.readString(this.file);
        this.start(true);
        this.session.typed(1, RoundDefinition.of("5 grub nobody").paying(33));

        Optional<String> lost = this.session.close();

        assertThat(nothingLost).isEmpty();
        assertThat(written).isEqualTo(TEXT.replace("2 grub", "3 grub"));
        assertThat(Files.readString(this.file)).isEqualTo(written);
        assertThat(lost.orElseThrow()).contains("Round 1", "5 grub nobody", "33");
    }

    @Test
    void aLevelWhoseFileIsFaultyDoesNotStartAndTheGameInPlayGoesOn() throws IOException {
        Files.writeString(this.file, TEXT.replace("2 grub", "2 nobody"));

        Optional<String> problem = this.session.open(LEVEL);
        this.send();

        assertThat(problem.orElseThrow()).contains("nobody");
        assertThat(this.enemiesOut()).isEqualTo(1);
    }

    @Test
    void undoingPutsBackWhatTheFileSaidAsTheLevelWasFirstRead() throws IOException {
        this.session.applyRound(2, THREE_GRUBS);
        this.loop.comeToAStop();
        this.start(true);
        boolean edited = this.row(2).edited();

        this.session.undo(2);

        assertThat(edited).isTrue();
        assertThat(this.row(2).edited()).isFalse();
        assertThat(Files.readString(this.file)).isEqualTo(TEXT);
    }

    @Test
    void goingBackKeepsTheBreakLeftAndPutsBackTheGameThatWasSentThoughTheProgramWasClosedMeanwhile() {
        this.send();
        this.clearWithNoLeak();
        this.engine.getGameWorld().economy().apply(EconomyDelta.credits(-15));
        this.session.typed(1, THREE_GRUBS.paying(FIRST_PAYS));

        this.session.goBack(1);
        this.loop.comeToAStop();
        int atTheFirst = this.credits();
        this.session.close();
        this.session = this.newSession();
        this.start(true);
        this.session.goBack(2);
        this.loop.comeToAStop();

        assertThat(atTheFirst).isEqualTo(CREDITS);
        assertThat(this.credits()).isEqualTo(CREDITS + FIRST_PAYS - 15);
        assertThat(this.session.sheet().stage().round()).isEqualTo(2);
        assertThat(this.row(2).kept().unspent()).contains(new Unspent(CREDITS + FIRST_PAYS - 15, true));
        assertThat(this.row(1).kept().unspent()).contains(new Unspent(CREDITS, false));
        assertThat(this.row(1).kept().result()).contains(new Result(this.row(1).kept().result().orElseThrow().closest(), 0, true));
        assertThat(this.row(3).kept().goBack().possible()).isFalse();
    }

    @Test
    void aRoundSentAfterAnEarlierOneWasEditedIsOfTheRoundsPlayedUntilTheEditIsUndone() {
        this.play();
        this.edit(1, THREE_GRUBS);
        this.play();
        List<Boolean> played = List.of(this.isSentStale(2), this.isResultStale(2));
        this.session.restartRound();
        this.loop.comeToAStop();
        this.play();
        List<Boolean> playedAgain = List.of(this.isSentStale(2), this.isResultStale(2));
        this.closeAndStartTheProgramAgain();
        List<Boolean> afterwards = List.of(this.isSentStale(2), this.isResultStale(2));

        this.edit(1, RoundDefinition.of("grub").paying(FIRST_PAYS));

        assertThat(played).containsOnly(true);
        assertThat(playedAgain).containsOnly(true);
        assertThat(afterwards).containsOnly(true);
        assertThat(this.isSentStale(2)).isFalse();
        assertThat(this.isResultStale(2)).isFalse();
    }

    @Test
    void aGamePutBackGoesByWhatItWasPlayedWithSoItsNextBreakAndRoundDoToo() {
        this.play();
        this.play();
        this.edit(1, THREE_GRUBS);
        this.goBack(2);
        this.spend(3);

        this.goBack(1);
        boolean breakLeft = this.isSentStale(2);
        this.goBack(2);
        this.play();

        assertThat(breakLeft).isTrue();
        assertThat(this.row(2).kept().goBack().why()).isNotEmpty();
        assertThat(this.isSentStale(2)).isTrue();
        assertThat(this.isResultStale(2)).isTrue();
        assertThat(this.isSentStale(1)).isFalse();
    }

    /** The break left is kept in the place of the state gone back to: each keeps what it goes by. */
    @Test
    void goingBackToAnEarlierPlayOfTheRoundThatWaitsIsOfThatPlaysRounds() {
        this.play();
        this.send();
        this.edit(1, THREE_GRUBS);
        this.goBack(1);
        this.play();
        this.spend(3);

        this.goBack(2);
        boolean breakLeft = this.isSentStale(2);
        this.send();

        assertThat(breakLeft).isFalse();
        assertThat(this.isSentStale(2)).isTrue();
    }

    @Test
    void aGamePlayedFromAnEditedRoundOnOrJumpedPastItIsOfTheRoundsAsWritten() {
        this.play();
        this.edit(1, THREE_GRUBS);
        this.goBack(1);
        this.play();
        this.play();
        boolean playedOn = this.isSentStale(2) || this.isResultStale(2);
        this.goBack(2);
        this.edit(1, RoundDefinition.of("2 grub"));

        this.session.jumpTo(3);
        this.loop.comeToAStop();
        this.send();

        assertThat(playedOn).isFalse();
        assertThat(this.isSentStale(2)).isTrue();
        assertThat(this.isSentStale(3)).isFalse();
    }

    @Test
    void aGameStartedWithOtherCreditsIsNotOfTheRoundsAsWritten() {
        this.session.applyStartingCredits(CREDITS + 25);
        this.loop.comeToAStop();
        this.play();
        this.session.jumpTo(3);
        this.loop.comeToAStop();
        this.send();

        assertThat(this.isSentStale(1)).isTrue();
        assertThat(this.isResultStale(1)).isTrue();
        assertThat(this.isSentStale(3)).isTrue();
    }

    @Test
    void aStateWhoseLineIsLostIsOfNoKnownGameAndSoIsWhatIsPlayedFromIt() throws IOException {
        this.play();
        this.play();
        this.session.close();
        Files.delete(this.rounds.resolve("test").resolve("log.txt"));
        this.session = this.newSession();
        this.start(true);

        this.goBack(2);
        this.play();

        assertThat(this.isSentStale(2)).isTrue();
        assertThat(this.isResultStale(2)).isTrue();
    }

    /** The second round has no number: what it pays is known from a play alone. */
    @Test
    void aResultStaysButIsOfAnEarlierPlayFromWhenTheRoundIsSentAgainUntilItIsOver() {
        this.play();
        this.play();
        Result first = this.row(2).kept().result().orElseThrow();
        this.goBack(2);
        this.spend(3);
        boolean beforeItIsSent = this.isResultStale(2);
        this.send();
        boolean whileItIsOut = this.isResultStale(2);

        this.session.restartRound();
        this.loop.comeToAStop();
        this.closeAndStartTheProgramAgain();
        Row givenUp = this.row(2);
        this.goBack(2);
        this.play();

        assertThat(first.stale()).isFalse();
        assertThat(beforeItIsSent).isFalse();
        assertThat(whileItIsOut).isTrue();
        assertThat(givenUp.kept().unspent()).contains(new Unspent(CREDITS + FIRST_PAYS - 3, false));
        assertThat(givenUp.kept().result()).contains(new Result(first.closest(), first.leaks(), true));
        assertThat(givenUp.pays()).isEqualTo(new RoundMoney(2 * GRUB.price(), false));
        assertThat(this.isResultStale(2)).isFalse();
    }

    /** The field loses the focus to the click, so the edit's stop is still on its way as the click is taken. */
    @Test
    void goingBackRightAfterAnEditDoesBoth() {
        this.send();
        this.clearWithNoLeak();
        this.session.applyRound(1, THREE_GRUBS.paying(FIRST_PAYS));

        this.session.goBack(1);
        this.loop.comeToAStop();
        this.send();

        assertThat(this.enemiesOut()).isEqualTo(3);
    }

    @Test
    void aRoundPutBackHasNoResultUntilItIsPlayedToItsEnd() {
        this.send();
        this.session.restartRound();
        this.loop.comeToAStop();
        this.tick(3);
        boolean measuredAsGivenUp = this.row(1).kept().result().isPresent();
        this.send();

        this.clearWithNoLeak();
        this.tick(1);

        assertThat(measuredAsGivenUp).isFalse();
        assertThat(this.row(1).kept().result().orElseThrow().leaks()).isZero();
        assertThat(this.row(1).pays().credits()).isEqualTo(FIRST_PAYS);
    }

    /** A lost game pauses itself: no tick comes after the one that lost it. */
    @Test
    void aLostRoundIsMeasuredThoughNoTickFollows() {
        this.session.applyRound(1, RoundDefinition.of("6 grub"));
        this.loop.comeToAStop();
        this.send();
        for (int i = 0; i < 5_000 && this.engine.outcome() == LevelOutcome.PLAYING; i++) {
            this.tick(1);
        }

        assertThat(this.engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(this.session.sheet().stage().mode()).isEqualTo(Mode.OVER);
        assertThat(this.row(1).kept().result().orElseThrow().furthest()).isEqualTo(1_000);
        assertThat(this.row(1).kept().result().orElseThrow().leaks()).isPositive();
    }

    private static Stream<Consumer<DevControls>> changesOfTheEnemies() {
        return Stream.of(dev -> dev.spawnWave("grub", Rank.GRUNT, 0), DevControls::killAll, DevControls::killSelectedEnemy,
                DevControls::clearAll, DevControls::removeSelectedEnemy, dev -> dev.setEnemyHealthPercent(50),
                DevControls::healSelectedEnemy, dev -> dev.applyEffectToEnemy(EffectKind.FREEZE, List.of(1f)),
                DevControls::clearEnemyEffects);
    }

    private static Stream<Consumer<DevControls>> changesOfATower() {
        return Stream.of(dev -> dev.grantXpToSelected(5), DevControls::readySelectedTowerAbilities,
                dev -> dev.grantToSelectedTower(TowerTerm.HASTE, List.of(5f, 50f)));
    }

    @ParameterizedTest
    @MethodSource("changesOfATower")
    void aRoundInWhichTheDevPanelGaveATowerSomethingIsNotMeasured(Consumer<DevControls> gift) {
        this.build(2);
        this.engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(0));
        this.play();
        this.send();
        gift.accept(this.devControls);
        this.clearWithNoLeak();
        this.tick(1);

        assertThat(this.row(1).kept().result()).isPresent();
        assertThat(this.row(2).kept().result()).isEmpty();
        assertThat(this.note().problem()).isTrue();
    }

    @ParameterizedTest
    @MethodSource("changesOfTheEnemies")
    void aRoundWhoseEnemiesTheDevPanelChangedIsNotMeasured(Consumer<DevControls> change) {
        this.send();
        this.tick(20);
        this.selectFirstEnemy();
        change.accept(this.devControls);
        this.tick(1);
        this.devControls.setEnemyHealthPercent(100);

        this.clearWithNoLeak();
        this.tick(1);

        assertThat(this.row(1).kept().result()).isEmpty();
        assertThat(this.note().problem()).isTrue();
    }

    @Test
    void aRoundSentWithOtherEnemyHealthIsNotMeasuredAndTheNextWithFullHealthIs() {
        this.devControls.setEnemyHealthPercent(50);
        this.send();
        this.clearWithNoLeak();
        this.tick(1);
        this.devControls.setEnemyHealthPercent(100);
        this.send();
        this.clearWithNoLeak();
        this.tick(1);

        assertThat(this.row(1).kept().result()).isEmpty();
        assertThat(this.row(2).kept().result()).isPresent();
        assertThat(this.row(2).pays()).isEqualTo(new RoundMoney(2 * GRUB.price(), false));
    }

    /** The first tick after the jump may send the round: what it is sent with must be right by then. */
    @Test
    void aJumpKeepsTheTowersAndHasTheMoneyAndTheXpOfTheRoundsBeforeOnItsFirstTick() throws IOException {
        Tower tower = this.build(2);
        this.session.typed(2, THREE_GRUBS);

        this.session.jumpTo(3);
        this.loop.comeToAStop();
        this.session.sendRound();
        this.time++;
        this.engine.doTick(this.time);
        GameSave sent = this.engine.checkpoint().orElseThrow();
        WaveSheet underWay = this.session.sheet();
        this.session.goBack(1);
        this.loop.comeToAStop();

        int threeGrubs = 3 * 7;
        assertThat(Files.readString(this.file)).isEqualTo(TEXT.replace("2 grub", "3 grub"));
        assertThat(sent.nextWave()).isEqualTo(3);
        assertThat(sent.economy().credits()).isEqualTo(CREDITS + FIRST_PAYS + threeGrubs - tower.cost());
        assertThat(sent.towers()).singleElement().satisfies(kept -> assertThat(kept.tally().xp()).isEqualTo(7 + threeGrubs));
        assertThat(underWay.money().difference()).isZero();
        assertThat(underWay.stage().round()).isEqualTo(3);
        assertThat(this.credits()).isEqualTo(CREDITS - tower.cost());
        assertThat(this.engine.getTowers()).hasSize(1);
    }

    /** Of the stock a round is sent with hangs how hard it is judged to be. */
    @ParameterizedTest
    @CsvSource({"false, 0, 2, 1", "false, 0, 3, 2", "true, 0, 2, 1", "true, 1, 3, 2"})
    void aJumpGivesACastOfMoraleForEachRoundSkippedTheOneOutToo(boolean isOut, int held, int to, int skipped) {
        if (isOut) {
            this.send();
        }
        this.engine.getGameWorld().spells().restore(List.of(), held, 0);

        this.session.jumpTo(to);
        this.loop.comeToAStop();
        this.send();

        assertThat(this.engine.checkpoint().orElseThrow().spells().stock()).isEqualTo(Math.min(MoraleSpell.MOST_STOCK, held + skipped));
    }

    @Test
    void aJumpOutOfARoundGivesItNoResultAndLeavesNoCashWhereTheTowersCostMoreThanThereCouldBe() {
        this.devControls.setFreeBuild(true);
        int inTowers = 0;
        for (int x = 0; x < 5; x++) {
            inTowers += this.build(x).cost();
        }
        this.send();

        this.session.jumpTo(2);
        this.loop.comeToAStop();
        this.tick(3);

        assertThat(inTowers).isGreaterThan(CREDITS + FIRST_PAYS);
        assertThat(this.credits()).isZero();
        assertThat(this.session.sheet().money().difference()).isEqualTo(inTowers - CREDITS - FIRST_PAYS);
        assertThat(this.enemiesOut()).isZero();
        assertThat(this.session.sheet().stage().mode()).isEqualTo(Mode.BREAK);
        assertThat(this.row(1).kept().result()).isEmpty();
    }

    @Test
    void theMoneyOfAGameWithNoLeakIsWhatItCouldHaveBeenInTheBreakAndWhileARoundIsOut() {
        this.send();
        this.clearWithNoLeak();
        WaveSheet inTheBreak = this.session.sheet();
        this.send();
        this.engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.lethal(DamageType.PHYSICAL));
        this.tick(1);
        WaveSheet underWay = this.session.sheet();

        assertThat(inTheBreak.money().could()).isEqualTo(CREDITS + FIRST_PAYS);
        assertThat(inTheBreak.money().difference()).isZero();
        assertThat(underWay.money().could()).isGreaterThan(inTheBreak.money().could());
        assertThat(underWay.money().difference()).isZero();
        assertThat(this.session.sheet()).isSameAs(underWay);
    }

    @Test
    void theMoneyCountsFromTheCreditsTheGameWasStartedWithUntilTheLevelStartsAnew() {
        this.session.applyStartingCredits(CREDITS + 25);
        WaveSheet edited = this.session.sheet();
        this.start(true);
        WaveSheet startedAnew = this.session.sheet();

        assertThat(edited.table().rows().getFirst().bank().credits()).isEqualTo(CREDITS + 25);
        assertThat(edited.money().could()).isEqualTo(CREDITS);
        assertThat(edited.money().difference()).isZero();
        assertThat(startedAnew.money().could()).isEqualTo(CREDITS + 25);
        assertThat(startedAnew.money().difference()).isZero();
    }
}
