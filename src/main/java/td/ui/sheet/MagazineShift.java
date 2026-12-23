package td.ui.sheet;

import td.ui.render.GaugeReadout;
import td.ui.render.SheetLine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * A magazine's row moving on after a firing: the shells the firing sent fade out where they were, the ones the
 * magazine kept slide up to their new slots, and those drawn behind them and the Normals a volley sneaks in fade in.
 *
 * @param before     the row before the firing
 * @param after      the row after it
 * @param from       for each slot of {@code after}, the slot of {@code before} its shell was in; empty for a new one
 * @param startNanos when the move began, on {@link System#nanoTime}
 */
record MagazineShift(GaugeReadout.Shells before, GaugeReadout.Shells after, List<OptionalInt> from,
                     long startNanos) {

    static final long DURATION_NANOS = 280_000_000L;

    MagazineShift {
        from = List.copyOf(from);
    }

    /**
     * The move from {@code before} to {@code after}, when {@code after} is the same magazine one firing on: what the
     * firing sent is what {@code before} was about to send, and the shells it kept are those {@code after} starts with.
     * A fused shell at the back may change kind. Anything else, another tower's row or a change no firing made, snaps.
     */
    static Optional<MagazineShift> between(GaugeReadout.Shells before, GaugeReadout.Shells after, long startNanos) {
        long fired = after.sent() - before.sent();
        int loading = Math.min(before.loading(), before.slots().size());
        long sent = before.slots().subList(0, loading).stream().filter(SheetLine.MagazineSlot::fromMagazine).count();
        if (fired <= 0 || fired != sent) {
            return Optional.empty();
        }
        List<Integer> kept = heldFrom(before, loading);
        List<Integer> held = heldFrom(after, 0);
        long changed = IntStream.range(0, Math.min(kept.size(), held.size()))
                .filter(j -> !before.slots().get(kept.get(j)).shell().equals(after.slots().get(held.get(j)).shell()))
                .count();
        if (changed > 1) {
            return Optional.empty();
        }
        List<OptionalInt> from = new ArrayList<>();
        for (int i = 0; i < after.slots().size(); i++) {
            int heldIndex = held.indexOf(i);
            from.add(heldIndex >= 0 && heldIndex < kept.size() ? OptionalInt.of(kept.get(heldIndex)) : OptionalInt.empty());
        }
        return Optional.of(new MagazineShift(before, after, from, startNanos));
    }

    /** The slots of {@code row} from {@code start} on that the magazine holds, in order. */
    private static List<Integer> heldFrom(GaugeReadout.Shells row, int start) {
        return IntStream.range(start, row.slots().size()).filter(i -> row.slots().get(i).fromMagazine()).boxed().toList();
    }

    /** How far the move is at {@code nanos}, from 0 to 1. */
    double progress(long nanos) {
        return Math.clamp((double) (nanos - this.startNanos) / DURATION_NANOS, 0.0, 1.0);
    }

    /** Whether the move is still under way at {@code nanos}. */
    boolean running(long nanos) {
        return nanos - this.startNanos < DURATION_NANOS;
    }
}
