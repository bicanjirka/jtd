package td.balance;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PlayJudgeTest {

    /** A play of a level of {@code lives} lives whose rounds leaked {@code leaks} and spent {@code upgrades} of 100 on nodes. */
    private static PlayRecord play(int lives, int upgrades, int... leaks) {
        List<PlayRecord.Round> rounds = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < leaks.length; i++) {
            total += leaks[i];
            rounds.add(new PlayRecord.Round(i + 1, 100,
                    new PlayRecord.RoundEconomy(0, new PlayRecord.Income(0, 0),
                            new PlayRecord.Spending(100 - upgrades, upgrades, 0), leaks[i]),
                    new PlayRecord.RoundPressure(100, leaks[i], 1.0, Map.of())));
        }
        return new PlayRecord(new PlayRecord.Play("level", 1L, "player"),
                new PlayRecord.Result(lives, total, leaks.length, leaks.length), rounds,
                new PlayRecord.Log(List.of(), List.of(), List.of(), new PlayRecord.Watch(
                        new PlayRecord.EffectUse(0, Map.of(), Map.of()), Map.of(), List.of(), Map.of())));
    }

    @Test
    void aPlayerThatShouldClearFailsOnASingleLeakAndSaysWhere() {
        assertThat(PlayJudge.verdict(Contestant.Expect.CLEARS, play(3, 0, 0, 0, 0))).startsWith("ok");
        assertThat(PlayJudge.verdict(Contestant.Expect.CLEARS, play(3, 0, 0, 1, 0))).startsWith("FAIL").endsWith("round 2");
    }

    @Test
    void aPlayerThatShouldLoseIsRightOnlyOnceTheLivesAreGone() {
        assertThat(PlayJudge.verdict(Contestant.Expect.LOSES, play(3, 0, 1, 1, 1))).isEqualTo("ok: loses in round 3");
        assertThat(PlayJudge.verdict(Contestant.Expect.LOSES, play(3, 0, 0, 2, 0))).startsWith("WARN");
        assertThat(PlayJudge.verdict(Contestant.Expect.LOSES, play(3, 0, 0, 0, 0))).startsWith("BREACH");
    }

    @Test
    void aPlayThatBuysNoUpgradeIsWarnedOfAndOneThatBuysManyIsNot() {
        assertThat(PlayJudge.upgradeVerdict(play(3, 0, 0, 0, 0))).startsWith("WARN: no upgrade");
        assertThat(PlayJudge.upgradeVerdict(play(3, 60, 0, 0, 0))).startsWith("ok: upgrades take 60%");
    }

    /** A clean play of two rounds that spent {@code spent} before the first and had {@code unspent} idle at the last. */
    private static PlayRecord playLeaving(int spent, int unspent) {
        List<PlayRecord.Round> rounds = List.of(
                new PlayRecord.Round(1, 100, new PlayRecord.RoundEconomy(unspent, new PlayRecord.Income(0, 0),
                        new PlayRecord.Spending(spent, 0, 0), 0), new PlayRecord.RoundPressure(100, 0, 0.5, Map.of())),
                new PlayRecord.Round(2, 100, new PlayRecord.RoundEconomy(unspent, new PlayRecord.Income(500, 0),
                        new PlayRecord.Spending(0, 0, 0), 0), new PlayRecord.RoundPressure(100, 0, 0.5, Map.of())));
        return new PlayRecord(new PlayRecord.Play("level", 1L, "player"), new PlayRecord.Result(3, 0, 2, 2), rounds,
                new PlayRecord.Log(List.of(), List.of(), List.of(), new PlayRecord.Watch(
                        new PlayRecord.EffectUse(0, Map.of(), Map.of()), Map.of(), List.of(), Map.of())));
    }

    @Test
    void whatSitsIdleAsARoundStartsIsAShareOfEverythingPaidBeforeIt() {
        assertThat(PlayJudge.idleShare(playLeaving(300, 100), 2)).isEqualTo(0.25);
    }

    @Test
    void aLevelThatLeavesCreditsIdleBeforeItsLastRoundIsWarnedOfWhateverTheLastRoundPays() {
        assertThat(PlayJudge.slackVerdict(playLeaving(300, 100))).startsWith("WARN: 100 credits, 25%");
        assertThat(PlayJudge.slackVerdict(playLeaving(400, 0))).startsWith("ok");
    }
}
