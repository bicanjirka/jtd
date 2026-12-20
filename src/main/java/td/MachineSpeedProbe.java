package td;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Times a fixed single-threaded CPU loop and compares it with the fastest reading this PC has seen, so a tool
 * can tell a machine running slow (throttled, or on its efficiency cores) from code running slow.
 * The fastest reading is kept in a file every checkout shares and lowered whenever a run beats it, so it needs no
 * calibration step, and a fresh checkout is judged like an old one. Owns that file's one-number format.
 */
public final class MachineSpeedProbe {

    private static final Path BEST_FILE = MeasuringRun.SHARED.resolve("machine-speed.txt");
    // A reading slower than the best by more than this is no machine to judge a budget on. Boost clocks and
    // background work move a good day's readings well inside it; a throttled or efficiency-core day lands far past it.
    private static final double SLOW_MARGIN = 1.5;
    // Within this the machine adds less to a figure than two runs of one code lie apart by themselves.
    private static final double STEADY_MARGIN = 1.1;
    private static final int WARM_UP_RUNS = 3;
    private static final int TIMED_RUNS = 7;
    // A table about the size of a core's private cache, so the loop exercises the memory path the game leans on.
    private static final int TABLE_SIZE = 1 << 15;
    private static final int STEPS = 40_000_000;
    private static final long SEED = 0x9E3779B97F4A7C15L;
    private static final double NANOS_PER_MILLI = 1_000_000.0;

    // Keeps the loop's result alive, so the JIT cannot drop the loop.
    private static volatile long sink;

    private MachineSpeedProbe() {
    }

    /**
     * Times the loop against the best reading recorded so far, and records it if it is the new best.
     */
    public static Reading measure() {
        long nanos = medianRun();
        Optional<Long> best = best();
        if (best.map(fastest -> nanos < fastest).orElse(true)) {
            record(nanos);
        }
        return new Reading(nanos, best);
    }

    /** Where the best reading is kept: deleted, the next run records a new one (after a change of machine). */
    public static Path bestFile() {
        return BEST_FILE;
    }

    /** One timing of the loop, {@code nanos} long, against the best recorded before it; none on the first run. */
    public record Reading(long nanos, Optional<Long> best) {

        /** How many times slower than the best it ran: 1.0 or less on a good day; empty with no best yet. */
        public Optional<Double> ratio() {
            return this.best.map(fastest -> this.nanos / (double) fastest);
        }

        /** Whether it ran too slow to judge a budget on. */
        public boolean tooSlow() {
            return this.ratio().map(slower -> slower > SLOW_MARGIN).orElse(false);
        }

        /** Whether it ran near enough to its best to hold a figure against the code, or against another run. */
        public boolean steady() {
            return this.ratio().map(slower -> slower <= STEADY_MARGIN).orElse(true);
        }

        /** The reading and how it compares, for the harness's report. */
        public String describe() {
            return String.format(Locale.ROOT, "%.1f ms, ", this.nanos / NANOS_PER_MILLI) + this.ratio()
                    .map(slower -> String.format(Locale.ROOT, "%.2fx the best of %.1f ms (refused past %.1fx)", slower,
                            this.best.orElseThrow() / NANOS_PER_MILLI, SLOW_MARGIN))
                    .orElse("no best recorded yet; this one is kept in " + BEST_FILE);
        }
    }

    private static long medianRun() {
        for (int run = 0; run < WARM_UP_RUNS; run++) {
            sink += loop();
        }
        long[] nanos = new long[TIMED_RUNS];
        for (int run = 0; run < TIMED_RUNS; run++) {
            long start = System.nanoTime();
            sink += loop();
            nanos[run] = System.nanoTime() - start;
        }
        Arrays.sort(nanos);
        return nanos[TIMED_RUNS / 2];
    }

    private static long loop() {
        long[] table = new long[TABLE_SIZE];
        long x = SEED;
        for (int step = 0; step < STEPS; step++) {
            x ^= x << 13;
            x ^= x >>> 7;
            x ^= x << 17;
            table[(int) (x & (TABLE_SIZE - 1))] += x;
        }
        // Summed by hand: a stream inlined here rests on which stream classes are loaded, the game loads more of them
        // later, and the compiled loop was thrown away, so a reading after a run timed the interpreter.
        long sum = x;
        for (long value : table) {
            sum += value;
        }
        return sum;
    }

    private static Optional<Long> best() {
        if (!Files.exists(BEST_FILE)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(Files.readString(BEST_FILE).strip()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(BEST_FILE + " holds no number; delete it to record a new best", e);
        }
    }

    private static void record(long nanos) {
        try {
            Files.createDirectories(BEST_FILE.getParent());
            Files.writeString(BEST_FILE, Long.toString(nanos));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
