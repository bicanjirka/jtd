package td.dev;

import td.wave.RoundDefinition;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * What a figure measured of a round hangs on, as a short hash kept beside it: the figure is of the level as it is written
 * now while the hash worked out now is the same. So nothing has to be marked as an edit is made, undone or typed in an
 * editor. The hash is the same in every run.
 */
public final class RoundBasis {

    private RoundBasis() {
    }

    /** What a game stands on before round {@code round}, counted from 1: the starting credits and every earlier round. */
    public static String before(int credits, List<RoundDefinition> rounds, int round) {
        return hash(credits + "\n" + rounds.subList(0, round - 1).stream().map(RoundBasis::text).collect(Collectors.joining()));
    }

    /** What a game stands on after round {@code round}: {@link #before} and the round itself. */
    public static String through(int credits, List<RoundDefinition> rounds, int round) {
        return before(credits, rounds, round + 1);
    }

    /** One round alone, whatever came before it. */
    public static String of(RoundDefinition round) {
        return hash(text(round));
    }

    /** A line for what it pays and one for each lane, which no script breaks. */
    private static String text(RoundDefinition round) {
        return round.pays().map(credits -> "pays " + credits).orElse("") + "\n"
                + round.lanes().stream().map(lane -> lane + "\n").collect(Collectors.joining());
    }

    private static String hash(String text) {
        return String.format(Locale.ROOT, "%08x", text.hashCode());
    }
}
