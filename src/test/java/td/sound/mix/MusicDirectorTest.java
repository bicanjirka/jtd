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
    private static final int INTRO_BARS = 3;
    private static final int LONG_AGO = MusicDirector.CALM_AFTER;
    private static final Situation LEVEL = Situation.at(WITH_MUSIC);
    private static final Situation FIGHT = LEVEL.withWave(WaveStage.RUNNING)
            .withFight(Optional.of(new Fight(FightStage.STANDS, 0, Set.of(FightVoice.FIRST))));

    private final MusicDirector director = new MusicDirector(MusicSets.of(MusicSets.row(WITH_MUSIC,
            MusicSet.of("set", 90, 3, MusicSet.in(MusicState.CALM, 1, MusicSet.stem("stem", 0))),
            MusicSet.of("fight", 90, 3).withIntro(INTRO_BARS, 1, MusicSet.Stem.once("intro").at(0)))));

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

    @ParameterizedTest
    @CsvSource({
            "STANDS,     WON,  FIGHT_OVER",
            "COUNTS,     WON,  FIGHT_OVER",
            "HARDER,     WON,  FIGHT_OVER",
            "FIGHT_OVER, WON,  SILENT",
            "SILENT,     WON,  SILENT",
            "HARDER,     LOST, SILENT",
            "FIGHT_OVER, LOST, SILENT"})
    void aFightWhoseEndWinsTheLevelIsToldToBeOverBeforeTheSilence(MusicState last, Ending ending, MusicState next) {
        Situation over = LEVEL.withFight(Optional.of(new Fight(FightStage.OVER, 0, Set.of()))).withEnding(ending);

        assertThat(this.director.next(last, over, 0)).isEqualTo(new Change(next, 0));
    }

    @Test
    void whereNoMusicBelongsItIsSilent() {
        Change silence = new Change(MusicState.SILENT, 0);

        assertThat(this.director.next(MusicState.CALM, Situation.menu(), LONG_AGO)).isEqualTo(silence);
        assertThat(this.director.next(MusicState.BACK, Situation.at(WITHOUT).withWave(WaveStage.RUNNING), 0)).isEqualTo(silence);
    }

    @ParameterizedTest
    @CsvSource({
            "INTRO,      STANDS, 0, STANDS,     3",
            "STANDS,     STANDS, 0, STANDS,     0",
            "BACK,       HELD,   0, HELD,       0",
            "INTRO,      HELD,   0, HELD,       0",
            "STANDS,     HELD,   0, HELD,       0",
            "BACK,       COUNTS, 0, COUNTS,     0",
            "STANDS,     COUNTS, 0, COUNTS,     0",
            "HELD,       COUNTS, 0, COUNTS,     0",
            "COUNTS,     COUNTS, 0, COUNTS,     0",
            "BACK,       STANDS, 1, HARDER,     0",
            "INTRO,      STANDS, 1, HARDER,     0",
            "COUNTS,     STANDS, 1, HARDER,     0",
            "HARDER,     STANDS, 1, HARDER,     0",
            "HARDER,     STANDS, 2, HARDEST,    0",
            "BACK,       OVER,   0, FIGHT_OVER, 0",
            "INTRO,      OVER,   0, FIGHT_OVER, 0",
            "STANDS,     OVER,   0, FIGHT_OVER, 0",
            "COUNTS,     OVER,   0, FIGHT_OVER, 0",
            "HARDER,     OVER,   1, FIGHT_OVER, 0",
            "FIGHT_OVER, OVER,   1, FIGHT_OVER, 0"})
    void whereAFightStandsDecidesAndOnlyWhatFollowsItsIntroWaitsForABar(MusicState last, FightStage stage, int force,
                                                                       MusicState next, int bars) {
        Situation fought = LEVEL.withWave(WaveStage.RUNNING).withFight(Optional.of(new Fight(stage, force, Set.of(FightVoice.SECOND))));

        assertThat(this.director.next(last, fought, 0)).isEqualTo(new Change(next, bars));
    }

    @ParameterizedTest
    @EnumSource(value = MusicState.class, names = {"INTRO", "STANDS", "HELD", "COUNTS", "HARDER", "HARDEST", "FIGHT_OVER"})
    void aFightThatIsGoneLeavesTheMusicOfTheLevel(MusicState last) {
        assertThat(this.director.next(last, LEVEL, LONG_AGO - 1)).isEqualTo(new Change(MusicState.BACK, 0));
        assertThat(this.director.next(last, LEVEL, LONG_AGO)).isEqualTo(new Change(MusicState.CALM, 0));
    }

    @ParameterizedTest
    @CsvSource({"CALM, 1", "BACK, 1", "SILENT, 0"})
    void aFightBeginsOnTheNextBarLineOfTheMusicThatIsHeard(MusicState last, int bars) {
        assertThat(this.director.next(last, FIGHT, 0)).isEqualTo(new Change(MusicState.INTRO, bars));
    }
}
