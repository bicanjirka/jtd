package td.dev;

import td.dev.WaveSheet.GoBack;
import td.dev.WaveSheet.Kept;
import td.dev.WaveSheet.OpenRound;
import td.dev.WaveSheet.Result;
import td.dev.WaveSheet.Row;
import td.dev.WaveSheet.Table;
import td.dev.WaveSheet.Unspent;
import td.save.RoundLog;
import td.save.RoundLog.Sent;
import td.wave.RoundDefinition;

import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/**
 * A level's starting credits and rounds as they are written, and what follows from them alone and from what was measured of
 * the rounds: what each pays, the bank before it, and whether a figure is of the rounds as they are now.
 *
 * @param worths what each round's scripted enemies are worth
 */
public record WrittenRounds(int startingCredits, List<RoundDefinition> rounds, List<Integer> worths) {

    private static final String OTHER_BEFORE = "Kept from a game with other earlier rounds or starting credits than are written now";
    private static final String UNKNOWN_BEFORE = "Kept from a game whose earlier rounds are not known";
    private static final String NO_LINE = "Its line in the log is missing, so which rounds came before it is not known";

    public WrittenRounds {
        rounds = List.copyOf(rounds);
        worths = List.copyOf(worths);
    }

    public int count() {
        return this.rounds.size();
    }

    /** What each round pays, going by its last play where its number does not say. */
    public List<RoundMoney> pays(RoundLog log) {
        return IntStream.rangeClosed(1, this.count()).mapToObj(round -> round == this.count() ? RoundMoney.none()
                : RoundMoney.of(this.rounds.get(round - 1), this.worths.get(round - 1), log.playedOf(round))).toList();
    }

    /**
     * The table of the rounds.
     *
     * @param first     the rounds as they were when the program started
     * @param whyNoBack why the game can't go back to a round, counted from 1; empty text where it can
     * @param open      the round opened, from 1
     */
    public Table table(List<RoundDefinition> first, RoundLog log, IntFunction<String> whyNoBack, int open) {
        List<RoundMoney> pays = this.pays(log);
        return new Table(IntStream.rangeClosed(1, this.count()).mapToObj(round -> Row.of(round,
                new RoundMoney(MoneyCheck.bank(this.startingCredits, pays, round), MoneyCheck.isBankEstimated(pays, round)),
                pays.get(round - 1), this.kept(round, log, whyNoBack.apply(round))).withBonus(this.split(round).bonus())
                .withEdited(this.isEdited(first, round))).toList(),
                Optional.of(new OpenRound(open, this.rounds.get(open - 1), this.split(open))));
    }

    /** What a game goes by that comes to round {@code round}, from 1, with all as it is written. */
    public String basisBefore(int round) {
        return RoundBasis.before(this.startingCredits, this.rounds, round);
    }

    /** How the number round {@code round}, from 1, is set to pay splits up; empty where it has none. */
    public Optional<RoundSplit> splitOfNumber(int round) {
        return this.rounds.get(round - 1).pays().map(_ -> this.split(round));
    }

    private boolean isEdited(List<RoundDefinition> first, int round) {
        return !first.get(round - 1).equals(this.rounds.get(round - 1));
    }

    private RoundSplit split(int round) {
        int worth = this.worths.get(round - 1);
        return round == this.count() ? RoundSplit.ofLast(worth) : RoundSplit.of(this.rounds.get(round - 1).pays(), worth);
    }

    private Kept kept(int round, RoundLog log, String whyNoBack) {
        String before = this.basisBefore(round);
        String through = RoundBasis.through(this.startingCredits, this.rounds, round);
        Optional<Unspent> unspent = log.sentOf(round).map(sent -> new Unspent(sent.unspent(), !sent.basis().equals(before)));
        return new Kept(unspent,
                log.playedOf(round).map(play -> new Result(play.closest(), play.leaks(), !play.basis().equals(through))),
                goBack(log.sentOf(round), before, whyNoBack));
    }

    private static GoBack goBack(Optional<Sent> kept, String before, String whyNot) {
        if (!whyNot.isEmpty()) {
            return new GoBack(false, false, whyNot);
        }
        if (kept.isEmpty()) {
            return new GoBack(true, true, NO_LINE);
        }
        String basis = kept.map(Sent::basis).orElse(RoundLog.UNKNOWN_BASIS);
        return basis.equals(before) ? new GoBack(true, false, "")
                : new GoBack(true, true, basis.equals(RoundLog.UNKNOWN_BASIS) ? UNKNOWN_BEFORE : OTHER_BEFORE);
    }
}
