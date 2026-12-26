package td.ui.hud;

import td.dev.RoundMoney;
import td.dev.WaveSheet.Kept;
import td.dev.WaveSheet.Result;
import td.dev.WaveSheet.Row;
import td.dev.WaveSheet.Unspent;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** What the table of a level's rounds says, a column at a time. Pure. */
final class RoundTableText {

    private static final String NOTHING = "–";
    private static final String ESTIMATE = "~";

    private RoundTableText() {
    }

    enum Column {
        ROUND("Round", "Click a round to read and edit it. The arrow stands at the round the game is at, a dot at one written"
                + " otherwise than when the game was started."),
        BANK("Bank", "The most a player can have before the round: the starting credits and what every earlier round pays with"
                + " no leak. ~ is an estimate."),
        PAYS("Pays", "What the round pays with no leak: its kills, and + what is added if nothing leaks. ~ is an estimate by its"
                + " scripts, until it is played with no leak."),
        UNSPENT("Unspent", "The cash left when the round was last sent. Dimmed: in a game with other earlier rounds or starting"
                + " credits than are written now."),
        CLOSEST("Closest", "How far along its lane the furthest enemy came in the last play, or how many leaked. Dimmed: this"
                + " round, an earlier one or the starting credits were others than are written now, or the round was sent again"
                + " since.");

        private final String title;
        private final String meaning;

        Column(String title, String meaning) {
            this.title = title;
            this.meaning = meaning;
        }

        String title() {
            return this.title;
        }

        String meaning() {
            return this.meaning;
        }
    }

    static String cell(Column column, Row row) {
        return switch (column) {
            case ROUND -> Integer.toString(row.round());
            case BANK -> money(row.bank());
            case PAYS -> pays(row);
            case UNSPENT -> row.kept().unspent().map(Unspent::credits).map(String::valueOf).orElse(NOTHING);
            case CLOSEST -> row.kept().result().map(RoundTableText::closest).orElse(NOTHING);
        };
    }

    /** Whether the figure is of a game before what it hangs on was changed. */
    static boolean isStale(Column column, Kept kept) {
        return switch (column) {
            case ROUND, BANK, PAYS -> false;
            case UNSPENT -> kept.unspent().filter(Unspent::stale).isPresent();
            case CLOSEST -> kept.result().filter(Result::stale).isPresent();
        };
    }

    /** How far the furthest enemy of each lane came, where there is more than one lane; empty where that says nothing more. */
    static List<String> laneByLane(Kept kept) {
        List<String> lanes = new ArrayList<>();
        kept.result().map(Result::closest).filter(closest -> closest.size() > 1).ifPresent(closest ->
                IntStream.range(0, closest.size()).forEach(lane -> lanes.add("Lane " + (lane + 1) + ": " + percent(closest.get(lane)))));
        return lanes;
    }

    static String money(RoundMoney money) {
        return (money.estimated() ? ESTIMATE : "") + money.credits();
    }

    private static String pays(Row row) {
        if (row.pays().equals(RoundMoney.none())) {
            return NOTHING;
        }
        return row.bonus() == 0 ? money(row.pays()) : row.pays().credits() - row.bonus() + "+" + row.bonus();
    }

    private static String closest(Result result) {
        return result.leaks() > 0 ? result.leaks() + " leaked" : percent(result.furthest());
    }

    private static String percent(int thousandths) {
        return thousandths / 10 + "%";
    }
}
