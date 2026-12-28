package td.balance;

import td.balance.RoundMeter.RoundPower;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The wave stage's rules, on the rounds it measured: what a level has paid by each round, how its room to spend
 * follows a line through the level, and whether a round is even with that line, a gate under it, or far off it.
 */
final class RoundJudge {

    /** A round this far under its level's line is a gate; one further off it than the band is flagged. */
    static final double GATE = 0.92;
    private static final double BAND_LOW = 0.7;
    private static final double BAND_HIGH = 1.3;

    private RoundJudge() {
    }

    /**
     * Where a round stands in its level.
     *
     * @param bank the starting credits and everything earlier rounds paid
     * @param even the room, bank over need, over the room the level's line gives the round
     * @param xp   for each lane, what a tower that has stood on it since the first round has earned before this one
     */
    record RoundStanding(RoundPower power, double bank, double even, List<Integer> xp) {

        RoundStanding {
            xp = List.copyOf(xp);
        }

        String verdict() {
            return RoundJudge.verdict(this.even);
        }
    }

    /**
     * Each of a level's {@code powers}, in order, against what it paid: it starts with {@code credits} on {@code lanes}
     * lanes in all.
     *
     * @param lanesOf for a round, counted from 1, which of the level's lanes each of its scripts is sent down, by number
     */
    static List<RoundStanding> standings(int credits, int lanes, IntFunction<List<Integer>> lanesOf, List<RoundPower> powers) {
        double[] banks = new double[powers.size()];
        double bank = credits;
        for (RoundPower power : powers) {
            banks[power.round() - 1] = bank;
            bank += power.bounty() + power.bonus();
        }
        Trend trend = Trend.through(powers, banks);
        int[] earned = new int[lanes];
        List<RoundStanding> standings = new ArrayList<>();
        for (RoundPower power : powers) {
            double had = banks[power.round() - 1];
            standings.add(new RoundStanding(power, had, had / power.need() / trend.at(power.round()),
                    Arrays.stream(earned).boxed().toList()));
            List<Integer> sentDown = lanesOf.apply(power.round());
            for (int lane = 0; lane < sentDown.size(); lane++) {
                earned[sentDown.get(lane)] += power.lanes().get(lane).bounty();
            }
        }
        return standings;
    }

    /** What a round whose room is {@code even} times its level's line shows. */
    static String verdict(double even) {
        if (Double.isNaN(even) || even < BAND_LOW) {
            return "WARN far under the line";
        }
        if (even > BAND_HIGH) {
            return "WARN far over the line";
        }
        return even <= GATE ? "gate" : ReportPage.OK;
    }

    /**
     * The line a level's room follows from round to round, drawn through the logarithms of every round's room: what a
     * round is held against, so a level may grow tighter or looser as it goes and still be even.
     */
    record Trend(double first, double perRound) {

        static Trend through(List<RoundPower> powers, double[] banks) {
            double rounds = 0;
            double sumRound = 0;
            double sumRoom = 0;
            double sumSquare = 0;
            double sumProduct = 0;
            for (RoundPower power : powers) {
                double room = Math.log(banks[power.round() - 1] / power.need());
                if (Double.isInfinite(room) || Double.isNaN(room)) {
                    continue;
                }
                rounds++;
                sumRound += power.round();
                sumRoom += room;
                sumSquare += (double) power.round() * power.round();
                sumProduct += power.round() * room;
            }
            double spread = rounds * sumSquare - sumRound * sumRound;
            double slope = spread == 0 ? 0 : (rounds * sumProduct - sumRound * sumRoom) / spread;
            return new Trend(rounds == 0 ? 0 : (sumRoom - slope * sumRound) / rounds, slope);
        }

        /** The room the line gives round {@code round}. */
        double at(int round) {
            return Math.exp(this.first + this.perRound * round);
        }
    }
}
