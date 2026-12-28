package td.level;

import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

/**
 * The text of a level's wave file, written and read by hand as much as by the game:
 * <pre>
 * # A comment, which may stand anywhere, as a blank line may.
 * credits 150
 *
 * # 1 - opening
 * round
 * 6 walker e 2 knight
 * 3 runner
 *
 * # 2
 * round pays 198
 * soldier (2 yeti e golem)
 * e
 * </pre>
 * The credits the level starts with come first, once. A round is a head line, with what the round pays in all where that is
 * set, then one wave script for each lane open in that round, in the lanes' order: a lane that is closed has no line. A
 * line that opens with the word {@code round} is always a head, so a round with a line too few is found where it stands;
 * no wave script opens with that word.
 * <p>
 * A change touches the text of its own lines alone: every other character stays, with the blanks round a changed line, its
 * line break and a byte order mark. What a script says is not looked at here: the level build knows the enemies.
 */
final class WaveFileText {

    private static final String CREDITS = "credits";
    private static final String ROUND = "round";
    private static final String PAYS = "pays";
    private static final String COMMENT = "#";
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final String A_NUMBER = "<n>, a whole number from 0 to " + RoundDefinition.MOST_PAY;

    private WaveFileText() {
    }

    /** What a text holds, or why it can't be read: {@code problem} names the round, or the line outside any. */
    record Read(Optional<LevelWaves> waves, String problem) {

        private static Read faulty(String problem) {
            return new Read(Optional.empty(), problem);
        }
    }

    /** A line that is neither blank nor a comment: its number from 1, and its text with where that begins and ends. */
    private record Line(int number, int from, int to, String text) {

        private List<String> words() {
            return List.of(this.text.split("\\s+"));
        }

        private boolean opensWith(String word) {
            return this.words().getFirst().equals(word);
        }

        /** The number after {@code words} on a line of nothing else. */
        private Optional<Integer> numberAfter(String... words) {
            List<String> all = this.words();
            return Optional.of(all.getLast())
                    .filter(_ -> all.subList(0, all.size() - 1).equals(List.of(words)))
                    .filter(last -> last.matches("[0-9]{1,7}")).map(Integer::valueOf)
                    .filter(number -> number <= RoundDefinition.MOST_PAY);
        }

        private String in(String text, String changed) {
            return text.substring(0, this.from) + changed.strip() + text.substring(this.to);
        }
    }

    private record Round(Line head, List<Line> lanes) {

        private Optional<Integer> pays() {
            return this.head.numberAfter(ROUND, PAYS);
        }

        private Optional<String> problem(int laneCount, boolean last) {
            if (this.pays().isEmpty() && !this.head.text().equals(ROUND)) {
                return Optional.of("'" + this.head.text() + "' is neither 'round' nor 'round pays " + A_NUMBER + "'");
            }
            if (this.lanes.size() != laneCount) {
                return Optional.of(this.lanes.size() + (this.lanes.size() == 1 ? " lane line for " : " lane lines for ")
                        + laneCount + (laneCount == 1 ? " lane" : " lanes"));
            }
            return this.pays().filter(_ -> last).map(_ -> "the last round pays nothing, so it takes no number");
        }

        private RoundDefinition definition() {
            return new RoundDefinition(this.lanes.stream().map(Line::text).toList(), this.pays());
        }
    }

    /** What {@code text} holds for a level that has {@code lanes} lanes open in each round, counted from 1. */
    static Read read(String text, IntUnaryOperator lanes) {
        List<Line> lines = lines(text);
        if (lines.isEmpty()) {
            return Read.faulty("it holds no line but comments; it begins with 'credits " + A_NUMBER + "'");
        }
        Line first = lines.getFirst();
        Optional<Integer> credits = first.numberAfter(CREDITS);
        if (credits.isEmpty()) {
            return Read.faulty("line " + first.number() + ": the first line is to be 'credits " + A_NUMBER + "', not '" + first.text() + "'");
        }
        if (lines.size() == 1) {
            return Read.faulty("it holds no round");
        }
        Line second = lines.get(1);
        if (!second.opensWith(ROUND)) {
            return Read.faulty("line " + second.number() + ": the first round is to begin with 'round', not '" + second.text() + "'");
        }
        List<Round> rounds = rounds(lines);
        return IntStream.range(0, rounds.size())
                .mapToObj(at -> rounds.get(at).problem(lanes.applyAsInt(at + 1), at == rounds.size() - 1)
                        .map(why -> "round " + (at + 1) + ": " + why))
                .flatMap(Optional::stream).findFirst().map(Read::faulty)
                .orElseGet(() -> new Read(credits.map(start -> new LevelWaves(start, rounds.stream().map(Round::definition).toList())), ""));
    }

    /**
     * {@code text}, which reads without a problem, with its round {@code round}, counted from 1, saying {@code to}. A script
     * that is no line of its own gives a text that does not read as {@code to}.
     */
    static String withRound(String text, int round, RoundDefinition to) {
        Round written = rounds(lines(text)).get(round - 1);
        if (written.lanes().size() != to.lanes().size()) {
            throw new IllegalArgumentException("Round " + round + " has " + written.lanes().size() + " lanes, not " + to.lanes().size());
        }
        String changed = text;
        // From the last line up, so that each line still lies where it was read.
        for (int lane = to.lanes().size() - 1; lane >= 0; lane--) {
            changed = written.lanes().get(lane).in(changed, to.lane(lane));
        }
        return written.pays().equals(to.pays()) ? changed
                : written.head().in(changed, to.pays().map(credits -> ROUND + " " + PAYS + " " + credits).orElse(ROUND));
    }

    /** {@code text}, which reads without a problem, starting the level with {@code credits}. */
    static String withStartingCredits(String text, int credits) {
        Line written = lines(text).getFirst();
        return written.numberAfter(CREDITS).equals(Optional.of(credits)) ? text : written.in(text, CREDITS + " " + credits);
    }

    private static List<Line> lines(String text) {
        List<Line> lines = new ArrayList<>();
        int start = text.startsWith(BYTE_ORDER_MARK) ? BYTE_ORDER_MARK.length() : 0;
        for (int number = 1; start < text.length(); number++) {
            int lineBreak = text.indexOf('\n', start);
            int end = lineBreak < 0 ? text.length() : lineBreak;
            String whole = text.substring(start, end);
            String held = whole.strip();
            if (!held.isEmpty() && !held.startsWith(COMMENT)) {
                int from = start + whole.indexOf(held);
                lines.add(new Line(number, from, from + held.length(), held));
            }
            start = end + 1;
        }
        return lines;
    }

    /** The rounds {@code lines} hold, each with every line down to the next one's head. */
    private static List<Round> rounds(List<Line> lines) {
        List<Integer> heads = IntStream.range(0, lines.size()).filter(at -> lines.get(at).opensWith(ROUND)).boxed().toList();
        return IntStream.range(0, heads.size()).mapToObj(round -> {
            int next = round + 1 < heads.size() ? heads.get(round + 1) : lines.size();
            return new Round(lines.get(heads.get(round)), lines.subList(heads.get(round) + 1, next));
        }).toList();
    }
}
