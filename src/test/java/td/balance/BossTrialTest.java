package td.balance;

import org.junit.jupiter.api.Test;
import td.enemy.Rank;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Which of the defences tried against a placed boss is taken, and what it came to. */
class BossTrialTest {

    private static final int LIVES = 3;

    @Test
    void aFightOfSeveralBodiesGetsAsFarAsTheFurthestOfThem() {
        List<PlayRecord.EnemyEnd> ends = List.of(killed(boss(), 0.3), killed(boss(), 0.7), killed(boss(), 0.5));

        double reach = BossTrial.reach(ends);

        assertThat(reach).isEqualTo(0.7);
    }

    @Test
    void aBossThatLeaksGetsFurtherThanOneKilledAtTheExitByTheHealthItKept() {
        List<PlayRecord.EnemyEnd> ends = List.of(killed(boss(), 0.99), leaked(boss(), 0.25));

        double reach = BossTrial.reach(ends);

        assertThat(reach).isEqualTo(1.25);
    }

    @Test
    void itsCompanyCountsForNothingHoweverFarItGets() {
        PlayRecord.Foe company = PlayRecord.Foe.of("company", Rank.CHAMPION, 100, 0);
        List<PlayRecord.EnemyEnd> ends = List.of(killed(boss(), 0.4), leaked(company, 1.0));

        double reach = BossTrial.reach(ends);

        assertThat(reach).isEqualTo(0.4);
    }

    @Test
    void aSpreeThatLosesNoLifeIsTakenBeforeOneThatStopsTheBossSoonerAndLetsItsCompanyBy() {
        LevelPlay.Segment holds = play(0, killed(boss(), 0.9));
        LevelPlay.Segment leaks = play(1, killed(boss(), 0.2));

        LevelPlay.Segment taken = Stream.of(leaks, holds).min(BossTrial.HOLDS_THEN_STOPS_SOONEST).orElseThrow();

        assertThat(taken).isSameAs(holds);
    }

    @Test
    void aFightStillRunningWhenThePlayEndsCountsAsALeakAtFullHealth() {
        assertThat(BossTrial.reach(List.of())).isEqualTo(BossTrial.reach(List.of(leaked(boss(), 1))));
    }

    @Test
    void aRoundStillRunningWhenThePlayEndsIsNotHeldThoughNothingLeaked() {
        LevelPlay.Segment unfinished = played(0, List.of());

        BossTrial.Outcome outcome = BossTrial.Outcome.of(List.of(play(0, killed(boss(), 0.5)), unfinished));

        assertThat(outcome.wins()).isFalse();
        assertThat(outcome.lost()).isEqualTo(LIVES);
    }

    private static LevelPlay.Segment play(int leaks, PlayRecord.EnemyEnd... ends) {
        PlayRecord.Round round = new PlayRecord.Round(1, 1,
                new PlayRecord.RoundEconomy(0, new PlayRecord.Income(0, 0), new PlayRecord.Spending(0, 0, 0), leaks),
                new PlayRecord.RoundPressure(0, leaks, 0, Map.of()));
        return played(leaks, List.of(round), ends);
    }

    private static LevelPlay.Segment played(int leaks, List<PlayRecord.Round> rounds, PlayRecord.EnemyEnd... ends) {
        return new LevelPlay.Segment(new PlayRecord(new PlayRecord.Play("level", 1, "player"),
                new PlayRecord.Result(LIVES, leaks, rounds.size(), 1), rounds,
                new PlayRecord.Log(List.of(ends), List.of(), List.of())), Optional.empty());
    }

    private static PlayRecord.Foe boss() {
        return PlayRecord.Foe.of("boss", Rank.BOSS, 1000, 0).asTheBoss();
    }

    private static PlayRecord.EnemyEnd killed(PlayRecord.Foe foe, double progress) {
        return new PlayRecord.EnemyEnd(foe, 1, false, new PlayRecord.Spot(0, 0, progress, 0));
    }

    private static PlayRecord.EnemyEnd leaked(PlayRecord.Foe foe, double healthLeft) {
        return new PlayRecord.EnemyEnd(foe, 1, true, new PlayRecord.Spot(0, 0, 1.0, healthLeft));
    }
}
