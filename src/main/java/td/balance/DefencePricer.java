package td.balance;

import td.balance.RoundMeter.LanePower;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What the cheapest defence that holds a round costs, bought of the average tower the bench measured on a level's own
 * board. The cost is a yardstick, not a forecast: it buys the average tower, for the round alone.
 */
final class DefencePricer {

    private static final double DONE = 1e-6;

    private DefencePricer() {
    }

    /**
     * What a defence is bought of: the average of the towers the bench measured, bare and bought whole to each tier.
     * It is no tower a player can buy; it prices a defence by what towers hold on average, so one tower's retune
     * moves every level's rooms a little and no level's much.
     *
     * @param steps  the tower bare, then at each tier in order
     * @param types  how many towers it is the average of: that many are bought before one is a copy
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

        static Yardstick of(TowerSheet sheet) {
            List<Step> steps = new ArrayList<>();
            for (int stage = -1; stage <= sheet.topStage(); stage++) {
                int at = stage;
                List<TowerSheet.Held> best = sheet.rivals().stream()
                        .flatMap(tower -> sheet.stage(tower, at).stream()
                                .max((left, right) -> Double.compare(sheet.power(left) / left.cost(),
                                        sheet.power(right) / right.cost())).stream())
                        .toList();
                steps.add(new Step(best.stream().mapToInt(TowerSheet.Held::cost).average().orElse(0),
                        best.stream().mapToDouble(sheet::power).average().orElse(0)));
            }
            return new Yardstick(steps, sheet.rivals().size(), TowerFactory.Type.COPY_PRICE_GROWTH);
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

        static Ground of(LevelDefinition level, Yardstick yardstick) {
            BoardSurvey survey = BoardSurvey.of(level);
            BoardSurvey bench = BoardSurvey.of(PowerBench.lane(EnemyMeter.NO_CONTENT, "walker"));
            double cells = Arrays.stream(TowerFactory.Type.values())
                    .filter(type -> TowerSheet.isRival(type.name()))
                    .mapToDouble(type -> bench.reach(type) / bench.scale()).average().orElse(1);
            double onBench = bench.pathWithin(BenchLane.SUBJECT, cells * bench.scale(), 0) / bench.scale();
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
         * holds of it what it holds on the bench times how much more of the lane it reaches. Past what the board has
         * room for, the rest is priced as the last tower bought was, so the figure still says how far out of reach
         * the round is.
         */
        double cost(List<LanePower> lanes) {
            double[] left = lanes.stream().mapToDouble(LanePower::walkers).toArray();
            int[] built = new int[this.cells.size()];
            int[] serves = new int[this.cells.size()];
            Arrays.fill(serves, -1);
            int steps = this.yardstick.steps().size();
            int towers = 0;
            double spent = 0;
            double lastPrice = Double.POSITIVE_INFINITY;
            while (Arrays.stream(left).anyMatch(need -> need > DONE)) {
                int bestCell = -1;
                int bestLane = -1;
                double bestGain = 0;
                for (int cell = 0; cell < built.length; cell++) {
                    if (built[cell] >= steps) {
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
