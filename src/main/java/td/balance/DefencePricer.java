package td.balance;

import td.balance.RoundMeter.LanePower;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * What the cheapest defence that holds a round costs, bought of the average tower the bench measured on a level's own
 * board. The cost is a yardstick, not a forecast: it buys the average tower, for the round alone.
 */
final class DefencePricer {

    private static final double DONE = 1e-6;

    private DefencePricer() {
    }

    /**
     * What a defence is bought of: the average member of the team of every judged tower as the bench measured it,
     * bare and bought whole to each tier. It is no tower a player can buy; it prices a defence by what towers hold
     * together, where marks, stops and damage from different towers multiply, so a late round is priced with the
     * defence that meets it.
     *
     * @param steps  the tower bare, then at each tier in order
     * @param types  how many towers the team has: that many are bought before one is a copy
     * @param growth what each further copy of a tower costs, as a multiple of the one before
     */
    record Yardstick(List<Step> steps, int types, double growth) {

        Yardstick {
            steps = List.copyOf(steps);
        }

        /**
         * One state of the tower.
         *
         * @param cost    every credit spent on it so far, at the first copy's price
         * @param walkers the Walkers of a mixed wave it adds to a defence on the bench's lane
         */
        record Step(double cost, double walkers) {
        }

        static Yardstick of(TeamSheet teams) {
            List<TeamSheet.Team> climb = teams.climb(TeamMeter.JUDGED);
            int members = climb.getFirst().members().size();
            return new Yardstick(climb.stream()
                    .map(team -> new Step((double) team.cost() / members, team.holds() / members)).toList(), members,
                    TowerFactory.Type.COPY_PRICE_GROWTH);
        }

        /** What moving a tower from {@code built} steps to one more adds, in Walkers. */
        double more(int built) {
            return this.steps.get(built).walkers() - (built == 0 ? 0 : this.steps.get(built - 1).walkers());
        }

        /** What that step costs when {@code towers} stand already: a new tower pays for the copies before it. */
        double price(int built, int towers) {
            if (built > 0) {
                return this.steps.get(built).cost() - this.steps.get(built - 1).cost();
            }
            return this.steps.getFirst().cost() * Math.pow(this.growth, towers / Math.max(1, this.types));
        }
    }

    /**
     * A level's board as the yardstick tower sees it.
     *
     * @param cells every cell a tower may stand on
     * @param reach for each cell and lane, the lane the tower reaches from it over what it reaches on the bench: how
     *              many times as long an enemy is under its fire
     */
    record Ground(Yardstick yardstick, List<Point> cells, List<double[]> reach) {

        /** The board of each of {@code level}'s rounds, in their order: a round is defended on the lanes open in it. */
        static List<Ground> ofRounds(LevelDefinition level, Yardstick yardstick) {
            BoardSurvey board = BoardSurvey.of(level);
            BoardSurvey bench = BoardSurvey.of(BenchLane.sending(List.of(), "walker"));
            double cells = Arrays.stream(TowerFactory.Type.values())
                    .filter(type -> TowerSheet.isRival(type.name()))
                    .mapToDouble(type -> bench.reach(type) / bench.scale()).average().orElse(1);
            double onBench = bench.pathWithin(BenchLane.SUBJECT, cells * bench.scale(), 0) / bench.scale();
            return IntStream.range(0, level.rounds().size()).mapToObj(round -> of(board.inRound(round), yardstick, cells, onBench))
                    .toList();
        }

        /** {@code survey}'s lanes as a tower sees them that reaches {@code cells} cells, {@code onBench} of them on the bench. */
        private static Ground of(BoardSurvey survey, Yardstick yardstick, double cells, double onBench) {
            List<double[]> reach = new ArrayList<>();
            for (Point cell : survey.buildable()) {
                double[] shares = new double[survey.pathCount()];
                for (int lane = 0; lane < shares.length; lane++) {
                    shares[lane] = survey.pathWithin(cell, cells * survey.scale(), lane) / survey.scale() / onBench;
                }
                reach.add(shares);
            }
            return new Ground(yardstick, survey.buildable(), reach);
        }

        /**
         * The credits the cheapest defence found costs that holds each lane's Walkers. A tower serves one lane, and
         * holds of it what it holds on the bench times how much more of the lane it reaches; a tier is bought once a
         * whole team stands. Past what the board has room for, the rest is priced as the last tower bought was, so the
         * figure still says how far out of reach the round is.
         */
        double cost(List<LanePower> lanes) {
            double[] left = lanes.stream().mapToDouble(LanePower::walkers).toArray();
            int[] built = new int[this.cells.size()];
            int[] serves = new int[this.cells.size()];
            Arrays.fill(serves, -1);
            int steps = this.yardstick.steps().size();
            // A tier holds what the yardstick says only among a whole team, so none is bought before one stands.
            int team = Math.min(this.yardstick.types(), built.length);
            int towers = 0;
            double spent = 0;
            double lastPrice = Double.POSITIVE_INFINITY;
            while (Arrays.stream(left).anyMatch(need -> need > DONE)) {
                int bestCell = -1;
                int bestLane = -1;
                double bestGain = 0;
                for (int cell = 0; cell < built.length; cell++) {
                    if (built[cell] >= steps || built[cell] > 0 && towers < team) {
                        continue;
                    }
                    double more = this.yardstick.more(built[cell]);
                    double price = this.yardstick.price(built[cell], towers);
                    for (int lane = 0; lane < left.length; lane++) {
                        if (left[lane] <= DONE || serves[cell] >= 0 && serves[cell] != lane) {
                            continue;
                        }
                        double gain = Math.min(left[lane], more * this.reach.get(cell)[lane]) / price;
                        if (gain > bestGain) {
                            bestGain = gain;
                            bestCell = cell;
                            bestLane = lane;
                        }
                    }
                }
                if (bestCell < 0) {
                    return spent + Arrays.stream(left).filter(need -> need > DONE).sum() * lastPrice;
                }
                spent += this.yardstick.price(built[bestCell], towers);
                left[bestLane] -= this.yardstick.more(built[bestCell]) * this.reach.get(bestCell)[bestLane];
                lastPrice = 1 / bestGain;
                serves[bestCell] = bestLane;
                towers += built[bestCell] == 0 ? 1 : 0;
                built[bestCell]++;
            }
            return spent;
        }
    }
}
