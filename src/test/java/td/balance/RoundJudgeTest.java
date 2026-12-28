package td.balance;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import td.balance.RoundJudge.RoundStanding;
import td.balance.RoundMeter.LanePower;
import td.balance.RoundMeter.RoundPower;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RoundJudgeTest {

    @Test
    void theTrendFollowsRoomsThatHalveEveryRound() {
        List<RoundPower> rounds = List.of(round(1, 100), round(2, 200), round(3, 400));

        RoundJudge.Trend trend = RoundJudge.Trend.through(rounds, new double[] {100, 100, 100});

        assertThat(trend.at(1)).isEqualTo(1.0, Offset.offset(1e-6));
        assertThat(trend.at(3)).isEqualTo(0.25, Offset.offset(1e-6));
    }

    @Test
    void aRoundWellUnderItsLevelsLineIsAGateAndOneFarOffItIsFlagged() {
        assertThat(RoundJudge.verdict(1.0)).isEqualTo(ReportPage.OK);
        assertThat(RoundJudge.verdict(0.85)).isEqualTo("gate");
        assertThat(RoundJudge.verdict(0.5)).startsWith("WARN");
        assertThat(RoundJudge.verdict(1.5)).startsWith("WARN");
    }

    @Test
    void aRoundsBankIsTheStartingCreditsAndWhatEarlierRoundsPaidAndItsXpWhatEachLaneEarnedBeforeIt() {
        RoundPower first = paying(1, 12, 3, 5, 7);
        RoundPower second = paying(2, 4, 1, 4, 0);

        List<RoundStanding> standings = RoundJudge.standings(50, 2, _ -> List.of(0, 1), List.of(first, second));

        assertThat(standings.get(0).bank()).isEqualTo(50);
        assertThat(standings.get(1).bank()).isEqualTo(50 + 12 + 3);
        assertThat(standings.get(0).xp()).containsExactly(0, 0);
        assertThat(standings.get(1).xp()).containsExactly(5, 7);
    }

    private static RoundPower round(int round, double need) {
        return new RoundPower(round, List.of(), 0, Map.of(), 0, 0, need);
    }

    /** Round {@code round}, paying {@code bounty} for its kills and {@code bonus} for a clear, its lanes' kills {@code lanes}. */
    private static RoundPower paying(int round, int bounty, int bonus, int... lanes) {
        List<LanePower> sent = Arrays.stream(lanes).mapToObj(pays -> new LanePower("", 1, pays)).toList();
        return new RoundPower(round, sent, lanes.length, Map.of(), bounty, bonus, 100);
    }
}
