package td.ui.hud;

import td.ui.hud.DrawKindPaintClock.KindTime;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Where the paints of a performance harness run went, by the kind of draw: what an ordinary frame spends on each kind,
 * what the slowest frames spend on it, and what filled the slowest of all.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class DrawKindReport {

    private static final double NANOS_PER_MILLI = 1_000_000.0;
    /** The frames the slow column is the mean of: one in this many, the slowest. */
    private static final int SLOWEST_ONE_IN = 50;
    private static final int FRAMES_LISTED = 12;
    private static final int KINDS_LISTED = 6;
    /** A kind that stays under this in the mean and in the slowest frames is left out. */
    private static final double SHOWN_FROM_MILLIS = 0.03;
    private static final KindTime NOT_PAINTED = new KindTime(0, 0);

    private final List<Frame> frames = new ArrayList<>();

    /** One painted frame: the play of the run and the tick of the play it was painted in, and what its paint took. */
    public record Frame(int play, int tick, long totalNanos, Map<String, KindTime> kinds) {

        /**
         * @param firstSightNanos what of {@code totalNanos} went to pictures seen for the first time, which the kinds
         *                        that showed them hold too
         */
        public static Frame of(int play, int tick, long totalNanos, long firstSightNanos, Map<String, KindTime> kinds) {
            Map<String, KindTime> all = new HashMap<>(kinds);
            long inKinds = kinds.values().stream().mapToLong(KindTime::nanos).sum();
            all.put("(first sights)", new KindTime(firstSightNanos, 0));
            all.put("(outside the kinds)", new KindTime(totalNanos - inKinds, 0));
            return new Frame(play, tick, totalNanos, Map.copyOf(all));
        }

        private KindTime of(String kind) {
            return this.kinds.getOrDefault(kind, NOT_PAINTED);
        }

        private String describe() {
            List<String> dearest = this.kinds.entrySet().stream()
                    .sorted(Comparator.comparingLong((Map.Entry<String, KindTime> kind) -> kind.getValue().nanos()).reversed())
                    .limit(KINDS_LISTED)
                    .map(kind -> String.format(Locale.ROOT, "%s %.2f (%d)", kind.getKey(), kind.getValue().nanos() / NANOS_PER_MILLI,
                            kind.getValue().draws()))
                    .toList();
            return String.format(Locale.ROOT, "%6d %6d %8.2f | %s", this.play, this.tick, this.totalNanos / NANOS_PER_MILLI,
                    String.join(", ", dearest));
        }
    }

    /** What a frame of some spends on one kind, on average. */
    private record Mean(double millis, double draws) {

        private static Mean of(String kind, List<Frame> frames) {
            return new Mean(frames.stream().mapToLong(frame -> frame.of(kind).nanos()).average().orElse(0) / NANOS_PER_MILLI,
                    frames.stream().mapToInt(frame -> frame.of(kind).draws()).average().orElse(0));
        }
    }

    /** One kind's line of the table. */
    private record Row(String kind, Mean all, Mean middle, Mean slowest, double p99Millis) {

        /** {@code kind}'s line over {@code frames}, of which {@code middle} and {@code slowest} are parts. */
        private static Row of(String kind, List<Frame> frames, List<Frame> middle, List<Frame> slowest) {
            long[] own = frames.stream().mapToLong(frame -> frame.of(kind).nanos()).sorted().toArray();
            return new Row(kind, Mean.of(kind, frames), Mean.of(kind, middle), Mean.of(kind, slowest),
                    own[(int) Math.round(0.99 * (own.length - 1))] / NANOS_PER_MILLI);
        }

        private boolean shows() {
            return Math.max(this.all.millis(), this.slowest.millis()) >= SHOWN_FROM_MILLIS;
        }

        private String describe() {
            return String.format(Locale.ROOT, "%8.3f | %8.3f (%6.1f) | %8.3f (%6.1f) | %8.3f  %s", this.all.millis(),
                    this.middle.millis(), this.middle.draws(), this.slowest.millis(), this.slowest.draws(), this.p99Millis,
                    this.kind);
        }
    }

    public void add(Frame frame) {
        this.frames.add(frame);
    }

    /** The table of the frames {@code row} names, and the slowest of them; nothing if there were none. */
    public List<String> lines(String row) {
        if (this.frames.isEmpty()) {
            return List.of();
        }
        List<Frame> fastestFirst = this.frames.stream().sorted(Comparator.comparingLong(Frame::totalNanos)).toList();
        int count = fastestFirst.size();
        int middleFrom = count * 2 / 5;
        List<Frame> middle = fastestFirst.subList(middleFrom, Math.max(middleFrom + 1, count * 3 / 5));
        List<Frame> slowest = fastestFirst.subList(count - Math.max(1, count / SLOWEST_ONE_IN), count);
        Stream<String> head = Stream.of(
                String.format(Locale.ROOT, "--- %s by kind of draw: %d frames, ms a frame; the slowest are %d from %.2f ms",
                        row, count, slowest.size(), slowest.getFirst().totalNanos() / NANOS_PER_MILLI),
                "    mean | middle fifth (draws) |  slowest (draws)    |  own p99  kind");
        Stream<String> table = fastestFirst.stream().flatMap(frame -> frame.kinds().keySet().stream()).distinct()
                .map(kind -> Row.of(kind, fastestFirst, middle, slowest)).filter(Row::shows)
                .sorted(Comparator.comparingDouble((Row kind) -> kind.slowest().millis()).reversed()).map(Row::describe);
        Stream<String> dearest = fastestFirst.reversed().stream().limit(FRAMES_LISTED).map(Frame::describe);
        return Stream.of(head, table, Stream.of("  play   tick    total | dearest kinds, ms (draws)"), dearest)
                .flatMap(lines -> lines).toList();
    }
}
