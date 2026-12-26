package td.dev;

import td.save.RoundLog;
import td.wave.RoundDefinition;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * What a figure measured of a round hangs on, as a short hash kept beside it: the figure is of the level as it is written
 * now while the hash worked out now is the same. So nothing has to be marked as an edit is made, undone or typed in an
 * editor. The hash is the same in every run.
 * <p>
 * A game goes by the starting credits it began with and each round it played, as that was when it was sent: {@link #after}
 * carries its hash on from round to round, whatever is written meanwhile.
 */
public final class RoundBasis {

    private static final Pattern HASH = Pattern.compile("[0-9a-f]{8}");

    private RoundBasis() {
    }

    /** What a game stands on before round {@code round}, counted from 1: the starting credits and every earlier round. */
    public static String before(int credits, List<RoundDefinition> rounds, int round) {
        String basis = hash(0, credits + "\n");
        for (RoundDefinition earlier : rounds.subList(0, round - 1)) {
            basis = after(basis, earlier);
        }
        return basis;
    }

    /**
     * What a game stands on that stood on {@code basis} and then played {@code round}; what is not known stays
     * {@link RoundLog#UNKNOWN_BASIS}.
     */
    public static String after(String basis, RoundDefinition round) {
        return HASH.matcher(basis).matches() ? hash(Integer.parseUnsignedInt(basis, 16), text(round)) : RoundLog.UNKNOWN_BASIS;
    }

    /** What a game stands on after round {@code round}: {@link #before} and the round itself. */
    public static String through(int credits, List<RoundDefinition> rounds, int round) {
        return before(credits, rounds, round + 1);
    }

    /** One round alone, whatever came before it. */
    public static String of(RoundDefinition round) {
        return hash(0, text(round));
    }

    /** A line for what it pays and one for each lane, which no script breaks. */
    private static String text(RoundDefinition round) {
        return round.pays().map(credits -> "pays " + credits).orElse("") + "\n"
                + round.lanes().stream().map(lane -> lane + "\n").collect(Collectors.joining());
    }

    /** {@link String#hashCode} of {@code text}, carried on from the one of the text before it. */
    private static String hash(int before, String text) {
        int hash = before;
        for (int at = 0; at < text.length(); at++) {
            hash = 31 * hash + text.charAt(at);
        }
        return String.format(Locale.ROOT, "%08x", hash);
    }
}
