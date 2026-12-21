package td.ui.hud;

import td.ui.hud.PanelPulseTimer.SheetWrite;
import td.ui.hud.PanelPulseTimer.Taken;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Where the side panels' pulses of a performance harness run went: their time by how each showed the Info pane's sheet,
 * and what the slowest of them were made of.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class PanelPulseReport {

    private static final double NANOS_PER_MILLI = 1_000_000.0;
    private static final int PULSES_LISTED = 12;

    private final List<Pulse> pulses = new ArrayList<>();

    /** One timed pulse: the play of the run and the tick of the play it came at, and what it took. */
    private record Pulse(int play, int tick, Taken taken) {

        private String describe() {
            PanelPulseTimer.Refresh parts = this.taken.parts();
            return String.format(Locale.ROOT, "%6d %6d %8.3f %8.3f %8.3f %8.3f %8.3f  %s", this.play, this.tick,
                    millis(this.taken.refresh()), millis(parts.tree()), millis(parts.sheet()), millis(parts.layout()),
                    millis(this.taken.paint()), word(parts.written()));
        }
    }

    /** Notes the pulse at {@code tick} of {@code play}, which took {@code taken}. */
    public void add(int play, int tick, Taken taken) {
        this.pulses.add(new Pulse(play, tick, taken));
    }

    /** The report's lines; none when no pulse was noted. */
    public List<String> lines() {
        if (this.pulses.isEmpty()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        lines.add("Panel pulses by how the Info pane's sheet was shown (pulse, every pass):");
        for (SheetWrite written : SheetWrite.values()) {
            long[] taken = this.pulses.stream().filter(pulse -> pulse.taken().parts().written() == written)
                    .mapToLong(pulse -> pulse.taken().refresh()).sorted().toArray();
            if (taken.length > 0) {
                lines.add(String.format(Locale.ROOT, "  %-10s %6d pulses  p50 %8.3f ms  p99 %8.3f ms  max %8.3f ms",
                        word(written), taken.length, millis(percentile(taken, 0.50)), millis(percentile(taken, 0.99)),
                        millis(taken[taken.length - 1])));
            }
        }
        lines.add("Slowest panel pulses (ms):");
        lines.add("  play   tick    pulse     tree    sheet   layout    paint  sheet shown");
        this.pulses.stream().sorted(Comparator.comparingLong((Pulse pulse) -> pulse.taken().refresh()).reversed())
                .limit(PULSES_LISTED).map(Pulse::describe).forEach(lines::add);
        return lines;
    }

    private static String word(SheetWrite written) {
        return switch (written) {
            case UNCHANGED -> "unchanged";
            case IN_PLACE -> "in place";
            case FRESH -> "fresh";
        };
    }

    private static double millis(long nanos) {
        return nanos / NANOS_PER_MILLI;
    }

    private static long percentile(long[] sorted, double p) {
        return sorted[(int) Math.round(p * (sorted.length - 1))];
    }
}
