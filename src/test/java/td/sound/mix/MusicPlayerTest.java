package td.sound.mix;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import td.board.GroundMotif;
import td.sound.scene.Ending;
import td.sound.scene.Situation;
import td.sound.scene.WaveStage;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class MusicPlayerTest {

    private static final int BLOCK = SoundDesk.BLOCK_FRAMES;
    private static final int WAIT_BLOCKS = MusicDirector.CALM_AFTER / BLOCK;
    private static final Situation CALM = Situation.at(GroundMotif.COMB);
    private static final Situation WAVE = CALM.withWave(WaveStage.RUNNING);

    private final MusicSets sets = MusicSets.of(MusicSets.row(GroundMotif.COMB, MusicSet.of("set", 90, 3,
            MusicSet.in(MusicState.CALM, 1, MusicSet.stem("stem", 0)), MusicSet.in(MusicState.BACK, 1, MusicSet.stem("stem", -6)))));
    private SoundBank bank = SoundBank.empty().with(Map.of("set.stem", List.of(new Sample(new short[BLOCK], 1))));
    private final SoundMixer mixer = new SoundMixer(BLOCK);
    private final SoundLog log = new SoundLog();
    private final MusicPlayer player = new MusicPlayer(this.sets, this.mixer, new LoadedSamples(this.bank), this.log);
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

    @ParameterizedTest
    @MethodSource("staysWithoutMusic")
    void aLevelAfterOneBlockWithoutMusicIsCalmAtOnce(Situation without) {
        this.follow(WAVE, 1);
        this.follow(without, 1);

        this.follow(CALM, 1);

        assertThat(this.latestState()).isEqualTo(MusicState.CALM.id());
    }

    static Stream<Situation> staysWithoutMusic() {
        return Stream.of(Situation.menu(), Situation.at(GroundMotif.PLATES));
    }

    @Test
    void anotherGameInAWavesCourseFindsTheMusicBackUntilTheWaitIsOver() {
        this.follow(WAVE, 1);

        this.follow(CALM, WAIT_BLOCKS);
        String inTheWait = this.latestState();
        this.follow(CALM, 1);

        assertThat(inTheWait).isEqualTo(MusicState.BACK.id());
        assertThat(this.latestState()).isEqualTo(MusicState.CALM.id());
    }

    @Test
    void aStemWithoutASampleChangesNoState() {
        this.bank = SoundBank.empty();

        this.follow(WAVE, 1);
        this.follow(CALM, WAIT_BLOCKS);
        List<String> inTheWait = this.states();
        this.follow(CALM, 1);
        this.follow(WAVE, 1);
        this.follow(Situation.menu(), 1);
        this.follow(CALM, 1);

        assertThat(inTheWait).containsExactly(MusicState.BACK.id());
        assertThat(this.states()).containsExactly(MusicState.BACK.id(), MusicState.CALM.id(), MusicState.BACK.id(), MusicState.SILENT.id(),
                MusicState.CALM.id());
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

    /** Has all it is asked for from the start. */
    private record LoadedSamples(SoundBank bank) implements SampleSource {

        @Override
        public void want(String name) {
            // It is there already.
        }

        @Override
        public void reload() {
            // Nothing is read.
        }
    }
}
