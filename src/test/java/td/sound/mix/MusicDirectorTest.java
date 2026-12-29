package td.sound.mix;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import td.sound.mix.MusicDirector.Change;
import td.sound.scene.Ending;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightTheme;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.WaveStage;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class MusicDirectorTest {

    private static final SoundPlace WITH_MUSIC = SoundPlace.SIEGE;
    private static final SoundPlace WITHOUT = SoundPlace.ELSEWHERE;
    private static final FightTheme FIGHT_WITH_MUSIC = FightTheme.TWINS;
    private static final int INTRO_BARS = 3;
    private static final Situation LEVEL = Situation.at(WITH_MUSIC);
    private static final Situation FIGHT = LEVEL.withWave(WaveStage.RUNNING)
            .withFight(Optional.of(Fight.of(FIGHT_WITH_MUSIC, FightStage.STANDS, 0)));

    private static final MusicSet OF_THE_PLACE = MusicSet.of("set", 90, 3, MusicSet.in(MusicState.CALM, 1, MusicSet.stem("stem", 0)));

    private final MusicDirector director = led(MusicSet.of("fight", 90, 3).withIntro(INTRO_BARS, 1, MusicSet.Stem.once("intro").at(0)));

    @ParameterizedTest
    @CsvSource({
            "SILENT, BUILDING, CALM",
            "CALM, BUILDING, CALM",
            "CALM, RUNNING, BACK",
            "SILENT, RUNNING, BACK",
            "BACK, RUNNING, BACK",
            "BACK, BUILDING, CALM"})
    void theMusicIsBackForAsLongAsAWaveIsOutAndEveryChangeIsAtOnce(MusicState last, WaveStage wave, MusicState next) {
        assertThat(this.director.next(last, LEVEL.withWave(wave))).isEqualTo(new Change(next, 0));
    }

    @ParameterizedTest
    @EnumSource(value = Ending.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
    void anEndingSilencesTheMusicAtOnceWhateverElseHolds(Ending ending) {
        Change silence = new Change(MusicState.SILENT, 0);

        assertThat(this.director.next(MusicState.CALM, LEVEL.withEnding(ending))).isEqualTo(silence);
        assertThat(this.director.next(MusicState.BACK, LEVEL.withWave(WaveStage.RUNNING).withEnding(ending))).isEqualTo(silence);
        assertThat(this.director.next(MusicState.BACK, FIGHT.withEnding(ending))).isEqualTo(silence);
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
        Situation over = LEVEL.withFight(Optional.of(Fight.of(FIGHT_WITH_MUSIC, FightStage.OVER, 0))).withEnding(ending);

        assertThat(this.director.next(last, over)).isEqualTo(new Change(next, 0));
    }

    @Test
    void whereNoMusicBelongsItIsSilent() {
        Change silence = new Change(MusicState.SILENT, 0);

        assertThat(this.director.next(MusicState.CALM, Situation.menu())).isEqualTo(silence);
        assertThat(this.director.next(MusicState.BACK, Situation.at(WITHOUT).withWave(WaveStage.RUNNING))).isEqualTo(silence);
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
            "STANDS,     WITHDRAWN, 0, WITHDRAWN, 1",
            "WITHDRAWN,  STANDS, 0, STANDS,     1",
            "BACK,       OVER,   0, FIGHT_OVER, 0",
            "INTRO,      OVER,   0, FIGHT_OVER, 0",
            "STANDS,     OVER,   0, FIGHT_OVER, 0",
            "COUNTS,     OVER,   0, FIGHT_OVER, 0",
            "HARDER,     OVER,   1, FIGHT_OVER, 0",
            "FIGHT_OVER, OVER,   1, FIGHT_OVER, 0"})
    void whereAFightStandsDecidesAndOnlyWhatFollowsItsIntroWaitsForABar(MusicState last, FightStage stage, int force,
                                                                       MusicState next, int bars) {
        Situation fought = LEVEL.withWave(WaveStage.RUNNING).withFight(Optional.of(Fight.of(FIGHT_WITH_MUSIC, stage, force)));

        assertThat(this.director.next(last, fought)).isEqualTo(new Change(next, bars));
    }

    @ParameterizedTest
    @CsvSource({
            "STANDS,        1, TURNS_HARDER,  1",
            "INTRO,         1, TURNS_HARDER,  1",
            "BACK,          1, TURNS_HARDER,  0",
            "SILENT,        1, TURNS_HARDER,  0",
            "TURNS_HARDER,  1, HARDER,        4",
            "HARDER,        1, HARDER,        0",
            "HARDER,        2, TURNS_HARDEST, 1",
            "TURNS_HARDER,  2, TURNS_HARDEST, 1",
            "STANDS,        2, TURNS_HARDEST, 1",
            "BACK,          2, TURNS_HARDEST, 0",
            "TURNS_HARDEST, 2, HARDEST,       4",
            "HARDEST,       2, HARDEST,       0"})
    void whereTheMusicLeadsOverAFightGrowsHarderByATurnOfItsBars(MusicState last, int force, MusicState next, int bars) {
        MusicDirector leading = led(MusicSet.of("fight", 90, 3)
                .withTurns(4, 1, MusicSet.Stem.once("harder").at(0), MusicSet.Stem.once("hardest").at(0)));
        Situation fought = FIGHT.withFight(Optional.of(Fight.of(FIGHT_WITH_MUSIC, FightStage.STANDS, force)));

        assertThat(leading.next(last, fought)).isEqualTo(new Change(next, bars));
    }

    @ParameterizedTest
    @EnumSource(value = MusicState.class, names = {"INTRO", "STANDS", "HELD", "COUNTS", "HARDER", "HARDEST", "FIGHT_OVER"})
    void aFightThatIsGoneLeavesTheMusicOfTheLevel(MusicState last) {
        assertThat(this.director.next(last, LEVEL)).isEqualTo(new Change(MusicState.CALM, 0));
    }

    @Test
    void aFightHasItsMusicOnAGroundThatHasNone() {
        assertThat(this.director.next(MusicState.SILENT, Situation.at(WITHOUT).withFight(FIGHT.fight())))
                .isEqualTo(new Change(MusicState.INTRO, 0));
    }

    @Test
    void aFightWithoutMusicLeavesThatOfTheLevel() {
        Situation fought = FIGHT.withFight(Optional.of(Fight.of(FightTheme.KEEPER, FightStage.STANDS, 1)));

        assertThat(this.director.next(MusicState.CALM, fought)).isEqualTo(new Change(MusicState.BACK, 0));
    }

    @ParameterizedTest
    @CsvSource({"CALM, 1", "BACK, 1", "SILENT, 0"})
    void aFightBeginsOnTheNextBarLineOfTheMusicThatIsHeard(MusicState last, int bars) {
        assertThat(this.director.next(last, FIGHT)).isEqualTo(new Change(MusicState.INTRO, bars));
    }

    private static MusicDirector led(MusicSet fight) {
        return new MusicDirector(MusicSets.of(List.of(MusicSets.place(WITH_MUSIC, OF_THE_PLACE, FIGHT_WITH_MUSIC)),
                List.of(MusicSets.fight(FIGHT_WITH_MUSIC, fight))));
    }
}
