package td.sound.mix;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import td.sound.scene.Ending;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightTheme;
import td.sound.scene.Rewind;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.WaveStage;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class MusicPlayerTest {

    private static final int BLOCK = SoundDesk.BLOCK_FRAMES;
    /** Of the music that has a way out, whose bar is one beat. */
    private static final int BLOCKS_A_BAR = 60 * 100 / 120;
    private static final Situation LED_OUT_OF = Situation.at(SoundPlace.STORM);
    private static final Situation CALM = Situation.at(SoundPlace.SIEGE);
    private static final Situation WAVE = CALM.withWave(WaveStage.RUNNING);
    private static final Situation WON_BY_THE_FIGHT = WAVE.withFight(Optional.of(Fight.of(FightTheme.MONOLITH, FightStage.OVER, 0)))
            .withEnding(Ending.WON);

    private final MusicSets sets = MusicSets.of(List.of(MusicSets.place(SoundPlace.SIEGE, MusicSet.of("set", 90, 3,
            MusicSet.in(MusicState.CALM, 1, MusicSet.stem("stem", 0)), MusicSet.in(MusicState.BACK, 1, MusicSet.stem("stem", -6))))),
            List.of(MusicSets.fight(FightTheme.MONOLITH, MusicSet.of("fight", 90, 3,
                    MusicSet.in(MusicState.FIGHT_OVER, 1, MusicSet.Stem.onceToItsEnd("end").at(0))))));
    private SoundBank bank = SoundBank.empty().with(Map.of("set.stem", List.of(new Sample(new short[BLOCK], 1)),
            "fight.end", List.of(new Sample(new short[Sample.FRAMES_PER_SECOND], 1))));
    private final SoundMixer mixer = new SoundMixer(BLOCK);
    private final SoundLog log = new SoundLog();
    private MusicPlayer player = new MusicPlayer(this.sets, this.mixer, new LoadedSamples(this.bank), this.log);
    private long frame;

    @BeforeEach
    void watchTheLog() {
        this.log.setWatched(true);
    }

    @ParameterizedTest
    @EnumSource(value = Ending.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
    void anotherGameAfterAnEndingIsCalmAtOnce(Ending ending) {
        this.follow(WAVE, 1);
        this.follow(WAVE.withEnding(ending), 1);

        this.follow(CALM, 1);

        assertThat(this.latestState()).isEqualTo(MusicState.CALM.id());
    }

    @Test
    void aStemWithoutASampleChangesNoState() {
        this.bank = SoundBank.empty();

        this.follow(WAVE, 1);
        this.follow(CALM, 1);
        this.follow(WAVE, 1);
        this.follow(Situation.menu(), 1);
        this.follow(CALM, 1);

        assertThat(this.states()).containsExactly(MusicState.BACK.id(), MusicState.CALM.id(), MusicState.BACK.id(), MusicState.SILENT.id(),
                MusicState.CALM.id());
    }

    static Stream<Situation> staysWithoutMusic() {
        return Stream.of(Situation.menu(), Situation.at(SoundPlace.ELSEWHERE));
    }

    @ParameterizedTest
    @MethodSource("staysWithoutMusic")
    void whatRingsOutUnderAnEndingIsLetGoAsItsLevelIsLeft(Situation without) {
        this.follow(WAVE, 1);
        this.follow(WON_BY_THE_FIGHT, 2);
        String afterTheEnding = this.latestState();
        List<SoundLog.Outcome> underTheEnding = this.outcomesOf("fight.end");

        this.follow(without, 1);

        assertThat(afterTheEnding).isEqualTo(MusicState.SILENT.id());
        assertThat(underTheEnding).containsExactly(SoundLog.Outcome.PLAYED);
        assertThat(this.outcomesOf("fight.end")).containsExactly(SoundLog.Outcome.PLAYED, SoundLog.Outcome.ENDED);
    }

    @Test
    void aHarderFightsMusicWaitsForTheEndOfTheTurnOfTimeThatLeadsToIt() {
        int blocks = 20;
        Situation harder = WAVE.withFight(Optional.of(Fight.of(FightTheme.MONOLITH, FightStage.STANDS, 1)));
        Situation turning = harder.withRewind(Optional.of(new Rewind(1, (double) blocks * BLOCK / Sample.FRAMES_PER_SECOND, true)));
        this.follow(WAVE, 1);

        this.follow(turning, blocks);
        String whileItTurns = this.latestState();
        this.follow(turning, 1);

        assertThat(whileItTurns).isEqualTo(MusicState.BACK.id());
        assertThat(this.latestState()).as("though the scenes still tell of the turn").isEqualTo(MusicState.HARDER.id());
    }

    @Test
    void aTurnOfTimeThatIsSkippedLetsTheMusicGoOnAtOnce() {
        Situation harder = WAVE.withFight(Optional.of(Fight.of(FightTheme.MONOLITH, FightStage.STANDS, 1)));
        this.follow(WAVE, 1);
        this.follow(harder.withRewind(Optional.of(new Rewind(1, 5, true))), 3);

        this.follow(harder, 1);

        assertThat(this.latestState()).isEqualTo(MusicState.HARDER.id());
    }

    @Test
    void aWayOutBeginsOnABarLineAndTheNextPlacesMusicItsBarsAfterThat() {
        int barsOut = 2;
        this.playWithWayOut(barsOut);

        this.follow(LED_OUT_OF, BLOCKS_A_BAR / 2);
        this.follow(CALM, 9 * BLOCKS_A_BAR);

        assertThat(this.log.entries()).filteredOn(entry -> !entry.name().startsWith("mus."))
                .extracting(SoundLog.Entry::name, SoundLog.Entry::outcome, entry -> entry.frame() / BLOCK / BLOCKS_A_BAR)
                .containsExactly(tuple("led.stem", SoundLog.Outcome.PLAYED, 0L),
                        tuple("led.stem", SoundLog.Outcome.ENDED, 1L), tuple("led.out", SoundLog.Outcome.PLAYED, 1L),
                        tuple("set.stem", SoundLog.Outcome.PLAYED, 1L + barsOut));
    }

    @Test
    void aPlaceComeBackToWhileItsMusicStillFadesIsLedOutOfAgain() {
        this.playWithWayOut(1);
        this.follow(LED_OUT_OF, BLOCKS_A_BAR / 2);
        this.follow(CALM, 2 * BLOCKS_A_BAR);

        this.follow(LED_OUT_OF, 1);
        this.follow(CALM, 2 * BLOCKS_A_BAR);

        assertThat(this.states()).containsExactly(MusicState.CALM.id(), MusicState.LEAVES.id(), MusicState.CALM.id(),
                MusicState.LEAVES.id(), MusicState.CALM.id());
    }

    @Test
    void aWayOutThatIsTakenBackIsWaitedForNoLonger() {
        this.playWithWayOut(4);
        this.follow(LED_OUT_OF, BLOCKS_A_BAR / 2);
        this.follow(CALM, BLOCKS_A_BAR);
        String onItsWay = this.latestState();

        this.follow(LED_OUT_OF, 1);

        assertThat(onItsWay).isEqualTo(MusicState.LEAVES.id());
        assertThat(this.latestState()).isEqualTo(MusicState.CALM.id());
    }

    @Test
    void aHarderFightIsLedOverToFromABarLineAndItsMusicBeginsItsBarsAfterThat() {
        int blocksABar = 60 * 100 / 120;
        int turn = 3;
        MusicSets led = MusicSets.of(List.of(), List.of(MusicSets.fight(FightTheme.MONOLITH, MusicSet.of("led", 120, 1,
                        MusicSet.in(MusicState.STANDS, 0.01, MusicSet.stem("first", 0)),
                        MusicSet.in(MusicState.HARDER, 0.01, MusicSet.stem("second", 0)))
                .withTurns(turn, 0.01, MusicSet.Stem.once("over").at(0), MusicSet.Stem.once("further").at(0))
                .withClock(MusicSet.Clock.OF_ITS_OWN))));
        SoundBank all = SoundBank.empty().with(Map.of("led.first", List.of(new Sample(new short[BLOCK], 1)),
                "led.second", List.of(new Sample(new short[BLOCK], 1)), "led.further", List.of(new Sample(new short[BLOCK], 1)),
                "led.over", List.of(new Sample(new short[turn * blocksABar * BLOCK], 1))));
        MusicPlayer leading = new MusicPlayer(led, this.mixer, new LoadedSamples(all), this.log);
        Situation begun = WAVE.withFight(Optional.of(Fight.of(FightTheme.MONOLITH, FightStage.STANDS, 0)));
        Situation harder = WAVE.withFight(Optional.of(Fight.of(FightTheme.MONOLITH, FightStage.STANDS, 1)));

        // An intro of no bars is over with the block it begins in, so the fight's clock starts one block late.
        for (int block = 0; block < 10 * blocksABar; block++) {
            leading.follow(block < blocksABar * 3 / 2 ? begun : harder, all, (long) block * BLOCK);
            this.mixer.mix(new byte[SoundDesk.BLOCK_BYTES]);
        }
        this.log.publish();

        assertThat(this.log.entries()).filteredOn(entry -> !entry.name().startsWith("mus.") && entry.outcome() == SoundLog.Outcome.PLAYED)
                .extracting(SoundLog.Entry::name, entry -> entry.frame() / BLOCK / blocksABar)
                .containsExactly(tuple("led.first", 0L), tuple("led.over", 2L), tuple("led.second", 2L + turn));
    }

    /** From {@link #LED_OUT_OF} to {@link #CALM} in {@code barsOut}, and what is led out of fades for two of its bars. */
    private void playWithWayOut(int barsOut) {
        MusicSets led = MusicSets.of(List.of(
                MusicSets.place(SoundPlace.STORM, MusicSet.of("led", 120, 1, MusicSet.in(MusicState.CALM, 1, MusicSet.stem("stem", 0)))
                        .withWayOut(barsOut, 1, MusicSet.Stem.onceIntoTheNext("out").at(0))),
                MusicSets.place(SoundPlace.SIEGE, MusicSet.of("set", 90, 3, MusicSet.in(MusicState.CALM, 1, MusicSet.stem("stem", 0))))), List.of());
        this.bank = this.bank.with(Map.of("led.stem", List.of(new Sample(new short[BLOCK], 1)),
                "led.out", List.of(new Sample(new short[Sample.FRAMES_PER_SECOND * 3], 1))));
        this.player = new MusicPlayer(led, this.mixer, new LoadedSamples(this.bank), this.log);
    }

    private void follow(Situation situation, int blocks) {
        for (int i = 0; i < blocks; i++) {
            this.player.follow(situation, this.bank, this.frame);
            this.mixer.mix(new byte[SoundDesk.BLOCK_BYTES]);
            this.frame += BLOCK;
        }
        this.log.publish();
    }

    private String latestState() {
        return this.states().getLast();
    }

    /** Those it went over to, in order. */
    private List<String> states() {
        return this.log.entries().stream().map(SoundLog.Entry::name).filter(name -> name.startsWith("mus.")).toList();
    }

    private List<SoundLog.Outcome> outcomesOf(String name) {
        return this.log.entries().stream().filter(entry -> entry.name().equals(name)).map(SoundLog.Entry::outcome).toList();
    }

    /** Has all it is asked for from the start. */
    private record LoadedSamples(SoundBank bank) implements SampleSource {

        @Override
        public void want(String name) {
            // It is there already.
        }

        @Override
        public void forget(Collection<String> names) {
            // All of it stays.
        }

        @Override
        public void reload() {
            // Nothing is read.
        }
    }
}
