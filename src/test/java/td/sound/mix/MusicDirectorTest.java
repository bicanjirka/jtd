package td.sound.mix;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import td.board.GroundMotif;
import td.sound.mix.MusicDirector.Change;
import td.sound.scene.Ending;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightVoice;
import td.sound.scene.Situation;
import td.sound.scene.WaveStage;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MusicDirectorTest {

    private static final GroundMotif WITH_MUSIC = GroundMotif.COMB;
    private static final GroundMotif WITHOUT = GroundMotif.PLATES;
    private static final int LONG_AGO = MusicDirector.CALM_AFTER;
    private static final Situation LEVEL = Situation.at(WITH_MUSIC);
    private static final Situation FIGHT = LEVEL.withWave(WaveStage.RUNNING)
            .withFight(Optional.of(new Fight(FightStage.STANDS, 0, Set.of(FightVoice.FIRST))));

    private final MusicDirector director = new MusicDirector(MusicSets.of(MusicSets.row(WITH_MUSIC,
            MusicSet.of("set", 90, 3, MusicSet.in(MusicState.CALM, 1, MusicSet.stem("stem", 0))))));

    @ParameterizedTest
    @CsvSource({
            "SILENT, BUILDING, true, CALM",
            "CALM, BUILDING, true, CALM",
            "CALM, RUNNING, true, BACK",
            "SILENT, RUNNING, true, BACK",
            "BACK, RUNNING, false, BACK",
            "BACK, BUILDING, false, BACK",
            "BACK, BUILDING, true, CALM"})
    void theMusicIsBackInAWaveAndForAWhileAfterItAndEveryChangeIsAtOnce(MusicState last, WaveStage wave, boolean longCalm,
                                                                       MusicState next) {
        int sinceWave = longCalm ? LONG_AGO : LONG_AGO - 1;

        assertThat(this.director.next(last, LEVEL.withWave(wave), sinceWave)).isEqualTo(new Change(next, 0));
    }

    @ParameterizedTest
    @EnumSource(value = Ending.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
    void anEndingSilencesTheMusicAtOnceWhateverElseHolds(Ending ending) {
        Change silence = new Change(MusicState.SILENT, 0);

        assertThat(this.director.next(MusicState.CALM, LEVEL.withEnding(ending), LONG_AGO)).isEqualTo(silence);
        assertThat(this.director.next(MusicState.BACK, LEVEL.withWave(WaveStage.RUNNING).withEnding(ending), 0)).isEqualTo(silence);
        assertThat(this.director.next(MusicState.BACK, FIGHT.withEnding(ending), 0)).isEqualTo(silence);
    }

    @Test
    void whereNoMusicBelongsItIsSilent() {
        Change silence = new Change(MusicState.SILENT, 0);

        assertThat(this.director.next(MusicState.CALM, Situation.menu(), LONG_AGO)).isEqualTo(silence);
        assertThat(this.director.next(MusicState.BACK, Situation.at(WITHOUT).withWave(WaveStage.RUNNING), 0)).isEqualTo(silence);
    }

    @ParameterizedTest
    @CsvSource({"CALM, 1", "BACK, 1", "SILENT, 0"})
    void aFightBeginsOnTheNextBarLineOfTheMusicThatIsHeard(MusicState last, int bars) {
        assertThat(this.director.next(last, FIGHT, 0)).isEqualTo(new Change(MusicState.INTRO, bars));
    }
}
