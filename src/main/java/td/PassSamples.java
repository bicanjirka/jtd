package td;

import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One measure of a harness run, sample by sample, told apart by the pass it was taken in: every pass plays the same
 * game, so what the machine did beside one of them shows as a spread between passes rather than in the figure.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class PassSamples {

    private static final int FIRST_ROOM = 1 << 12;

    /** One pass's, and grown for the next: a run takes as many as its passes happen to give. */
    private long[] samples = new long[FIRST_ROOM];
    private int count;
    private final List<Integer> ends = new ArrayList<>();

    /**
     * What the samples come to.
     *
     * @param p50      of every sample
     * @param max      of every sample
     * @param passP50s the p50 of each pass that has a sample, lowest first
     * @param passP99s the p99 of each, lowest first
     */
    record Summary(long p50, long max, List<Long> passP50s, List<Long> passP99s) {

        Summary {
            passP50s = List.copyOf(passP50s);
            passP99s = List.copyOf(passP99s);
        }

        /** The figure judged: the p99 of the middle pass. */
        long p99() {
            return this.passP99s.get(this.passP99s.size() / 2);
        }
    }

    void add(long sample) {
        if (this.count == this.samples.length) {
            this.samples = Arrays.copyOf(this.samples, 2 * this.count);
        }
        this.samples[this.count++] = sample;
    }

    /** What is added from here on belongs to the next pass. */
    void endPass() {
        this.ends.add(this.count);
    }

    int count() {
        return this.count;
    }

    /** What the passes ended came to; at least one of them has a sample. */
    Summary summary() {
        long[] all = Arrays.copyOf(this.samples, this.ends.getLast());
        Arrays.sort(all);
        List<Long> p50s = new ArrayList<>();
        List<Long> p99s = new ArrayList<>();
        int start = 0;
        for (int end : this.ends) {
            if (end > start) {
                long[] pass = Arrays.copyOfRange(this.samples, start, end);
                Arrays.sort(pass);
                p50s.add(percentile(pass, 0.50));
                p99s.add(percentile(pass, 0.99));
            }
            start = end;
        }
        p50s.sort(null);
        p99s.sort(null);
        return new Summary(percentile(all, 0.50), all[all.length - 1], p50s, p99s);
    }

    private static long percentile(long[] sorted, double p) {
        return sorted[(int) Math.round(p * (sorted.length - 1))];
    }
}
