package td.dev;

import org.junit.jupiter.api.Test;
import td.dev.WaveSheet.Row;
import td.save.RoundLog;
import td.save.RoundLog.Played;
import td.save.RoundLog.Sent;
import td.wave.RoundDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Four rounds, the first with a number; every figure of theirs is made up here. */
class WrittenRoundsTest {

    private static final RoundDefinition NUMBERED = RoundDefinition.of("a").paying(40);
    private static final RoundDefinition SECOND = RoundDefinition.of("b");
    private static final RoundDefinition THIRD = RoundDefinition.of("c");
    private static final RoundDefinition LAST = RoundDefinition.of("d");
    private static final WrittenRounds WRITTEN = new WrittenRounds(100, List.of(NUMBERED, SECOND, THIRD, LAST), List.of(25, 30, 35, 50));

    private static RoundLog played(int round, RoundDefinition as, int leaks, int killsPaid) {
        return RoundLog.none().withPlayed(round, new Played("aa", RoundBasis.of(as), List.of(500), leaks, killsPaid, 0));
    }

    private static List<RoundMoney> pays(RoundLog log) {
        return WRITTEN.pays(log);
    }

    @Test
    void aRoundPaysItsNumberTheLastNothingAndOneNeverPlayedWhatItsScriptsAreWorthAsAnEstimate() {
        assertThat(pays(RoundLog.none())).containsExactly(new RoundMoney(40, false), new RoundMoney(30, true),
                new RoundMoney(35, true), new RoundMoney(0, false));
    }

    @Test
    void aNumberHoldsWhateverTheRoundsKillsPaid() {
        assertThat(pays(played(1, NUMBERED, 0, 12)).getFirst()).isEqualTo(new RoundMoney(40, false));
    }

    @Test
    void aRoundPlayedWithNoLeakPaysWhatItsKillsPaid() {
        assertThat(pays(played(2, SECOND, 0, 44)).get(1)).isEqualTo(new RoundMoney(44, false));
    }

    @Test
    void aRoundThatLeakedPaysTheMoreOfItsWorthAndItsKillsAsAnEstimate() {
        assertThat(pays(played(2, SECOND, 1, 12)).get(1)).isEqualTo(new RoundMoney(30, true));
        assertThat(pays(played(2, SECOND, 1, 44)).get(1)).isEqualTo(new RoundMoney(44, true));
    }

    @Test
    void aRoundRewrittenSinceItWasPlayedPaysItsWorthAsAnEstimate() {
        assertThat(pays(played(2, THIRD, 0, 44)).get(1)).isEqualTo(new RoundMoney(30, true));
    }

    @Test
    void theBankIsTheStartingCreditsAndWhatEveryEarlierRoundPays() {
        List<Row> rows = WRITTEN.table(WRITTEN.rounds(), played(2, SECOND, 0, 44), _ -> "", 1).rows();

        assertThat(rows).extracting(Row::bank).containsExactly(new RoundMoney(100, false), new RoundMoney(140, false),
                new RoundMoney(184, false), new RoundMoney(219, true));
    }

    @Test
    void whatWasMeasuredIsStaleOnceAnEarlierRoundOrTheRoundItselfIsAnother() {
        RoundLog log = RoundLog.none();
        for (int round = 1; round <= WRITTEN.count(); round++) {
            log = log.withSent(round, new Sent(RoundBasis.before(100, WRITTEN.rounds(), round), 7)).withPlayed(round,
                    new Played(RoundBasis.through(100, WRITTEN.rounds(), round), RoundBasis.of(WRITTEN.rounds().get(round - 1)), List.of(500), 0, 9, 0));
        }
        WrittenRounds edited = new WrittenRounds(100, List.of(NUMBERED, SECOND.paying(60), THIRD, LAST), WRITTEN.worths());

        List<Row> rows = edited.table(WRITTEN.rounds(), log, _ -> "", 1).rows();

        assertThat(rows).extracting(row -> row.kept().unspent().orElseThrow().stale()).containsExactly(false, false, true, true);
        assertThat(rows).extracting(row -> row.kept().goBack().stale()).containsExactly(false, false, true, true);
        assertThat(rows).extracting(row -> row.kept().result().orElseThrow().stale()).containsExactly(false, true, true, true);
        assertThat(rows).extracting(Row::edited).containsExactly(false, true, false, false);
    }
}
