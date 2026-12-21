package td;

import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One measure of a harness run, sample by sample, told apart by the pass it was taken in: every pass plays the same
 * game, so what the machine did beside one of them shows as a spread between passes rather than in the figure. Its p99
 * is the middle pass's, or, for a measure whose slowest samples are too few in a pass to stand alone, that of every
 * sample.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class PassSamples {

    private static final int FIRST_ROOM = 1 << 12;

    private final Judged judged;
    private final List<Integer> ends = new ArrayList<>();
    /** One pass's, and grown for the next: a run takes as many as its passes happen to give. */
    private long[] samples = new long[FIRST_ROOM];
    private int count;

    private enum Judged {
        MIDDLE_PASS, EVERY_SAMPLE
    }

    private PassSamples(Judged judged) {
        this.judged = judged;
    }

    /** A measure whose p99 is the middle pass's. */
    static PassSamples byPass() {
        return new PassSamples(Judged.MIDDLE_PASS);
    }

    /** A measure whose p99 is that of every sample of every pass. */
    static PassSamples pooled() {
        return new PassSamples(Judged.EVERY_SAMPLE);
    }

    /**
     * What the samples come to.
     *
     * @param p50    of every sample
     * @param p99    the one judged
     * @param max    of every sample
     * @param passes each pass's own
     */
    record Summary(long p50, long p99, long max, Passes passes) {
    }

    /** Each pass's p50 and p99, of the passes that have a sample, lowest first. */
    record Passes(List<Long> p50s, List<Long> p99s) {

        Passes {
            p50s = List.copyOf(p50s);
            p99s = List.copyOf(p99s);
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
        long p99 = switch (this.judged) {
            case MIDDLE_PASS -> p99s.get(p99s.size() / 2);
            case EVERY_SAMPLE -> percentile(all, 0.99);
        };
        return new Summary(percentile(all, 0.50), p99, all[all.length - 1], new Passes(p50s, p99s));
    }

    private static long percentile(long[] sorted, double p) {
        return sorted[(int) Math.round(p * (sorted.length - 1))];
    }
}
