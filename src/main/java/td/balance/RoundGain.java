package td.balance;

import java.util.List;
import java.util.stream.IntStream;

/**
 * How much tougher a team holds some rounds than another did on the same seeds, in percent. Ratios are averaged as such, so
 * twice as much and half as much cancel out, and every round counts alike however tough its enemies got.
 *
 * @param percent  the mean over the rounds
 * @param error    the standard error the seeds leave in that mean; the choice of rounds is not in it
 * @param ofRounds each round's own
 */
record RoundGain(double percent, double error, List<Double> ofRounds) {

    RoundGain {
        ofRounds = List.copyOf(ofRounds);
    }

    /** Of {@code held} over {@code before}: what each held of every round, by seed. */
    static RoundGain of(List<List<Double>> held, List<List<Double>> before) {
        List<List<Double>> logs = IntStream.range(0, held.size()).mapToObj(round -> logsOf(held.get(round), before.get(round))).toList();
        List<Double> means = logs.stream().map(RoundGain::mean).toList();
        double variance = logs.stream().mapToDouble(RoundGain::varianceOfMean).sum() / (logs.size() * (double) logs.size());
        double mean = mean(means);
        return new RoundGain(percentOf(mean), 100 * Math.exp(mean) * Math.sqrt(variance), means.stream().map(RoundGain::percentOf).toList());
    }

    private static List<Double> logsOf(List<Double> held, List<Double> before) {
        return IntStream.range(0, held.size()).mapToObj(seed -> Math.log(held.get(seed) / before.get(seed))).toList();
    }

    private static double mean(List<Double> values) {
        return values.stream().mapToDouble(value -> value).average().orElse(0);
    }

    private static double varianceOfMean(List<Double> values) {
        if (values.size() < 2) {
            return 0;
        }
        double mean = mean(values);
        return values.stream().mapToDouble(value -> (value - mean) * (value - mean)).sum() / (values.size() - 1) / values.size();
    }

    private static double percentOf(double log) {
        return 100 * Math.expm1(log);
    }
}
