package td.balance;

import td.balance.BenchScenarios.Scenario;
import td.enemy.Rank;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a point of health is worth in Walkers, from the enemy stage's sheet.
 *
 * @param walker    the points of health of a Walker of the lowest rank
 * @param toughness for each of the bench's enemies, by id, how many times as tough as the Walker of its rank it is per
 *                  point of health
 */
record WalkerWeights(double walker, Map<String, Double> toughness) {

    /** Every enemy as tough as a Walker: for a run with no enemy sheet to read. */
    static WalkerWeights plain() {
        return new WalkerWeights(BenchEnemy.healthAt(Rank.GRUNT), Map.of());
    }

    /** Read from the enemy stage's stored sheet, which must have been run since the last enemy was added to the bench. */
    static WalkerWeights stored() {
        Map<String, Double> toughness = new LinkedHashMap<>();
        List<List<String>> sheet = ReportPage.load(EnemyPowerReport.BENCH_SHEET);
        sheet.stream().skip(1).forEach(row -> toughness.put(row.get(0), Double.parseDouble(row.get(1))));
        Arrays.stream(BenchEnemy.values()).map(BenchEnemy::id).filter(id -> !toughness.containsKey(id)).findFirst().ifPresent(id -> {
            throw new IllegalStateException("No stored toughness of " + id + ": run EnemyPowerReport first");
        });
        return new WalkerWeights(plain().walker(), toughness);
    }

    double toughnessOf(Scenario scenario) {
        return this.toughness.getOrDefault(scenario.enemy().id(), 1.0);
    }

    /** The Walkers a wave of {@code scenario} is worth for each point of health its enemies have. */
    double walkersAPoint(Scenario scenario) {
        return scenario.count() * this.toughnessOf(scenario) * scenario.speed() / this.walker;
    }
}
