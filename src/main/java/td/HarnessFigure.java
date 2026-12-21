package td;

import java.util.OptionalDouble;

/**
 * One figure of a harness run that can be judged: against its limit, if it has one, and against the same figure of the
 * stored base.
 *
 * @param row      what was measured, such as "Paint (2x)"
 * @param value    what is held to the limit
 * @param bestPass the same of the pass it came out lowest in. What else the machine does, and what Java has yet to
 *                 compile, only ever adds, so of two runs of one code these lie far closer together than the values
 * @param limit    what the value may come to at most
 */
record HarnessFigure(String row, Statistic statistic, Kind kind, double value, double bestPass, OptionalDouble limit) {

    /** Which of the samples of a row a figure is. */
    enum Statistic {
        P50("p50", 1.10), P99("p99", 1.15);

        private final String word;
        private final double noise;

        Statistic(String word, double noise) {
            this.word = word;
            this.noise = noise;
        }
    }

    /** What was measured, which decides how far one reading can be trusted. */
    enum Kind {
        /** The time of a tick or a frame build. A brief run reads its slowest too high: there is more yet to be compiled. */
        CODE,
        /** The time of a paint. */
        PAINT,
        /** Bytes, which come out the same every time. */
        MEMORY
    }

    /** Of {@code row}, whose samples came to {@code taken}, in units of {@code unit}; it has no limit. */
    static HarnessFigure of(String row, Statistic statistic, Kind kind, PassSamples.Summary taken, double unit) {
        return switch (statistic) {
            case P50 -> new HarnessFigure(row, statistic, kind, taken.p50() / unit, taken.passes().p50s().getFirst() / unit,
                    OptionalDouble.empty());
            case P99 -> new HarnessFigure(row, statistic, kind, taken.p99() / unit, taken.passes().p99s().getFirst() / unit,
                    OptionalDouble.empty());
        };
    }

    HarnessFigure within(OptionalDouble most) {
        return new HarnessFigure(this.row, this.statistic, this.kind, this.value, this.bestPass, most);
    }

    /** A stored base knows it by this. */
    String name() {
        return this.row + " " + this.statistic.word;
    }

    /** How many times one run's best pass may be that of another on the same code. */
    double noise() {
        return this.statistic.noise;
    }

    /** Its part of the limit, 1 being the whole of it; none without a limit. */
    double ofLimit() {
        return this.limit.isPresent() ? this.value / this.limit.getAsDouble() : 0;
    }
}
