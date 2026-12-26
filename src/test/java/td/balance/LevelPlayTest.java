package td.balance;

import org.junit.jupiter.api.Test;
import td.level.LevelDefinition;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.save.GameSave;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LevelPlayTest {

    private static final long SEED = 5L;

    private static final CornerSmoothing SMOOTHING = CornerSmoothing.arc(0.4, 10);

    /** Two crossing lanes of built-in enemies, Veteran Ghosts among them, on a board where the naive player builds. */
    private static BoardSurvey twoLanes() {
        LevelDefinition level = LevelDefinition.of("Two Lanes", 16, 11, List.of(
                PathDefinition.smoothed(List.of(new Point(-1, 2), new Point(13, 2), new Point(13, 5), new Point(2, 5),
                                new Point(2, 8), new Point(16, 8)), SMOOTHING),
                PathDefinition.smoothed(List.of(new Point(12, -1), new Point(12, 2), new Point(9, 10), new Point(7, 10),
                                new Point(3, 2), new Point(3, -1)), SMOOTHING)),
                List.of(
                    RoundDefinition.of(
                            "walker e walker e walker e walker e 4 walker e 3 knight",
                            "walker e walker e walker e 4 walker e 3 knight"),
                    RoundDefinition.of(
                            "5 walker e 4 walker e 2 knight",
                            "5 walker e 4 walker e 2 knight"),
                    RoundDefinition.of(
                            "soldier (knight e knight e knight e 4 walker e knight e knight)",
                            "soldier (knight e knight e knight e 4 walker e knight e knight)"),
                    RoundDefinition.of(
                            "soldier (runner e runner e runner e runner e 4 walker e 2 knight e runner)",
                            "soldier (runner e runner e runner e 4 walker e 2 knight e runner)"),
                    RoundDefinition.of(
                            "soldier (3 knight 2 e 3 walker 2 e 4 knight 2 e 4 walker)",
                            "soldier (3 knight 2 e 3 walker 2 e 4 knight 2 e 4 walker)"),
                    RoundDefinition.of(
                            "veteran (ghost e ghost e ghost e 3 knight e 3 walker e ghost)",
                            "veteran (ghost e ghost e ghost e 3 knight e 3 walker e ghost)"),
                    RoundDefinition.of(
                            "veteran (2 ghost 2 runner 2 knight 2 walker 2 e 2 ghost 2 runner 4 walker)",
                            "veteran (2 ghost 2 runner 2 knight 2 e 2 ghost 2 runner 4 walker)"),
                    RoundDefinition.of(
                            "elite (10 walker e 5 knight e 3 runner e ghost e 8 walker e 4 knight e 2 ghost)",
                            "elite (10 walker e 5 knight e ghost e 8 walker e 4 knight e ghost)")))
                .withStartingCredits(75)
                .withStartingLives(3);
        return BoardSurvey.of(level);
    }

    /** A round of one Walker against all the towers the credits buy, paying {@code pay} in all for a clean clear. */
    private static BoardSurvey oneCleanRound(int pay) {
        return BoardSurvey.of(LevelDefinition.of("One Round", 16, 11, List.of(
                PathDefinition.smoothed(List.of(new Point(-1, 5), new Point(16, 5)), SMOOTHING)),
                List.of(RoundDefinition.of("walker").paying(pay), RoundDefinition.of("e")))
                .withStartingCredits(2_000)
                .withStartingLives(3));
    }

    @Test
    void aCleanRoundRecordsItsClearBonusApartFromItsBounty() {
        PlayRecord play = LevelPlay.play(oneCleanRound(500), NaivePlayer.spec(), SEED, LevelPlay.Pacing.standard());

        PlayRecord.Income income = play.rounds().getFirst().economy().income();
        assertThat(income.clearBonus()).isPositive();
        assertThat(income.bounty() + income.clearBonus()).isEqualTo(500);
    }

    @Test
    void aSeededPlayRepeatsExactly() {
        BoardSurvey survey = twoLanes();

        PlayRecord first = LevelPlay.play(survey, NaivePlayer.spec(), SEED, LevelPlay.Pacing.standard());
        PlayRecord second = LevelPlay.play(survey, NaivePlayer.spec(), SEED, LevelPlay.Pacing.standard());

        assertThat(second).isEqualTo(first);
    }

    @Test
    void aPlayedBackScriptEndsTheSameAsThePlayItCameFrom() {
        BoardSurvey survey = twoLanes();
        PlayRecord played = LevelPlay.play(survey, NaivePlayer.spec(), SEED, LevelPlay.Pacing.standard());
        List<PlayRecord.TimedAction> script = played.actions().stream()
                .map(action -> PlayRecord.TimedAction.parse(action.toLine())).toList();

        PlayRecord replayed = LevelPlay.play(survey, ScriptedPlayer.spec("naive", script), SEED,
                LevelPlay.Pacing.standard());

        assertThat(replayed).isEqualTo(played);
    }

    @Test
    void aRoundPlayedFromTheSaveTheRoundBeforeLeftPlaysOnlyThatRoundWithTheSavedTowers() {
        BoardSurvey survey = twoLanes();
        Optional<GameSave> after = Optional.empty();
        for (int round = 1; round <= 4; round++) {
            after = LevelPlay.playRound(survey, NaivePlayer.spec(), SEED, LevelPlay.Pacing.standard(), after, round)
                    .after();
        }
        GameSave save = after.orElseThrow();

        PlayRecord fromSave = LevelPlay.playRound(survey, ScriptedPlayer.spec("idle", List.of()), SEED,
                LevelPlay.Pacing.standard(), Optional.of(save), 5).record();

        assertThat(save.towers()).isNotEmpty();
        assertThat(fromSave.rounds()).extracting(PlayRecord.Round::number).containsExactly(5);
        assertThat(fromSave.towers()).hasSameSizeAs(save.towers());
    }

    @Test
    void aRoundPlayedFromASaveCountsItsLeaksAgainstTheLevelsLives() {
        BoardSurvey survey = twoLanes();
        PlayerSpec idle = ScriptedPlayer.spec("idle", List.of());
        Optional<GameSave> after = LevelPlay.playRound(survey, idle, SEED, LevelPlay.Pacing.standard(),
                Optional.empty(), 1).after();

        PlayRecord second = LevelPlay.playRound(survey, idle, SEED, LevelPlay.Pacing.standard(), after, 2).record();

        assertThat(second.result().leaks()).isGreaterThan(survey.level().startingLives());
        assertThat(second.result().livesLost()).isEqualTo(survey.level().startingLives());
    }

    @Test
    void aRoundThatRunsTooLongIsGivenUpOnlyOnceNoLifeIsLeft() {
        LevelPlay.Pacing impatient = new LevelPlay.Pacing(60, 20, 200_000, 1);
        BoardSurvey losing = twoLanes();
        BoardSurvey holding = BoardSurvey.of(losing.level().withStartingLives(1_000));
        PlayerSpec idle = ScriptedPlayer.spec("idle", List.of());

        LevelPlay.Segment lost = LevelPlay.playRound(losing, idle, SEED, impatient, Optional.empty(), 1);
        LevelPlay.Segment held = LevelPlay.playRound(holding, idle, SEED, impatient, Optional.empty(), 1);

        assertThat(lost.isFinished()).isFalse();
        assertThat(lost.record().result().leaks()).isEqualTo(losing.level().startingLives());
        assertThat(held.isFinished()).isTrue();
    }

    @Test
    void theDamageItsRoundsRecordAddsUpToWhatItsTowersDealt() {
        PlayRecord played = LevelPlay.play(twoLanes(), NaivePlayer.spec(), SEED, LevelPlay.Pacing.standard());

        long byRound = played.rounds().stream().flatMap(round -> round.pressure().damage().values().stream())
                .mapToLong(Long::longValue).sum();
        long byTower = played.towers().stream().mapToLong(tower -> tower.score().damage()).sum();

        assertThat(byRound).isPositive().isEqualTo(byTower);
    }

    @Test
    void aPlayThatLeaksPastItsLivesIsLostButCountsEveryLeak() {
        BoardSurvey survey = twoLanes();

        PlayRecord idle = LevelPlay.play(survey, ScriptedPlayer.spec("idle", List.of()), SEED,
                LevelPlay.Pacing.standard());

        assertThat(idle.result().won()).isFalse();
        assertThat(idle.result().livesLost()).isEqualTo(survey.level().startingLives());
        assertThat(idle.result().leaks()).isEqualTo(idle.ends().size());
        assertThat(idle.rounds()).hasSize(idle.result().roundCount());
    }
}
