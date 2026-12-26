package td.save;

import td.save.RoundLog.Played;
import td.save.RoundLog.Sent;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A {@link RoundLog} as plain text, a line for how a round was sent and one for how it went:
 * <pre>
 * format 1
 * sent 7 basis 5d0c2a91 unspent 31
 * played 7 basis 77aa01b3 round 3c10fe52 closest 812 640 925 leaks 0 kills 108
 * </pre>
 * {@code closest} has a number for each lane. A play written by an older game ends in {@code bonus 90}, what the round paid
 * for no leak, which is read over. A text of another format, or with a line that says anything else, is refused whole, so
 * that no figure is taken for another.
 */
public final class RoundLogText {

    private static final String FORMAT = "format 1";
    private static final Pattern SENT = Pattern.compile("sent (\\d+) basis (\\w+) unspent (-?\\d+)");
    private static final Pattern PLAYED = Pattern.compile(
            "played (\\d+) basis (\\w+) round (\\w+) closest((?: \\d+)+) leaks (\\d+) kills (-?\\d+)(?: bonus \\d+)?");

    private RoundLogText() {
    }

    /** A log's text read: the log, or the problem that stops it. */
    public record Read(Optional<RoundLog> log, String problem) {

        private static Read faulty(String problem) {
            return new Read(Optional.empty(), problem);
        }
    }

    public static String write(RoundLog log) {
        Stream<String> rounds = Stream.concat(log.sent().keySet().stream(), log.played().keySet().stream()).distinct().sorted()
                .flatMap(round -> Stream.concat(log.sentOf(round).map(sent -> line(round, sent)).stream(),
                        log.playedOf(round).map(played -> line(round, played)).stream()));
        return Stream.concat(Stream.of(FORMAT), rounds).map(line -> line + "\n").collect(Collectors.joining());
    }

    private static String line(int round, Sent sent) {
        return "sent " + round + " basis " + sent.basis() + " unspent " + sent.unspent();
    }

    private static String line(int round, Played played) {
        return "played " + round + " basis " + played.basis() + " round " + played.round() + " closest "
                + played.closest().stream().map(String::valueOf).collect(Collectors.joining(" "))
                + " leaks " + played.leaks() + " kills " + played.killsPaid();
    }

    /** The log {@code text} describes, or what is wrong with it. */
    public static Read read(String text) {
        List<String> lines = text.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
        if (lines.isEmpty() || !lines.getFirst().equals(FORMAT)) {
            return Read.faulty("it is of another version of the game: it begins with '" + lines.stream().findFirst().orElse("")
                    + "', not '" + FORMAT + "'");
        }
        RoundLog log = RoundLog.none();
        for (String line : lines.subList(1, lines.size())) {
            Matcher sent = SENT.matcher(line);
            Matcher played = PLAYED.matcher(line);
            try {
                if (sent.matches() && log.sentOf(Integer.parseInt(sent.group(1))).isEmpty()) {
                    log = log.withSent(Integer.parseInt(sent.group(1)), new Sent(sent.group(2), Integer.parseInt(sent.group(3))));
                } else if (played.matches() && log.playedOf(Integer.parseInt(played.group(1))).isEmpty()) {
                    log = log.withPlayed(Integer.parseInt(played.group(1)), played(played));
                } else {
                    return Read.faulty("it can't be read at '" + line + "'");
                }
            } catch (NumberFormatException e) {
                return Read.faulty("it can't be read at '" + line + "'");
            }
        }
        return new Read(Optional.of(log), "");
    }

    private static Played played(Matcher line) {
        List<Integer> closest = Arrays.stream(line.group(4).strip().split(" ")).map(Integer::valueOf).toList();
        return Played.of(line.group(2), line.group(3), closest).withLeaks(Integer.parseInt(line.group(5)))
                .withPaid(Integer.parseInt(line.group(6)));
    }
}
